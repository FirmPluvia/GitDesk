package starx.app.gitdesk.domain.model

data class RepoContributor(
    val id: Long,
    val login: String,
    val avatarUrl: String?,
    val contributions: Int,
    val htmlUrl: String
)

data class GitHubGist(
    val id: String,
    val description: String,
    val isPublic: Boolean,
    val htmlUrl: String,
    val updatedAt: String,
    val files: List<GitHubGistFile>
)

data class GitHubGistFile(
    val filename: String,
    val language: String?,
    val sizeBytes: Long,
    val content: String? = null
)

data class ContributionDay(
    val date: String,
    val count: Int
)
