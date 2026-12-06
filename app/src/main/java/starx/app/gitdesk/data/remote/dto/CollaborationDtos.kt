package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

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

@Serializable
data class CompareCommitsResponseDto(
    val status: String = "",
    @SerialName("ahead_by") val aheadBy: Int = 0,
    @SerialName("behind_by") val behindBy: Int = 0,
    @SerialName("total_commits") val totalCommits: Int = 0,
    val commits: List<RepoCommitListItemDto> = emptyList(),
    val files: List<RepoChangedFileDto> = emptyList()
)

@Serializable
data class OrganizationDto(
    val id: Long,
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String = "",
    val description: String? = null
)

@Serializable
data class CollaboratorDto(
    val id: Long,
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("role_name") val roleName: String? = null
)

@Serializable
data class AddCollaboratorRequestDto(
    val permission: String = "push"
)

@Serializable
data class WebhookConfigDto(
    val url: String? = null,
    @SerialName("content_type") val contentType: String = "json"
)

@Serializable
data class WebhookDto(
    val id: Long,
    val name: String = "web",
    val active: Boolean = true,
    val events: List<String> = emptyList(),
    val config: WebhookConfigDto? = null
)

@Serializable
data class CreateWebhookRequestDto(
    val name: String = "web",
    val active: Boolean = true,
    val events: List<String> = listOf("push"),
    val config: WebhookConfigDto
)

@Serializable
data class UpdatePullRequestStateDto(
    val state: String
)

@Serializable
data class CreateReactionRequestDto(
    val content: String
)

@Serializable
data class GraphQlRequestDto(
    val query: String,
    val variables: JsonObject? = null
)
