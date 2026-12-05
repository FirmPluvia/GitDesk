package starx.app.gitdesk.domain.model

import kotlinx.serialization.Serializable

enum class PickerMode(val label: String) {
    SAF("系统文件选择器 (SAF)"),
    BUILTIN("App 内置浏览器")
}

enum class FileSortOrder(val label: String) {
    NAME_ASC("按名称"),
    SIZE_DESC("按大小"),
    DATE_DESC("按修改时间")
}

enum class WorkspaceSourceType(val label: String) {
    FOLDER("文件夹"),
    ARCHIVE("压缩包"),
    MULTI_SELECT("多选文件/目录")
}

data class BrowserEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val isHidden: Boolean = name.startsWith("."),
    val isRootPath: Boolean = false
)

data class RawStagedFile(
    val relativePath: String,
    val absolutePath: String,
    val sizeBytes: Long
)

data class StagedFileEntry(
    val relativePath: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val isOversized: Boolean,
    val isExcluded: Boolean,
    val excludeReason: String? = null
)

data class PreparedWorkspace(
    val sessionId: String,
    val sourceName: String,
    val sourceType: WorkspaceSourceType,
    val stagingDirPath: String,
    val rawFiles: List<RawStagedFile>,
    val stripRootFolder: Boolean,
    val canStripRootFolder: Boolean,
    val detectedRootFolderName: String?,
    val applyGitignore: Boolean,
    val useDefaultExcludes: Boolean,
    val customExcludesText: String,
    val processedFiles: List<StagedFileEntry>
) {
    val includedFiles: List<StagedFileEntry>
        get() = processedFiles.filter { !it.isExcluded && !it.isOversized }

    val excludedFiles: List<StagedFileEntry>
        get() = processedFiles.filter { it.isExcluded }

    val oversizedFiles: List<StagedFileEntry>
        get() = processedFiles.filter { it.isOversized }

    val totalIncludedBytes: Long
        get() = includedFiles.sumOf { it.sizeBytes }
}

@Serializable
data class RecentSourceRecord(
    val uriOrPath: String,
    val displayName: String,
    val isSafUri: Boolean,
    val isArchive: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)
