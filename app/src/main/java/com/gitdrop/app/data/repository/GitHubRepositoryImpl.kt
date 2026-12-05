package com.gitdrop.app.data.repository

import com.gitdrop.app.data.remote.GitHubApiService
import com.gitdrop.app.data.remote.dto.CreateRepoRequestDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDetailDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDto
import com.gitdrop.app.data.remote.dto.ReplaceTopicsRequestDto
import com.gitdrop.app.data.remote.dto.UpdateRepoRequestDto
import com.gitdrop.app.domain.model.CreateRepoParams
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.GitHubRepoDetail
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoCommitSummary
import com.gitdrop.app.domain.model.UpdateRepoParams
import com.gitdrop.app.domain.repository.GitHubRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubRepositoryImpl @Inject constructor(
    private val apiService: GitHubApiService,
    private val json: Json
) : GitHubRepository {

    override suspend fun listRepositories(page: Int, perPage: Int): Result<List<GitHubRepo>> {
        return runCatching {
            apiService.listUserRepos(page = page, perPage = perPage).map { it.toDomain() }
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

    override suspend fun listCommits(owner: String, repo: String, branch: String): Result<List<RepoCommitSummary>> {
        return runCatching {
            apiService.listCommits(owner, repo, branch).map { dto ->
                RepoCommitSummary(
                    sha = dto.sha,
                    message = dto.commit.message,
                    authorName = dto.commit.author?.name ?: "Unknown",
                    date = dto.commit.author?.date ?: ""
                )
            }
        }
    }

    override suspend fun createRepository(params: CreateRepoParams): Result<GitHubRepo> {
        return runCatching {
            val resp = apiService.createRepository(
                CreateRepoRequestDto(
                    name = params.name.trim(),
                    description = params.description?.trim()?.ifBlank { null },
                    private = params.isPrivate,
                    autoInit = params.autoInit,
                    gitignoreTemplate = params.gitignoreTemplate?.ifBlank { null },
                    licenseTemplate = params.licenseTemplate?.ifBlank { null }
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "创建仓库失败"))
            }
            resp.body()?.toDomain() ?: throw IllegalStateException("未返回仓库信息")
        }
    }

    override suspend fun getRepositoryDetail(owner: String, repo: String): Result<GitHubRepoDetail> {
        return runCatching {
            val resp = apiService.getRepositoryDetail(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取仓库详情失败"))
            }
            resp.body()?.toDetailDomain() ?: throw IllegalStateException("未返回仓库详情")
        }
    }

    override suspend fun updateRepository(
        owner: String,
        repo: String,
        params: UpdateRepoParams
    ): Result<GitHubRepoDetail> {
        return runCatching {
            val resp = apiService.updateRepository(
                owner = owner,
                repo = repo,
                body = UpdateRepoRequestDto(
                    name = params.name.trim(),
                    description = params.description?.trim(),
                    homepage = params.homepage?.trim(),
                    private = params.isPrivate,
                    defaultBranch = params.defaultBranch,
                    archived = params.isArchived,
                    hasIssues = params.hasIssues,
                    hasWiki = params.hasWiki,
                    hasProjects = params.hasProjects,
                    hasDiscussions = params.hasDiscussions
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "更新仓库设置失败"))
            }
            val updated = resp.body() ?: throw IllegalStateException("未返回更新结果")
            val topicsResp = apiService.replaceTopics(
                owner = updated.owner.login,
                repo = updated.name,
                body = ReplaceTopicsRequestDto(params.topics.map { it.trim().lowercase() }.filter { it.isNotEmpty() })
            )
            val finalTopics = if (topicsResp.isSuccessful) {
                topicsResp.body()?.names ?: params.topics
            } else {
                updated.topics
            }
            updated.toDetailDomain().copy(topics = finalTopics)
        }
    }

    override suspend fun deleteRepository(owner: String, repo: String): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteRepository(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除仓库失败（请确认 Token 包含 delete_repo 权限）"))
            }
        }
    }

    private fun parseError(resp: Response<*>, fallback: String): String {
        val raw = runCatching { resp.errorBody()?.string() }.getOrNull()
        val msg = if (!raw.isNullOrBlank()) {
            runCatching {
                json.parseToJsonElement(raw).jsonObject["message"]?.jsonPrimitive?.content
            }.getOrNull()
        } else null
        return if (!msg.isNullOrBlank()) "$fallback (HTTP ${resp.code()}): $msg" else "$fallback: HTTP ${resp.code()}"
    }

    private fun GitHubRepoDto.toDomain() = GitHubRepo(
        id = id,
        name = name,
        fullName = fullName,
        ownerLogin = owner.login,
        description = description,
        isPrivate = private,
        isFork = fork,
        isArchived = archived,
        defaultBranch = defaultBranch,
        language = language,
        stargazersCount = stargazersCount,
        updatedAt = updatedAt,
        htmlUrl = htmlUrl
    )

    private fun GitHubRepoDetailDto.toDetailDomain() = GitHubRepoDetail(
        id = id,
        name = name,
        fullName = fullName,
        ownerLogin = owner.login,
        description = description,
        homepage = homepage,
        isPrivate = private,
        isArchived = archived,
        defaultBranch = defaultBranch,
        topics = topics,
        hasIssues = hasIssues,
        hasWiki = hasWiki,
        hasProjects = hasProjects,
        hasDiscussions = hasDiscussions
    )
}
