package starx.app.gitdesk.domain.model

data class RepoTreeItem(
    val name: String,
    val path: String,
    val sha: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

data class RepoFileContent(
    val name: String,
    val path: String,
    val sha: String,
    val sizeBytes: Long,
    val textContent: String?,
    val isBinaryOrTooLarge: Boolean,
    val downloadUrl: String? = null,
    val isImage: Boolean = false
)
