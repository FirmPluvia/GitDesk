package starx.app.gitdesk.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import starx.app.gitdesk.data.local.AiAssistantConfig
import starx.app.gitdesk.data.local.AiAssistantStorage
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

enum class ReadmeAiMode {
    SUMMARIZE,
    TRANSLATE_ZH
}

data class AiChatMessage(
    val role: String, // "system" | "user" | "assistant"
    val content: String
)

@Singleton
class AiAssistantClient @Inject constructor(
    private val storage: AiAssistantStorage,
    private val json: Json
) {
    // Dedicated client without GitHub AuthInterceptor so GitHub PAT is never sent to AI endpoints.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(overrideConfig: AiAssistantConfig? = null): Result<String> {
        val cfg = overrideConfig ?: storage.config.value
        return chatCompletion(
            config = cfg.copy(enabled = true),
            systemPrompt = "You are a concise assistant.",
            userPrompt = "Reply with only: OK",
            maxTokens = 16
        )
    }

    suspend fun diagnoseActionsLog(
        jobTitle: String,
        fullLog: String,
        onDelta: ((String) -> Unit)? = null
    ): Result<String> {
        val snippet = extractErrorFocusedLog(fullLog, maxChars = 10_000)
        val systemPrompt = "你是资深 Android / CI/CD 工程师。请基于给定的 GitHub Actions 日志，用简洁的中文 Markdown 输出：\n1. **核心报错原因**\n2. **定位位置**\n3. **具体修复建议**"
        val userPrompt = "Job: $jobTitle\n\n日志片段:\n```\n$snippet\n```"
        return runPrompt(storage.config.value, systemPrompt, userPrompt, maxTokens = 900, onDelta = onDelta)
    }

    suspend fun processReadme(
        repoName: String,
        readmeText: String,
        mode: ReadmeAiMode,
        onDelta: ((String) -> Unit)? = null
    ): Result<String> {
        val trimmed = readmeText.take(12_000)
        val (systemPrompt, userPrompt) = when (mode) {
            ReadmeAiMode.SUMMARIZE -> (
                "你是开源项目技术编辑。请用清晰简洁的中文 Markdown 总结该仓库 README：包含「项目定位」「核心特性」「快速开始/技术栈」三部分。" to
                    "仓库：$repoName\n\nREADME 内容：\n$trimmed"
                )
            ReadmeAiMode.TRANSLATE_ZH -> (
                "你是专业技术文档翻译。请将以下 README 准确、自然地翻译为简体中文，保留 Markdown 结构、代码块与专有名词。" to
                    trimmed
                )
        }
        return runPrompt(storage.config.value, systemPrompt, userPrompt, maxTokens = if (mode == ReadmeAiMode.TRANSLATE_ZH) 2400 else 1400, onDelta = onDelta)
    }

    suspend fun generateCommitMessage(filePath: String, oldContent: String, newContent: String): Result<String> {
        val diffHint = buildCompactDiffHint(oldContent, newContent, maxChars = 6_000)
        val systemPrompt = "你是 Git 提交规范助手。请根据文件改动生成 1 条简洁的 Conventional Commit 标题（例如 feat: ... / fix: ... / docs: ... / refactor: ...），不超过 72 个字符，只输出这一行提交信息，不要任何解释或引号。"
        val userPrompt = "文件：$filePath\n\n变更内容：\n$diffHint"
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 80).map { raw ->
            raw.lines().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '\'', '`') ?: raw.trim()
        }
    }

    suspend fun generatePushCommitMessage(repoName: String, changesSummary: String): Result<String> {
        val clipped = changesSummary.take(6_000)
        val systemPrompt = "你是 Git 提交规范专家。请根据本次推送的文件变更清单，生成 1 条简洁精准的 Conventional Commit 提交信息（如 feat(ui): ... / fix(api): ... / refactor: ... / docs: ... / chore: ...），不超过 72 个字符，只输出这一行提交标题，不要任何解释、Markdown 或引号。"
        val userPrompt = "仓库：$repoName\n\n本次变更文件清单：\n$clipped"
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 90).map { raw ->
            raw.lines().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '\'', '`') ?: raw.trim()
        }
    }

    suspend fun summarizePrDiff(
        prTitle: String,
        filesSummary: String,
        onDelta: ((String) -> Unit)? = null
    ): Result<String> {
        val clipped = filesSummary.take(10_000)
        val systemPrompt = "你是资深代码审查专家。请用中文 Markdown 总结该 Pull Request 的改动内容，包含：\n1. **主要变更**\n2. **潜在风险与关注点**\n3. **简短审查建议**"
        val userPrompt = "PR 标题：$prTitle\n\n变更文件与 Patch：\n$clipped"
        return runPrompt(storage.config.value, systemPrompt, userPrompt, maxTokens = 900, onDelta = onDelta)
    }

    suspend fun generateReleaseNotes(
        repoName: String,
        tagName: String,
        commitsText: String,
        onDelta: ((String) -> Unit)? = null
    ): Result<String> {
        val clipped = commitsText.take(8_000)
        val systemPrompt = "你是开源项目发布经理。请根据最近的 Git Commits，用简洁清晰的中文 Markdown 生成 Release Notes，按「### ✨ 新特性」「### 🐛 问题修复」「### ⚡ 体验与性能优化」分类（无内容的分类省略），条目精炼。"
        val userPrompt = "仓库：$repoName\n版本：$tagName\n\n最近提交记录：\n$clipped"
        return runPrompt(storage.config.value, systemPrompt, userPrompt, maxTokens = 1000, onDelta = onDelta)
    }

    suspend fun draftIssueOrPr(
        repoName: String,
        isPr: Boolean,
        title: String,
        briefNote: String
    ): Result<String> {
        val systemPrompt = if (isPr) {
            "你是资深开源维护者。请根据给定的 Pull Request 标题与简短说明，用清晰规范的中文 Markdown 生成结构化的 PR 描述（包含「### 变更背景」「### 主要改动」「### 验证清单」三部分），不要输出多余寒暄。"
        } else {
            "你是资深软件工程师。请根据给定的 Issue 标题与简短想法，用清晰规范的中文 Markdown 生成结构化的 Issue 正文（包含「### 问题描述 / 需求背景」「### 复现步骤 / 预期方案」「### 补充信息」），不要输出多余寒暄。"
        }
        val userPrompt = buildString {
            appendLine("仓库：$repoName")
            appendLine("标题：$title")
            if (briefNote.isNotBlank()) appendLine("补充想法：$briefNote")
        }
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 900)
    }

    suspend fun explainCodeFile(
        filePath: String,
        content: String,
        onDelta: ((String) -> Unit)? = null
    ): Result<String> {
        val clipped = content.take(12_000)
        val systemPrompt = "你是资深软件架构师与代码审查专家。请用清晰简洁的中文 Markdown 解释给定的源码文件，包含：\n1. **文件职责与核心逻辑**\n2. **关键函数/类说明**\n3. **潜在问题或优化建议**"
        val userPrompt = "文件路径：$filePath\n\n代码内容：\n```\n$clipped\n```"
        return runPrompt(storage.config.value, systemPrompt, userPrompt, maxTokens = 1200, onDelta = onDelta)
    }

    suspend fun askRepoStream(
        repoContext: String,
        conversation: List<AiChatMessage>,
        onDelta: (String) -> Unit
    ): Result<String> {
        val sys = AiChatMessage(
            role = "system",
            content = "你是该 GitHub 仓库的专属技术顾问。请结合以下仓库上下文用简洁准确的中文 Markdown 回答用户问题；如上下文未涵盖某细节请坦诚说明。\n\n$repoContext"
        )
        val messages = listOf(sys) + conversation.takeLast(12)
        return chatCompletionStream(storage.config.value, messages, maxTokens = 1200, onDelta = onDelta)
    }

    private suspend fun runPrompt(
        config: AiAssistantConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        onDelta: ((String) -> Unit)?
    ): Result<String> {
        return if (onDelta != null) {
            chatCompletionStream(
                config = config,
                messages = listOf(
                    AiChatMessage("system", systemPrompt),
                    AiChatMessage("user", userPrompt)
                ),
                maxTokens = maxTokens,
                onDelta = onDelta
            )
        } else {
            chatCompletion(config, systemPrompt, userPrompt, maxTokens)
        }
    }

    private suspend fun chatCompletionStream(
        config: AiAssistantConfig,
        messages: List<AiChatMessage>,
        maxTokens: Int,
        onDelta: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!config.enabled) error("请先在「设置 → AI 辅助设置」中启用并配置 API Key")
            if (config.baseUrl.isBlank() || config.apiKey.isBlank() || config.model.isBlank()) {
                error("AI 配置不完整，请检查 Base URL、API Key 与 Model")
            }

            val endpoint = resolveChatCompletionsUrl(config.baseUrl)
            val payload = buildJsonObject {
                put("model", JsonPrimitive(config.model))
                put("temperature", JsonPrimitive(0.2))
                put("max_tokens", JsonPrimitive(maxTokens))
                put("stream", JsonPrimitive(true))
                put("messages", buildJsonArray {
                    messages.forEach { m ->
                        add(buildJsonObject {
                            put("role", JsonPrimitive(m.role))
                            put("content", JsonPrimitive(m.content))
                        })
                    }
                })
            }.toString()

            val request = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey}")
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val call = httpClient.newCall(request)
            val completionHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }
            try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    val bodyStr = resp.body?.string().orEmpty()
                    val errDetail = runCatching {
                        val root = json.parseToJsonElement(bodyStr).jsonObject
                        root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                    error("AI 请求失败 (${resp.code})${if (!errDetail.isNullOrBlank()) ": $errDetail" else ""}")
                }

                val contentType = resp.header("Content-Type").orEmpty()
                val body = resp.body ?: error("AI 响应体为空")

                // Fallback for non-SSE servers that return standard JSON even when stream=true
                if (contentType.contains("application/json", ignoreCase = true) &&
                    !contentType.contains("event-stream", ignoreCase = true)
                ) {
                    val bodyStr = body.string()
                    val root = json.parseToJsonElement(bodyStr).jsonObject
                    val choices = root["choices"] as? JsonArray ?: error("AI 返回格式异常：缺少 choices")
                    val first = choices.firstOrNull() as? JsonObject ?: error("AI 未返回有效内容")
                    val full = first["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                        ?: error("AI 返回内容为空")
                    onDelta(full)
                    return@runCatching full.trim()
                }

                val accumulated = StringBuilder()
                val rawFallback = StringBuilder()
                val reader = body.charStream().buffered()
                while (currentCoroutineContext().isActive) {
                    val line = reader.readLine() ?: break
                    if (rawFallback.length < 65_536) {
                        rawFallback.appendLine(line)
                    }
                    val trimmed = line.trim()
                    if (trimmed.isEmpty() || !trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.equals("[DONE]", ignoreCase = true)) break
                    val delta = parseSseDelta(data)
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(delta)
                    }
                }
                var result = accumulated.toString().trim()
                if (result.isEmpty() && rawFallback.isNotBlank()) {
                    // Fallback when a proxy/server returns standard JSON without application/json Content-Type
                    val fallbackParsed = runCatching {
                        val root = json.parseToJsonElement(rawFallback.toString().trim()).jsonObject
                        val choices = root["choices"] as? JsonArray ?: return@runCatching null
                        val first = choices.firstOrNull() as? JsonObject ?: return@runCatching null
                        first["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                    if (!fallbackParsed.isNullOrBlank()) {
                        onDelta(fallbackParsed)
                        result = fallbackParsed.trim()
                    }
                }
                if (result.isEmpty()) error("AI 未返回有效内容，请检查模型配置或稍后重试")
                result
            }
            } finally {
                completionHandle?.dispose()
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun parseSseDelta(dataJson: String): String? {
        return runCatching {
            val root = json.parseToJsonElement(dataJson).jsonObject
            val choices = root["choices"] as? JsonArray ?: return null
            val first = choices.firstOrNull() as? JsonObject ?: return null
            val deltaObj = first["delta"] as? JsonObject
            deltaObj?.get("content")?.jsonPrimitive?.contentOrNull
                ?: first["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private suspend fun chatCompletion(
        config: AiAssistantConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!config.enabled) error("请先在「设置 → AI 辅助设置」中启用并配置 API Key")
            if (config.baseUrl.isBlank() || config.apiKey.isBlank() || config.model.isBlank()) {
                error("AI 配置不完整，请检查 Base URL、API Key 与 Model")
            }

            val endpoint = resolveChatCompletionsUrl(config.baseUrl)
            val payload = buildJsonObject {
                put("model", JsonPrimitive(config.model))
                put("temperature", JsonPrimitive(0.2))
                put("max_tokens", JsonPrimitive(maxTokens))
                put("messages", buildJsonArray {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("system"))
                        put("content", JsonPrimitive(systemPrompt))
                    })
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("content", JsonPrimitive(userPrompt))
                    })
                })
            }.toString()

            val request = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey}")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errDetail = runCatching {
                        val root = json.parseToJsonElement(bodyStr).jsonObject
                        root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                    error("AI 请求失败 (${resp.code})${if (!errDetail.isNullOrBlank()) ": $errDetail" else ""}")
                }
                val root = json.parseToJsonElement(bodyStr).jsonObject
                val choices = root["choices"] as? JsonArray ?: error("AI 返回格式异常：缺少 choices")
                val first = choices.firstOrNull() as? JsonObject ?: error("AI 未返回有效内容")
                val content = first["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                    ?: error("AI 返回内容为空")
                content.trim()
            }
        }
    }

    companion object {
        fun resolveChatCompletionsUrl(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            return when {
                trimmed.endsWith("/chat/completions", ignoreCase = true) -> trimmed
                trimmed.endsWith("/v1", ignoreCase = true) -> "$trimmed/chat/completions"
                trimmed.endsWith("/openai", ignoreCase = true) -> "$trimmed/chat/completions"
                else -> "$trimmed/v1/chat/completions"
            }
        }

        fun extractErrorFocusedLog(fullLog: String, maxChars: Int = 10_000): String {
            if (fullLog.length <= maxChars) return fullLog
            val lines = fullLog.lines()
            val errorLineIndices = lines.mapIndexedNotNull { idx, line ->
                val l = line.lowercase()
                if (l.contains("error") || l.contains("exception") || l.contains("failed") || l.contains("fatal") || l.contains("##[error]")) {
                    idx
                } else null
            }
            if (errorLineIndices.isEmpty()) {
                return fullLog.takeLast(maxChars)
            }
            val selectedIndices = sortedSetOf<Int>()
            for (errIdx in errorLineIndices.takeLast(25)) {
                val start = (errIdx - 2).coerceAtLeast(0)
                val end = (errIdx + 4).coerceAtMost(lines.lastIndex)
                for (k in start..end) selectedIndices.add(k)
            }
            val tailStart = (lines.size - 20).coerceAtLeast(0)
            for (k in tailStart..lines.lastIndex) selectedIndices.add(k)

            val pickedReversed = mutableListOf<String>()
            var totalChars = 0
            for (idx in selectedIndices.descendingSet()) {
                val line = lines[idx]
                val needed = line.length + if (pickedReversed.isEmpty()) 0 else 1
                if (totalChars + needed > maxChars) break
                pickedReversed.add(line)
                totalChars += needed
            }
            return pickedReversed.asReversed().joinToString("\n").trim()
        }

        fun buildCompactDiffHint(oldText: String, newText: String, maxChars: Int = 6_000): String {
            val oldLines = oldText.lines()
            val newLines = newText.lines()
            val maxLen = maxOf(oldLines.size, newLines.size)
            val sb = StringBuilder()
            for (i in 0 until maxLen) {
                val o = oldLines.getOrNull(i)
                val n = newLines.getOrNull(i)
                if (o != n) {
                    if (o != null) sb.append("- ").append(o).append('\n')
                    if (n != null) sb.append("+ ").append(n).append('\n')
                    if (sb.length >= maxChars) break
                }
            }
            return sb.toString().ifBlank { newText.take(maxChars) }.take(maxChars)
        }
    }
}
