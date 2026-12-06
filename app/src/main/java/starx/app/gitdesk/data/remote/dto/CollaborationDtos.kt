package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: String,
    val unread: Boolean = true,
    val reason: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val subject: NotificationSubjectDto,
    val repository: GitHubRepoDto
)

@Serializable
data class NotificationSubjectDto(
    val title: String = "",
    val type: String = "",
    val url: String? = null
)

@Serializable
data class RepoTagDto(
    val name: String,
    val commit: BranchCommitDto
)

@Serializable
data class MergeUpstreamRequestDto(
    val branch: String
)

@Serializable
data class MergeUpstreamResponseDto(
    val message: String = "",
    @SerialName("merge_type") val mergeType: String? = null
)
