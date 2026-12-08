package starx.app.gitdesk.domain.model

data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val description: String?,
    val isPrivate: Boolean,
    val isFork: Boolean,
    val isArchived: Boolean,
    val defaultBranch: String,
    val language: String?,
    val stargazersCount: Int,
    val updatedAt: String,
    val htmlUrl: String,
    val canPush: Boolean = false,
    val canAdmin: Boolean = false
)

data class GitHubRepoDetail(
    val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val description: String?,
    val homepage: String?,
    val isPrivate: Boolean,
    val isArchived: Boolean,
    val defaultBranch: String,
    val topics: List<String>,
    val hasIssues: Boolean,
    val hasWiki: Boolean,
    val hasProjects: Boolean,
    val hasDiscussions: Boolean,
    val canPush: Boolean = false,
    val canAdmin: Boolean = false
)

data class RepoBranch(
    val name: String,
    val commitSha: String,
    val isProtected: Boolean
)

data class RepoCommitSummary(
    val sha: String,
    val message: String,
    val authorName: String,
    val date: String
)

data class CreateRepoParams(
    val name: String,
    val description: String?,
    val isPrivate: Boolean,
    val autoInit: Boolean,
    val gitignoreTemplate: String?,
    val licenseTemplate: String?
)

data class UpdateRepoParams(
    val name: String,
    val description: String?,
    val homepage: String?,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val isArchived: Boolean,
    val hasIssues: Boolean,
    val hasWiki: Boolean,
    val hasProjects: Boolean,
    val hasDiscussions: Boolean,
    val topics: List<String>
)

enum class RepoFilter(val label: String) {
    ALL("全部"),
    PUBLIC("公开"),
    PRIVATE("私有"),
    FORK("Fork")
}
