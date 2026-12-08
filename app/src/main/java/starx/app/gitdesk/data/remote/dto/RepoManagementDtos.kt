package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateRepoRequestDto(
    val name: String,
    val description: String? = null,
    val private: Boolean = false,
    @SerialName("auto_init") val autoInit: Boolean = false,
    @SerialName("gitignore_template") val gitignoreTemplate: String? = null,
    @SerialName("license_template") val licenseTemplate: String? = null
)

@Serializable
data class GitHubRepoDetailDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val owner: RepoOwnerDto,
    val description: String? = null,
    val homepage: String? = null,
    val private: Boolean = false,
    val fork: Boolean = false,
    val archived: Boolean = false,
    @SerialName("default_branch") val defaultBranch: String = "main",
    val topics: List<String> = emptyList(),
    @SerialName("has_issues") val hasIssues: Boolean = true,
    @SerialName("has_wiki") val hasWiki: Boolean = true,
    @SerialName("has_projects") val hasProjects: Boolean = true,
    @SerialName("has_discussions") val hasDiscussions: Boolean = false,
    val language: String? = null,
    @SerialName("stargazers_count") val stargazersCount: Int = 0,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val permissions: RepoPermissionsDto? = null
)

@Serializable
data class UpdateRepoRequestDto(
    val name: String? = null,
    val description: String? = null,
    val homepage: String? = null,
    val private: Boolean? = null,
    @SerialName("default_branch") val defaultBranch: String? = null,
    val archived: Boolean? = null,
    @SerialName("has_issues") val hasIssues: Boolean? = null,
    @SerialName("has_wiki") val hasWiki: Boolean? = null,
    @SerialName("has_projects") val hasProjects: Boolean? = null,
    @SerialName("has_discussions") val hasDiscussions: Boolean? = null
)

@Serializable
data class ReplaceTopicsRequestDto(
    val names: List<String>
)

@Serializable
data class ReplaceTopicsResponseDto(
    val names: List<String> = emptyList()
)

@Serializable
data class RepoCommitListItemDto(
    val sha: String,
    val commit: CommitInnerDto
)

@Serializable
data class CommitInnerDto(
    val message: String,
    val author: CommitAuthorDto? = null
)

@Serializable
data class CommitAuthorDto(
    val name: String = "",
    val date: String = ""
)
