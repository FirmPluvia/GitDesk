package com.gitdrop.app.domain.repository

import com.gitdrop.app.domain.model.CreateRepoParams
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.GitHubRepoDetail
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoCommitSummary
import com.gitdrop.app.domain.model.RepoFileContent
import com.gitdrop.app.domain.model.RepoTreeItem
import com.gitdrop.app.domain.model.UpdateRepoParams

interface GitHubRepository {
    suspend fun listRepositories(page: Int = 1, perPage: Int = 50): Result<List<GitHubRepo>>
    suspend fun listBranches(owner: String, repo: String): Result<List<RepoBranch>>
    suspend fun listCommits(owner: String, repo: String, branch: String): Result<List<RepoCommitSummary>>
    suspend fun createRepository(params: CreateRepoParams): Result<GitHubRepo>
    suspend fun getRepositoryDetail(owner: String, repo: String): Result<GitHubRepoDetail>
    suspend fun updateRepository(owner: String, repo: String, params: UpdateRepoParams): Result<GitHubRepoDetail>
    suspend fun deleteRepository(owner: String, repo: String): Result<Unit>

    // Code viewer & editor
    suspend fun listDirectoryContents(owner: String, repo: String, path: String, branch: String): Result<List<RepoTreeItem>>
    suspend fun getFileContent(owner: String, repo: String, path: String, branch: String): Result<RepoFileContent>
    suspend fun saveFileContent(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        content: String,
        message: String,
        sha: String?
    ): Result<String>
    suspend fun deleteFile(owner: String, repo: String, path: String, branch: String, sha: String, message: String): Result<Unit>
}
