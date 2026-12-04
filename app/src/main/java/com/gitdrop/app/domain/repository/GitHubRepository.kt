package com.gitdrop.app.domain.repository

import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.RepoBranch

interface GitHubRepository {
    suspend fun listRepositories(page: Int = 1, perPage: Int = 50): Result<List<GitHubRepo>>
    suspend fun listBranches(owner: String, repo: String): Result<List<RepoBranch>>
}
