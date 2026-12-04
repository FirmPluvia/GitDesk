package com.gitdrop.app.data.repository

import com.gitdrop.app.data.remote.GitHubApiService
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.repository.GitHubRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubRepositoryImpl @Inject constructor(
    private val apiService: GitHubApiService
) : GitHubRepository {

    override suspend fun listRepositories(page: Int, perPage: Int): Result<List<GitHubRepo>> {
        return runCatching {
            apiService.listUserRepos(page = page, perPage = perPage).map { dto ->
                GitHubRepo(
                    id = dto.id,
                    name = dto.name,
                    fullName = dto.fullName,
                    ownerLogin = dto.owner.login,
                    description = dto.description,
                    isPrivate = dto.private,
                    isFork = dto.fork,
                    isArchived = dto.archived,
                    defaultBranch = dto.defaultBranch,
                    language = dto.language,
                    stargazersCount = dto.stargazersCount,
                    updatedAt = dto.updatedAt,
                    htmlUrl = dto.htmlUrl
                )
            }
        }
    }

    override suspend fun listBranches(owner: String, repo: String): Result<List<RepoBranch>> {
        return runCatching {
            apiService.listBranches(owner, repo).map { dto ->
                RepoBranch(
                    name = dto.name,
                    commitSha = dto.commit.sha,
                    isProtected = dto.isProtected
                )
            }
        }
    }
}
