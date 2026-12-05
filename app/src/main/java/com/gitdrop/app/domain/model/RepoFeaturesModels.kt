package com.gitdrop.app.domain.model

data class RepoIssue(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String,
    val state: String,
    val authorLogin: String,
    val commentsCount: Int,
    val createdAt: String
)

data class RepoComment(
    val id: Long,
    val body: String,
    val authorLogin: String,
    val createdAt: String
)

data class RepoPullRequest(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String,
    val state: String,
    val authorLogin: String,
    val headBranch: String,
    val baseBranch: String,
    val isMerged: Boolean,
    val additions: Int,
    val deletions: Int,
    val changedFiles: Int,
    val createdAt: String
)

data class RepoWorkflow(
    val id: Long,
    val name: String,
    val path: String,
    val state: String
)

data class RepoWorkflowRun(
    val id: Long,
    val title: String,
    val runNumber: Int,
    val event: String,
    val status: String,
    val conclusion: String?,
    val branch: String,
    val actorLogin: String,
    val createdAt: String,
    val htmlUrl: String
)

data class RepoWorkflowJob(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val steps: List<RepoWorkflowStep>
)

data class RepoWorkflowStep(
    val number: Int,
    val name: String,
    val status: String,
    val conclusion: String?
)

data class RepoRelease(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val isPrerelease: Boolean,
    val createdAt: String,
    val assets: List<RepoReleaseAsset>
)

data class RepoReleaseAsset(
    val id: Long,
    val name: String,
    val sizeBytes: Long,
    val downloadCount: Int,
    val downloadUrl: String
)
