package com.gitdrop.app.data.repository

import android.util.Base64
import com.gitdrop.app.data.remote.GitHubApiService
import com.gitdrop.app.data.remote.dto.CreateRepoRequestDto
import com.gitdrop.app.data.remote.dto.DeleteFileRequestDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDetailDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDto
import com.gitdrop.app.data.remote.dto.ReplaceTopicsRequestDto
import com.gitdrop.app.data.remote.dto.RepoContentItemDto
import com.gitdrop.app.data.remote.dto.RepoFileContentDto
import com.gitdrop.app.data.remote.dto.UpdateFileContentRequestDto
import com.gitdrop.app.data.remote.dto.UpdateRepoRequestDto
import com.gitdrop.app.domain.model.CreateRepoParams
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.GitHubRepoDetail
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoCommitSummary
import com.gitdrop.app.domain.model.RepoFileContent
import com.gitdrop.app.domain.model.RepoTreeItem
import com.gitdrop.app.domain.model.UpdateRepoParams
import com.gitdrop.app.domain.repository.GitHubRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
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

    override suspend fun listDirectoryContents(
        owner: String,
        repo: String,
        path: String,
        branch: String
    ): Result<List<RepoTreeItem>> {
        return runCatching {
            val cleanPath = path.trim('/')
            val resp = apiService.getContents(owner, repo, cleanPath, branch)
            if (!resp.isSuccessful) {
                if (resp.code() == 404 && cleanPath.isEmpty()) {
                    return@runCatching emptyList()
                }
                throw IllegalStateException(parseError(resp, "读取目录失败"))
            }
            val element = resp.body() ?: return@runCatching emptyList()
            if (element !is JsonArray) {
                throw IllegalStateException("目标路径不是目录")
            }
            val items = json.decodeFromJsonElement<List<RepoContentItemDto>>(element)
            items.map { dto ->
                RepoTreeItem(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    sizeBytes = dto.size,
                    isDirectory = dto.type == "dir"
                )
            }.sortedWith(compareByDescending<RepoTreeItem> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    override suspend fun getFileContent(
        owner: String,
        repo: String,
        path: String,
        branch: String
    ): Result<RepoFileContent> {
        return runCatching {
            val resp = apiService.getContents(owner, repo, path.trim('/'), branch)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "读取文件失败"))
            }
            val element = resp.body() ?: throw IllegalStateException("未获取到文件内容")
            if (element !is JsonObject) {
                throw IllegalStateException("目标路径不是文件")
            }
            val dto = json.decodeFromJsonElement<RepoFileContentDto>(element)
            if (dto.size > 512 * 1024 || dto.content == null || isBinaryExtension(dto.name)) {
                return@runCatching RepoFileContent(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    sizeBytes = dto.size,
                    textContent = null,
                    isBinaryOrTooLarge = true
                )
            }
            val rawB64 = dto.content.replace("\n", "").replace("\r", "")
            val decodedBytes = Base64.decode(rawB64, Base64.DEFAULT)
            val isBinaryBytes = decodedBytes.take(1024).any { it == 0.toByte() }
            if (isBinaryBytes) {
                RepoFileContent(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    sizeBytes = dto.size,
                    textContent = null,
                    isBinaryOrTooLarge = true
                )
            } else {
                RepoFileContent(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    sizeBytes = dto.size,
                    textContent = String(decodedBytes, Charsets.UTF_8),
                    isBinaryOrTooLarge = false
                )
            }
        }
    }

    override suspend fun saveFileContent(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        content: String,
        message: String,
        sha: String?
    ): Result<String> {
        return runCatching {
            val b64 = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val resp = apiService.updateFileContent(
                owner = owner,
                repo = repo,
                path = path.trim('/'),
                body = UpdateFileContentRequestDto(
                    message = message.trim().ifBlank { "update ${path.substringAfterLast('/')}" },
                    content = b64,
                    branch = branch,
                    sha = sha
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "保存文件失败"))
            }
            resp.body()?.commit?.sha ?: ""
        }
    }

    override suspend fun deleteFile(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        sha: String,
        message: String
    ): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteFileContent(
                owner = owner,
                repo = repo,
                path = path.trim('/'),
                body = DeleteFileRequestDto(
                    message = message.trim().ifBlank { "delete ${path.substringAfterLast('/')}" },
                    sha = sha,
                    branch = branch
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除文件失败"))
            }
        }
    }

    private fun isBinaryExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "ico", "pdf", "zip", "jar", "apk", "so", "ttf", "otf", "woff2", "mp4", "mp3", "exe", "bin", "class", "dex")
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
