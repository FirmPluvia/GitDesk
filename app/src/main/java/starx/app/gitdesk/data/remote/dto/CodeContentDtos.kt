package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RepoContentItemDto(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long = 0L,
    val type: String
)

@Serializable
data class RepoFileContentDto(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long = 0L,
    val type: String = "file",
    val content: String? = null,
    val encoding: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null
)

@Serializable
data class UpdateFileContentRequestDto(
    val message: String,
    val content: String,
    val branch: String,
    val sha: String? = null
)

@Serializable
data class DeleteFileRequestDto(
    val message: String,
    val sha: String,
    val branch: String
)
