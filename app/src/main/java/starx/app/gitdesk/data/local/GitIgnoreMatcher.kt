package starx.app.gitdesk.data.local

import starx.app.gitdesk.domain.model.RawStagedFile
import starx.app.gitdesk.domain.model.StagedFileEntry
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitIgnoreMatcher @Inject constructor() {

    companion object {
        const val MAX_GITHUB_FILE_BYTES: Long = 100L * 1024L * 1024L
        val DEFAULT_EXCLUDE_PATTERNS = listOf(".git/", "build/", "node_modules/", ".DS_Store")
    }

    fun detectCommonRootFolder(rawFiles: List<RawStagedFile>): String? {
        if (rawFiles.isEmpty()) return null
        val firstSegments = rawFiles.mapNotNull { file ->
            val idx = file.relativePath.indexOf('/')
            if (idx > 0) file.relativePath.substring(0, idx) else return null
        }
        if (firstSegments.size != rawFiles.size) return null
        val distinct = firstSegments.distinct()
        return if (distinct.size == 1) distinct.first() else null
    }

    fun processFiles(
        rawFiles: List<RawStagedFile>,
        stripRootFolder: Boolean,
        applyGitignore: Boolean,
        useDefaultExcludes: Boolean,
        customExcludesText: String
    ): List<StagedFileEntry> {
        val commonRoot = if (stripRootFolder) detectCommonRootFolder(rawFiles) else null
        val normalized = rawFiles.map { raw ->
            val rel = if (commonRoot != null && raw.relativePath.startsWith("$commonRoot/")) {
                raw.relativePath.removePrefix("$commonRoot/")
            } else {
                raw.relativePath
            }
            raw.copy(relativePath = rel)
        }

        val gitignorePatterns = if (applyGitignore) {
            val gitignoreFile = normalized.firstOrNull { it.relativePath == ".gitignore" }
            if (gitignoreFile != null) {
                runCatching { File(gitignoreFile.absolutePath).readLines() }.getOrDefault(emptyList())
            } else emptyList()
        } else emptyList()

        val defaultList = if (useDefaultExcludes) DEFAULT_EXCLUDE_PATTERNS else emptyList()
        val customList = customExcludesText
            .split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val defaultRules = compileRules(defaultList)
        val gitignoreRules = compileRules(gitignorePatterns)
        val customRules = compileRules(customList)

        return normalized.map { file ->
            val oversized = file.sizeBytes > MAX_GITHUB_FILE_BYTES
            val reason = when {
                matchesAny(file.relativePath, defaultRules) -> "默认排除规则"
                matchesAny(file.relativePath, gitignoreRules) -> ".gitignore 规则"
                matchesAny(file.relativePath, customRules) -> "自定义排除规则"
                else -> null
            }
            StagedFileEntry(
                relativePath = file.relativePath,
                absolutePath = file.absolutePath,
                sizeBytes = file.sizeBytes,
                isOversized = oversized,
                isExcluded = reason != null,
                excludeReason = reason
            )
        }.sortedBy { it.relativePath }
    }

    private data class Rule(val regex: Regex, val dirOnly: Boolean)

    private fun compileRules(lines: List<String>): List<Rule> {
        return lines.mapNotNull { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) return@mapNotNull null
            val dirOnly = line.endsWith("/")
            val cleaned = line.trimStart('/').trimEnd('/')
            if (cleaned.isEmpty()) return@mapNotNull null
            val regexStr = buildString {
                if (!line.startsWith("/") && !cleaned.contains("/")) {
                    append("(?:^|.*/)")
                } else {
                    append("^")
                }
                for (ch in cleaned) {
                    when (ch) {
                        '*' -> append("[^/]*")
                        '?' -> append("[^/]")
                        '.', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> append("\\").append(ch)
                        else -> append(ch)
                    }
                }
                if (dirOnly) {
                    append("/.*$")
                } else {
                    append("(?:$|/.*$)")
                }
            }.replace("[^/]*[^/]*", ".*")
            Rule(Regex(regexStr), dirOnly)
        }
    }

    private fun matchesAny(relativePath: String, rules: List<Rule>): Boolean {
        return rules.any { it.regex.containsMatchIn(relativePath) }
    }
}
