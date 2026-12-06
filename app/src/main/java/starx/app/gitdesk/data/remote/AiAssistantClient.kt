package starx.app.gitdesk.data.remote

import kotlinx.coroutines.Dispatchers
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

    suspend fun diagnoseActionsLog(jobTitle: String, fullLog: String): Result<String> {
        val snippet = extractErrorFocusedLog(fullLog, maxChars = 10_000)
        val systemPrompt = "你是资深 Android / CI/CD 工程师。请基于给定的 GitHub Actions 日志，用简洁的中文 Markdown 输出：\n1. **核心报错原因**\n2. **定位位置**\n3. **具体修复建议**"
        val userPrompt = "Job: $jobTitle\n\n日志片段:\n```\n$snippet\n```"
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 900)
    }

    suspend fun processReadme(repoName: String, readmeText: String, mode: ReadmeAiMode): Result<String> {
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
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 1400)
    }

    suspend fun generateCommitMessage(filePath: String, oldContent: String, newContent: String): Result<String> {
        val diffHint = buildCompactDiffHint(oldContent, newContent, maxChars = 6_000)
        val systemPrompt = "你是 Git 提交规范助手。请根据文件改动生成 1 条简洁的 Conventional Commit 标题（例如 feat: ... / fix: ... / docs: ... / refactor: ...），不超过 72 个字符，只输出这一行提交信息，不要任何解释或引号。"
        val userPrompt = "文件：$filePath\n\n变更内容：\n$diffHint"
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 80).map { raw ->
            raw.lines().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '\'', '`') ?: raw.trim()
        }
    }

    suspend fun summarizePrDiff(prTitle: String, filesSummary: String): Result<String> {
        val clipped = filesSummary.take(10_000)
        val systemPrompt = "你是资深代码审查专家。请用中文 Markdown 总结该 Pull Request 的改动内容，包含：\n1. **主要变更**\n2. **潜在风险与关注点**\n3. **简短审查建议**"
        val userPrompt = "PR 标题：$prTitle\n\n变更文件与 Patch：\n$clipped"
        return chatCompletion(storage.config.value, systemPrompt, userPrompt, maxTokens = 900)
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
