package com.gitdrop.app.domain.model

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
    val htmlUrl: String
)

data class RepoBranch(
    val name: String,
    val commitSha: String,
    val isProtected: Boolean
)

enum class RepoFilter(val label: String) {
    ALL("全部"),
    PUBLIC("公开"),
    PRIVATE("私有"),
    FORK("Fork")
}
