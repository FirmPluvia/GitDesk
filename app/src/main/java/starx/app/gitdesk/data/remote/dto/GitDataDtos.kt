package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitRefDto(
    val ref: String,
    @SerialName("object") val obj: GitRefObjectDto
)

@Serializable
data class GitRefObjectDto(
    val sha: String,
    val type: String
)

@Serializable
data class GitCommitDetailDto(
    val sha: String,
    val tree: GitTreeRefDto,
    val message: String = ""
)

@Serializable
data class GitTreeRefDto(
    val sha: String
)

@Serializable
data class GitTreeResponseDto(
    val sha: String,
    val truncated: Boolean = false,
    val tree: List<GitTreeNodeDto> = emptyList()
)

@Serializable
data class GitTreeNodeDto(
    val path: String,
    val mode: String,
    val type: String,
    val sha: String,
    val size: Long? = null
)

@Serializable
data class CreateBlobRequestDto(
    val content: String,
    val encoding: String = "base64"
)

@Serializable
data class CreateBlobResponseDto(
    val sha: String
)

@Serializable
data class CreateTreeItemDto(
    val path: String,
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String? = null
)

@Serializable
data class CreateTreeRequestDto(
    @SerialName("base_tree") val baseTree: String? = null,
    val tree: List<CreateTreeItemDto>
)

@Serializable
data class CreateTreeResponseDto(
    val sha: String
)

@Serializable
data class CreateCommitRequestDto(
    val message: String,
    val tree: String,
    val parents: List<String> = emptyList()
)

@Serializable
data class CreateCommitResponseDto(
    val sha: String,
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class UpdateRefRequestDto(
    val sha: String,
    val force: Boolean = false
)

@Serializable
data class CreateRefRequestDto(
    val ref: String,
    val sha: String
)

@Serializable
data class PutFileContentRequestDto(
    val message: String,
    val content: String,
    val branch: String? = null
)

@Serializable
data class PutFileContentResponseDto(
    val commit: GitTreeRefDto
)
