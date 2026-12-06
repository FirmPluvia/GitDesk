package starx.app.gitdesk.domain.model

data class DashboardIssueItem(
    val id: Long,
    val number: Int,
    val title: String,
    val repoFullName: String,
    val state: String,
    val isPullRequest: Boolean,
    val authorLogin: String,
    val updatedAt: String,
    val commentsCount: Int,
    val htmlUrl: String
)

data class ActivityFeedItem(
    val id: String,
    val type: String,
    val actorLogin: String,
    val actorAvatarUrl: String?,
    val repoFullName: String,
    val summary: String,
    val createdAt: String
)
