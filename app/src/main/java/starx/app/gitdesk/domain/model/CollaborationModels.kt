package starx.app.gitdesk.domain.model

enum class RepoListScope(val label: String) {
    MY_REPOS("我的仓库"),
    STARRED("我 Star 的")
}

data class GitHubNotification(
    val id: String,
    val unread: Boolean,
    val reason: String,
    val updatedAt: String,
    val subjectTitle: String,
    val subjectType: String,
    val subjectUrl: String?,
    val repo: GitHubRepo
)

data class RepoTag(
    val name: String,
    val commitSha: String
)

data class SyncForkResult(
    val message: String,
    val mergeType: String? = null
)

data class RepoCompareResult(
    val status: String,
    val aheadBy: Int,
    val behindBy: Int,
    val totalCommits: Int,
    val commits: List<RepoCommitSummary>,
    val files: List<RepoChangedFile>
)

data class GitHubOrganization(
    val id: Long,
    val login: String,
    val avatarUrl: String,
    val description: String
)

data class RepoCollaborator(
    val id: Long,
    val login: String,
    val avatarUrl: String,
    val roleName: String
)

data class RepoWebhook(
    val id: Long,
    val name: String,
    val active: Boolean,
    val events: List<String>,
    val url: String
)

data class RepoDiscussionCategory(
    val id: String,
    val name: String,
    val description: String = "",
    val isAnswerable: Boolean = false
)

data class RepoDiscussionPage(
    val repositoryId: String,
    val categories: List<RepoDiscussionCategory>,
    val discussions: List<RepoDiscussion>,
    val endCursor: String?,
    val hasNextPage: Boolean
)

data class RepoDiscussion(
    val id: String,
    val number: Int,
    val title: String,
    val body: String,
    val categoryName: String,
    val authorLogin: String,
    val createdAt: String,
    val commentsCount: Int,
    val url: String,
    val isClosed: Boolean = false,
    val isAnswered: Boolean = false,
    val isAnswerable: Boolean = false,
    val viewerCanClose: Boolean = false,
    val viewerCanReopen: Boolean = false
)

data class RepoDiscussionComment(
    val id: String,
    val body: String,
    val authorLogin: String,
    val createdAt: String,
    val isAnswer: Boolean = false,
    val viewerCanMarkAsAnswer: Boolean = false,
    val viewerCanUnmarkAsAnswer: Boolean = false,
    val replies: List<RepoDiscussionComment> = emptyList()
)
