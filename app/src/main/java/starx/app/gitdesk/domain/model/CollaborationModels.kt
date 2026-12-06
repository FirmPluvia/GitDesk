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
