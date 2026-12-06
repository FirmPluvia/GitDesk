package starx.app.gitdesk.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import starx.app.gitdesk.data.local.SecretEncryptionHelper
import starx.app.gitdesk.data.remote.GitHubApiService
import starx.app.gitdesk.data.remote.dto.PutRepoSecretRequestDto
import starx.app.gitdesk.data.remote.dto.UpsertRepoVariableRequestDto
import starx.app.gitdesk.data.remote.dto.CreateCommentRequestDto
import starx.app.gitdesk.data.remote.dto.CreateIssueRequestDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestReviewDto
import starx.app.gitdesk.data.remote.dto.CreateRefRequestDto
import starx.app.gitdesk.data.remote.dto.CreateRepoRequestDto
import starx.app.gitdesk.data.remote.dto.MergeUpstreamRequestDto
import starx.app.gitdesk.data.remote.dto.DeleteFileRequestDto
import starx.app.gitdesk.data.remote.dto.DispatchWorkflowRequestDto
import starx.app.gitdesk.data.remote.dto.GitHubRepoDetailDto
import starx.app.gitdesk.data.remote.dto.GistDto
import starx.app.gitdesk.data.remote.dto.GistFileContentDto
import starx.app.gitdesk.data.remote.dto.GitHubRepoDto
import starx.app.gitdesk.data.remote.dto.UpsertGistRequestDto
import java.time.LocalDate
import starx.app.gitdesk.data.remote.dto.MergePullRequestDto
import starx.app.gitdesk.data.remote.dto.ReplaceTopicsRequestDto
import starx.app.gitdesk.data.remote.dto.RepoContentItemDto
import starx.app.gitdesk.data.remote.dto.RepoFileContentDto
import starx.app.gitdesk.data.remote.dto.UpdateFileContentRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateIssueRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateRepoRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateUserProfileRequestDto
import starx.app.gitdesk.data.remote.dto.UpsertReleaseRequestDto
import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.ExploreCodeItem
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubNotification
import starx.app.gitdesk.domain.model.ContributionDay
import starx.app.gitdesk.domain.model.GitHubGist
import starx.app.gitdesk.domain.model.GitHubGistFile
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoContributor
import starx.app.gitdesk.domain.model.RepoTag
import starx.app.gitdesk.domain.model.SyncForkResult
import starx.app.gitdesk.domain.model.GitHubRepoDetail
import starx.app.gitdesk.domain.model.GitHubUserProfile
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoComment
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoCheckAnnotation
import starx.app.gitdesk.domain.model.RepoCommitDetail
import starx.app.gitdesk.domain.model.RepoCommitSummary
import starx.app.gitdesk.domain.model.RepoFileContent
import starx.app.gitdesk.domain.model.RepoIssue
import starx.app.gitdesk.domain.model.RepoPullRequest
import starx.app.gitdesk.domain.model.RepoRelease
import starx.app.gitdesk.domain.model.RepoSecret
import starx.app.gitdesk.domain.model.RepoVariable
import starx.app.gitdesk.domain.model.RepoReleaseAsset
import starx.app.gitdesk.domain.model.RepoTreeItem
import starx.app.gitdesk.domain.model.RepoWorkflow
import starx.app.gitdesk.domain.model.RepoWorkflowArtifact
import starx.app.gitdesk.domain.model.RepoWorkflowJob
import starx.app.gitdesk.domain.model.RepoWorkflowRun
import starx.app.gitdesk.domain.model.RepoWorkflowStep
import starx.app.gitdesk.domain.model.UpdateRepoParams
import starx.app.gitdesk.domain.repository.GitHubRepository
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
    @ApplicationContext private val context: Context,
    private val apiService: GitHubApiService,
    private val json: Json,
    private val secretEncryptionHelper: SecretEncryptionHelper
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

    override suspend fun listCommits(owner: String, repo: String, branch: String, page: Int): Result<List<RepoCommitSummary>> {
        return runCatching {
            apiService.listCommits(owner, repo, branch, page = page).map { dto ->
                RepoCommitSummary(
                    sha = dto.sha,
                    message = dto.commit.message,
                    authorName = dto.commit.author?.name ?: "Unknown",
                    date = dto.commit.author?.date ?: ""
                )
            }
        }
    }

    override suspend fun getCommitDetail(owner: String, repo: String, sha: String): Result<RepoCommitDetail> {
        return runCatching {
            val resp = apiService.getCommitDetail(owner, repo, sha)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Commit 详情失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回 Commit 详情")
            RepoCommitDetail(
                sha = dto.sha,
                message = dto.commit.message,
                authorName = dto.commit.author?.name ?: "Unknown",
                date = dto.commit.author?.date ?: "",
                additions = dto.stats?.additions ?: 0,
                deletions = dto.stats?.deletions ?: 0,
                files = dto.files.map { f ->
                    RepoChangedFile(f.filename, f.status, f.additions, f.deletions, f.patch)
                }
            )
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

    override suspend fun isStarred(owner: String, repo: String): Boolean {
        return runCatching { apiService.checkStarred(owner, repo).code() == 204 }.getOrDefault(false)
    }

    override suspend fun setStarred(owner: String, repo: String, starred: Boolean): Result<Unit> {
        return runCatching {
            val resp = if (starred) apiService.starRepository(owner, repo) else apiService.unstarRepository(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "Star 操作失败"))
            }
        }
    }

    override suspend fun getReadmeText(owner: String, repo: String, branch: String): Result<String?> {
        return runCatching {
            val resp = apiService.getReadme(owner, repo, branch)
            if (resp.code() == 404) return@runCatching null
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "读取 README 失败"))
            val b64 = resp.body()?.content?.replace("\n", "")?.replace("\r", "") ?: return@runCatching null
            String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
        }
    }

    override suspend fun listIssues(owner: String, repo: String, state: String, page: Int): Result<List<RepoIssue>> {
        return runCatching {
            apiService.listIssues(owner, repo, state, page = page)
                .filter { it.pullRequestRef == null }
                .map { dto ->
                    RepoIssue(
                        id = dto.id,
                        number = dto.number,
                        title = dto.title,
                        body = dto.body.orEmpty(),
                        state = dto.state,
                        authorLogin = dto.user.login,
                        commentsCount = dto.comments,
                        labels = dto.labels.map { it.name },
                        createdAt = dto.createdAt,
                        updatedAt = dto.updatedAt
                    )
                }
        }
    }

    override suspend fun createIssue(owner: String, repo: String, title: String, body: String): Result<RepoIssue> {
        return runCatching {
            val resp = apiService.createIssue(owner, repo, CreateIssueRequestDto(title.trim(), body.trim().ifBlank { null }))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "创建 Issue 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回 Issue")
            RepoIssue(dto.id, dto.number, dto.title, dto.body.orEmpty(), dto.state, dto.user.login, dto.comments, dto.labels.map { it.name }, dto.createdAt, dto.updatedAt)
        }
    }

    override suspend fun updateIssue(owner: String, repo: String, issueNumber: Int, title: String?, body: String?, state: String?): Result<RepoIssue> {
        return runCatching {
            val resp = apiService.updateIssue(
                owner,
                repo,
                issueNumber,
                UpdateIssueRequestDto(state = state, title = title?.trim(), body = body)
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "更新 Issue 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回 Issue")
            RepoIssue(dto.id, dto.number, dto.title, dto.body.orEmpty(), dto.state, dto.user.login, dto.comments, dto.labels.map { it.name }, dto.createdAt, dto.updatedAt)
        }
    }

    override suspend fun listIssueComments(owner: String, repo: String, issueNumber: Int): Result<List<RepoComment>> {
        return runCatching {
            apiService.listIssueComments(owner, repo, issueNumber).map {
                RepoComment(it.id, it.body, it.user.login, it.createdAt)
            }
        }
    }

    override suspend fun addIssueComment(owner: String, repo: String, issueNumber: Int, body: String): Result<RepoComment> {
        return runCatching {
            val resp = apiService.createIssueComment(owner, repo, issueNumber, CreateCommentRequestDto(body.trim()))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "发表评论失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回评论")
            RepoComment(dto.id, dto.body, dto.user.login, dto.createdAt)
        }
    }

    override suspend fun listPullRequests(owner: String, repo: String, state: String, page: Int): Result<List<RepoPullRequest>> {
        return runCatching {
            apiService.listPullRequests(owner, repo, state, page = page).map { dto ->
                RepoPullRequest(
                    id = dto.id,
                    number = dto.number,
                    title = dto.title,
                    body = dto.body.orEmpty(),
                    state = dto.state,
                    authorLogin = dto.user.login,
                    headBranch = dto.head.ref,
                    baseBranch = dto.base.ref,
                    isMerged = dto.merged,
                    additions = dto.additions,
                    deletions = dto.deletions,
                    changedFiles = dto.changedFiles,
                    createdAt = dto.createdAt
                )
            }
        }
    }

    override suspend fun getPullRequestDetail(owner: String, repo: String, pullNumber: Int): Result<RepoPullRequest> {
        return runCatching {
            val resp = apiService.getPullRequestDetail(owner, repo, pullNumber)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 PR 详情失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回 PR 详情")
            RepoPullRequest(
                id = dto.id,
                number = dto.number,
                title = dto.title,
                body = dto.body.orEmpty(),
                state = dto.state,
                authorLogin = dto.user.login,
                headBranch = dto.head.ref,
                baseBranch = dto.base.ref,
                isMerged = dto.merged,
                additions = dto.additions,
                deletions = dto.deletions,
                changedFiles = dto.changedFiles,
                createdAt = dto.createdAt
            )
        }
    }

    override suspend fun listPullRequestFiles(owner: String, repo: String, pullNumber: Int): Result<List<RepoChangedFile>> {
        return runCatching {
            apiService.listPullRequestFiles(owner, repo, pullNumber).map { f ->
                RepoChangedFile(f.filename, f.status, f.additions, f.deletions, f.patch)
            }
        }
    }

    override suspend fun mergePullRequest(owner: String, repo: String, pullNumber: Int, commitTitle: String?, mergeMethod: String): Result<Unit> {
        return runCatching {
            val resp = apiService.mergePullRequest(owner, repo, pullNumber, MergePullRequestDto(commitTitle, mergeMethod))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "合并 PR 失败"))
        }
    }

    override suspend fun listWorkflows(owner: String, repo: String): Result<List<RepoWorkflow>> {
        return runCatching {
            val resp = apiService.listWorkflows(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Workflows 失败"))
            resp.body()?.workflows.orEmpty().map { RepoWorkflow(it.id, it.name, it.path, it.state) }
        }
    }

    override suspend fun listWorkflowRuns(owner: String, repo: String): Result<List<RepoWorkflowRun>> {
        return runCatching {
            val resp = apiService.listWorkflowRuns(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Actions 运行记录失败"))
            resp.body()?.workflowRuns.orEmpty().map { dto ->
                RepoWorkflowRun(
                    id = dto.id,
                    title = dto.displayTitle ?: dto.name ?: "Workflow #${dto.runNumber}",
                    runNumber = dto.runNumber,
                    event = dto.event,
                    status = dto.status,
                    conclusion = dto.conclusion,
                    branch = dto.headBranch.orEmpty(),
                    actorLogin = dto.actor?.login ?: "",
                    createdAt = dto.createdAt,
                    htmlUrl = dto.htmlUrl
                )
            }
        }
    }

    override suspend fun listWorkflowJobs(owner: String, repo: String, runId: Long): Result<List<RepoWorkflowJob>> {
        return runCatching {
            val resp = apiService.listWorkflowJobs(owner, repo, runId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Job 详情失败"))
            resp.body()?.jobs.orEmpty().map { job ->
                val isFailed = job.status == "completed" && job.conclusion != "success" && job.conclusion != "skipped"
                val annotations = if (isFailed) {
                    runCatching {
                        apiService.getCheckRunAnnotations(owner, repo, job.id).body().orEmpty().map { a ->
                            RepoCheckAnnotation(a.path, a.startLine, a.annotationLevel, a.message)
                        }
                    }.getOrDefault(emptyList())
                } else emptyList()

                val errorLogExcerpt = if (isFailed) {
                    runCatching {
                        val logResp = apiService.getJobLogs(owner, repo, job.id)
                        if (logResp.isSuccessful) {
                            val rawText = logResp.body()?.string().orEmpty()
                            extractFailureExcerpt(rawText)
                        } else null
                    }.getOrNull()
                } else null

                RepoWorkflowJob(
                    id = job.id,
                    name = job.name,
                    status = job.status,
                    conclusion = job.conclusion,
                    steps = job.steps.map { s -> RepoWorkflowStep(s.number, s.name, s.status, s.conclusion) },
                    annotations = annotations,
                    errorLogExcerpt = errorLogExcerpt
                )
            }
        }
    }

    private fun extractFailureExcerpt(rawLog: String): String? {
        if (rawLog.isBlank()) return null
        val lines = rawLog.lines()
        val errorHits = mutableListOf<String>()
        for (i in lines.indices) {
            val line = lines[i]
            if (line.contains("##[error]", ignoreCase = true) ||
                line.contains("e: file:", ignoreCase = false) ||
                line.contains("FAILURE:", ignoreCase = false) ||
                line.contains("What went wrong:", ignoreCase = false) ||
                line.contains("Execution failed for task", ignoreCase = true) ||
                line.contains("ERROR:", ignoreCase = false) ||
                line.contains("Unresolved reference", ignoreCase = true)
            ) {
                errorHits.add(line.substringAfter("Z ").trim())
                for (k in 1..2) {
                    if (i + k < lines.size) {
                        val next = lines[i + k].substringAfter("Z ").trim()
                        if (next.isNotBlank()) errorHits.add("  $next")
                    }
                }
            }
        }
        return if (errorHits.isNotEmpty()) {
            errorHits.distinct().take(40).joinToString("\n")
        } else {
            lines.takeLast(25).joinToString("\n") { it.substringAfter("Z ").trim() }
        }
    }

    override suspend fun rerunWorkflowRun(owner: String, repo: String, runId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.rerunWorkflowRun(owner, repo, runId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "重跑失败"))
        }
    }

    override suspend fun cancelWorkflowRun(owner: String, repo: String, runId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.cancelWorkflowRun(owner, repo, runId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "取消失败"))
        }
    }

    override suspend fun dispatchWorkflow(owner: String, repo: String, workflowId: Long, ref: String): Result<Unit> {
        return runCatching {
            val resp = apiService.dispatchWorkflow(owner, repo, workflowId, DispatchWorkflowRequestDto(ref))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "触发工作流失败（请确认工作流配置了 workflow_dispatch）"))
        }
    }

    override suspend fun listReleases(owner: String, repo: String): Result<List<RepoRelease>> {
        return runCatching {
            apiService.listReleases(owner, repo).map { dto ->
                RepoRelease(
                    id = dto.id,
                    tagName = dto.tagName,
                    name = dto.name ?: dto.tagName,
                    body = dto.body.orEmpty(),
                    isPrerelease = dto.prerelease,
                    createdAt = dto.createdAt,
                    assets = dto.assets.map { a ->
                        RepoReleaseAsset(a.id, a.name, a.size, a.downloadCount, a.downloadUrl)
                    }
                )
            }
        }
    }

    override suspend fun createRelease(
        owner: String,
        repo: String,
        tagName: String,
        name: String,
        body: String,
        isPrerelease: Boolean
    ): Result<RepoRelease> {
        return runCatching {
            val resp = apiService.createRelease(
                owner,
                repo,
                UpsertReleaseRequestDto(
                    tagName = tagName.trim(),
                    name = name.trim().ifBlank { tagName.trim() },
                    body = body,
                    prerelease = isPrerelease
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "创建 Release 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回 Release")
            RepoRelease(dto.id, dto.tagName, dto.name ?: dto.tagName, dto.body.orEmpty(), dto.prerelease, dto.createdAt, emptyList())
        }
    }

    override suspend fun updateRelease(
        owner: String,
        repo: String,
        releaseId: Long,
        tagName: String,
        name: String,
        body: String,
        isPrerelease: Boolean
    ): Result<RepoRelease> {
        return runCatching {
            val resp = apiService.updateRelease(
                owner,
                repo,
                releaseId,
                UpsertReleaseRequestDto(
                    tagName = tagName.trim(),
                    name = name.trim().ifBlank { tagName.trim() },
                    body = body,
                    prerelease = isPrerelease
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "修改 Release 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回更新后的 Release")
            RepoRelease(dto.id, dto.tagName, dto.name ?: dto.tagName, dto.body.orEmpty(), dto.prerelease, dto.createdAt, emptyList())
        }
    }

    override suspend fun deleteRelease(owner: String, repo: String, releaseId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteRelease(owner, repo, releaseId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "删除 Release 失败"))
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
            val isImg = isImageExtension(dto.name)
            if (isImg || dto.size > 512 * 1024 || dto.content == null || isBinaryExtension(dto.name)) {
                return@runCatching RepoFileContent(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    sizeBytes = dto.size,
                    textContent = null,
                    isBinaryOrTooLarge = !isImg,
                    downloadUrl = dto.downloadUrl,
                    isImage = isImg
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

    override suspend fun listRepoSecrets(owner: String, repo: String): Result<List<RepoSecret>> {
        return runCatching {
            val resp = apiService.listRepoSecrets(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取 Secrets 列表失败"))
            }
            resp.body()?.secrets.orEmpty().map { dto ->
                RepoSecret(name = dto.name, updatedAt = dto.updatedAt)
            }
        }
    }

    override suspend fun upsertRepoSecret(
        owner: String,
        repo: String,
        secretName: String,
        plainValue: String
    ): Result<Unit> {
        return runCatching {
            val keyResp = apiService.getRepoPublicKey(owner, repo)
            if (!keyResp.isSuccessful) {
                throw IllegalStateException(parseError(keyResp, "获取仓库公钥失败"))
            }
            val keyDto = keyResp.body() ?: throw IllegalStateException("仓库公钥为空")
            val encryptedValue = secretEncryptionHelper.encryptSecretForGitHub(plainValue, keyDto.key)
            val putResp = apiService.upsertRepoSecret(
                owner = owner,
                repo = repo,
                secretName = secretName.trim(),
                body = PutRepoSecretRequestDto(
                    encryptedValue = encryptedValue,
                    keyId = keyDto.keyId
                )
            )
            if (!putResp.isSuccessful) {
                throw IllegalStateException(parseError(putResp, "写入 Secret 失败"))
            }
        }
    }

    override suspend fun deleteRepoSecret(owner: String, repo: String, secretName: String): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteRepoSecret(owner, repo, secretName.trim())
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除 Secret 失败"))
            }
        }
    }


    override suspend fun listWorkflowArtifacts(
        owner: String,
        repo: String,
        runId: Long
    ): Result<List<RepoWorkflowArtifact>> {
        return runCatching {
            val resp = apiService.listWorkflowArtifacts(owner, repo, runId)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取构建产物列表失败"))
            }
            resp.body()?.artifacts.orEmpty().map { dto ->
                RepoWorkflowArtifact(
                    id = dto.id,
                    name = dto.name,
                    sizeBytes = dto.sizeInBytes,
                    archiveDownloadUrl = dto.archiveDownloadUrl,
                    expired = dto.expired,
                    createdAt = dto.createdAt
                )
            }
        }
    }

    override suspend fun downloadWorkflowArtifactToDownloads(
        owner: String,
        repo: String,
        artifactId: Long,
        artifactName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = apiService.downloadWorkflowArtifact(owner, repo, artifactId)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "下载构建产物失败"))
            }
            val body = resp.body() ?: throw IllegalStateException("构建产物响应为空")
            val safeName = artifactName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = if (safeName.endsWith(".zip", ignoreCase = true)) safeName else "$safeName.zip"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GitDesk")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("无法创建系统下载文件")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        body.byteStream().use { input -> input.copyTo(out) }
                    } ?: throw IllegalStateException("无法写入下载文件")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                "Download/GitDesk/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitDesk")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                outFile.outputStream().use { out ->
                    body.byteStream().use { input -> input.copyTo(out) }
                }
                "Download/GitDesk/$fileName"
            }
        }
    }

    override suspend fun getMyProfile(): Result<GitHubUserProfile> {
        return runCatching {
            val resp = apiService.getAuthenticatedUser()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取个人资料失败"))
            }
            val dto = resp.body() ?: throw IllegalStateException("未返回个人资料")
            GitHubUserProfile(
                id = dto.id,
                login = dto.login,
                name = dto.name.orEmpty(),
                avatarUrl = dto.avatarUrl,
                email = dto.email.orEmpty(),
                bio = dto.bio.orEmpty(),
                company = dto.company.orEmpty(),
                location = dto.location.orEmpty(),
                blog = dto.blog.orEmpty(),
                followers = dto.followers,
                following = dto.following,
                publicRepos = dto.publicRepos
            )
        }
    }

    override suspend fun updateMyProfile(
        name: String,
        bio: String,
        company: String,
        location: String,
        blog: String
    ): Result<GitHubUserProfile> {
        return runCatching {
            val resp = apiService.updateAuthenticatedUser(
                UpdateUserProfileRequestDto(
                    name = name.trim(),
                    bio = bio.trim(),
                    company = company.trim(),
                    location = location.trim(),
                    blog = blog.trim()
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "更新个人资料失败（请确认 Token 具备 user 权限）"))
            }
            val dto = resp.body() ?: throw IllegalStateException("未返回更新后的个人资料")
            GitHubUserProfile(
                id = dto.id,
                login = dto.login,
                name = dto.name.orEmpty(),
                avatarUrl = dto.avatarUrl,
                email = dto.email.orEmpty(),
                bio = dto.bio.orEmpty(),
                company = dto.company.orEmpty(),
                location = dto.location.orEmpty(),
                blog = dto.blog.orEmpty(),
                followers = dto.followers,
                following = dto.following,
                publicRepos = dto.publicRepos
            )
        }
    }


    override suspend fun searchRepositories(query: String, sort: String, page: Int): Result<List<GitHubRepo>> {
        return runCatching {
            val resp = apiService.searchRepositories(query = query, sort = sort, page = page)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "搜索公开仓库失败"))
            }
            resp.body()?.items.orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun searchUsers(query: String, page: Int): Result<List<ExploreUserItem>> {
        return runCatching {
            val resp = apiService.searchUsers(query = query, page = page)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "搜索用户失败"))
            }
            resp.body()?.items.orEmpty().map { dto ->
                ExploreUserItem(
                    id = dto.id,
                    login = dto.login,
                    avatarUrl = dto.avatarUrl,
                    type = dto.type,
                    htmlUrl = dto.htmlUrl
                )
            }
        }
    }

    override suspend fun searchCode(query: String, page: Int): Result<List<ExploreCodeItem>> {
        return runCatching {
            val resp = apiService.searchCode(query = query, page = page)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "搜索代码失败"))
            }
            resp.body()?.items.orEmpty().map { dto ->
                ExploreCodeItem(
                    name = dto.name,
                    path = dto.path,
                    sha = dto.sha,
                    htmlUrl = dto.htmlUrl,
                    repo = dto.repository.toDomain()
                )
            }
        }
    }

    override suspend fun listUserPublicRepos(username: String): Result<List<GitHubRepo>> {
        return runCatching {
            val resp = apiService.listUserPublicRepos(username = username)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取用户仓库失败"))
            }
            resp.body().orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun forkRepository(owner: String, repo: String): Result<GitHubRepo> {
        return runCatching {
            val resp = apiService.forkRepository(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "Fork 仓库失败"))
            }
            resp.body()?.toDomain() ?: throw IllegalStateException("未返回 Fork 后的仓库信息")
        }
    }


    override suspend fun listStarredRepositories(page: Int, perPage: Int): Result<List<GitHubRepo>> {
        return runCatching {
            val resp = apiService.listStarredRepos(page = page, perPage = perPage)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取 Starred 仓库失败"))
            }
            resp.body().orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun listNotifications(includeRead: Boolean): Result<List<GitHubNotification>> {
        return runCatching {
            val resp = apiService.listNotifications(all = includeRead)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取通知失败（请确认 Token 包含 notifications 权限）"))
            }
            resp.body().orEmpty().map { dto ->
                GitHubNotification(
                    id = dto.id,
                    unread = dto.unread,
                    reason = dto.reason,
                    updatedAt = dto.updatedAt,
                    subjectTitle = dto.subject.title,
                    subjectType = dto.subject.type,
                    subjectUrl = dto.subject.url,
                    repo = dto.repository.toDomain()
                )
            }
        }
    }

    override suspend fun markAllNotificationsRead(): Result<Unit> {
        return runCatching {
            val resp = apiService.markAllNotificationsRead()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "标记全部已读失败"))
            }
        }
    }

    override suspend fun markNotificationRead(threadId: String): Result<Unit> {
        return runCatching {
            val resp = apiService.markNotificationRead(threadId)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "标记已读失败"))
            }
        }
    }

    override suspend fun listTags(owner: String, repo: String): Result<List<RepoTag>> {
        return runCatching {
            val resp = apiService.listTags(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取标签列表失败"))
            }
            resp.body().orEmpty().map { dto ->
                RepoTag(name = dto.name, commitSha = dto.commit.sha)
            }
        }
    }

    override suspend fun createBranch(
        owner: String,
        repo: String,
        newBranchName: String,
        fromCommitSha: String
    ): Result<Unit> {
        return runCatching {
            val clean = newBranchName.trim().removePrefix("refs/heads/")
            val resp = apiService.createRef(
                owner = owner,
                repo = repo,
                body = CreateRefRequestDto(ref = "refs/heads/$clean", sha = fromCommitSha)
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "创建分支失败"))
            }
        }
    }

    override suspend fun deleteBranch(owner: String, repo: String, branchName: String): Result<Unit> {
        return runCatching {
            val clean = branchName.trim().removePrefix("refs/heads/")
            val resp = apiService.deleteGitRef(owner, repo, "heads/$clean")
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除分支失败"))
            }
        }
    }

    override suspend fun createTag(
        owner: String,
        repo: String,
        tagName: String,
        commitSha: String
    ): Result<Unit> {
        return runCatching {
            val clean = tagName.trim().removePrefix("refs/tags/")
            val resp = apiService.createRef(
                owner = owner,
                repo = repo,
                body = CreateRefRequestDto(ref = "refs/tags/$clean", sha = commitSha)
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "创建标签失败"))
            }
        }
    }

    override suspend fun deleteTag(owner: String, repo: String, tagName: String): Result<Unit> {
        return runCatching {
            val clean = tagName.trim().removePrefix("refs/tags/")
            val resp = apiService.deleteGitRef(owner, repo, "tags/$clean")
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除标签失败"))
            }
        }
    }

    override suspend fun syncFork(owner: String, repo: String, branch: String): Result<SyncForkResult> {
        return runCatching {
            val resp = apiService.mergeUpstream(owner, repo, MergeUpstreamRequestDto(branch = branch))
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "同步上游分支失败"))
            }
            val body = resp.body()
            SyncForkResult(
                message = body?.message?.ifBlank { null } ?: "分支 $branch 已与上游同步",
                mergeType = body?.mergeType
            )
        }
    }

    override suspend fun listAllFilePaths(owner: String, repo: String, branch: String): Result<List<RepoTreeItem>> {
        return runCatching {
            val resp = apiService.getGitTree(owner, repo, branch, recursive = 1)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取仓库文件树失败"))
            }
            resp.body()?.tree.orEmpty()
                .filter { it.type == "blob" }
                .map { entry ->
                    RepoTreeItem(
                        name = entry.path.substringAfterLast('/'),
                        path = entry.path,
                        sha = entry.sha,
                        sizeBytes = entry.size ?: 0L,
                        isDirectory = false
                    )
                }
        }
    }

    private fun isImageExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "ico")
    }


    override suspend fun listRepoVariables(owner: String, repo: String): Result<List<RepoVariable>> {
        return runCatching {
            val resp = apiService.listRepoVariables(owner, repo)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "获取 Variables 列表失败"))
            }
            resp.body()?.variables.orEmpty().map { dto ->
                RepoVariable(name = dto.name, value = dto.value, updatedAt = dto.updatedAt)
            }
        }
    }

    override suspend fun createRepoVariable(owner: String, repo: String, name: String, value: String): Result<Unit> {
        return runCatching {
            val resp = apiService.createRepoVariable(
                owner = owner,
                repo = repo,
                body = UpsertRepoVariableRequestDto(name = name.trim(), value = value)
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "创建 Variable 失败"))
            }
        }
    }

    override suspend fun updateRepoVariable(owner: String, repo: String, name: String, value: String): Result<Unit> {
        return runCatching {
            val trimmed = name.trim()
            val resp = apiService.updateRepoVariable(
                owner = owner,
                repo = repo,
                name = trimmed,
                body = UpsertRepoVariableRequestDto(name = trimmed, value = value)
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "更新 Variable 失败"))
            }
        }
    }

    override suspend fun deleteRepoVariable(owner: String, repo: String, name: String): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteRepoVariable(owner, repo, name.trim())
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除 Variable 失败"))
            }
        }
    }

    override suspend fun uploadReleaseAsset(
        owner: String,
        repo: String,
        releaseId: Long,
        fileUri: Uri,
        fileName: String,
        mimeType: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
                ?: throw IllegalStateException("无法读取所选文件")
            val encodedName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
            val uploadUrl = "https://uploads.github.com/repos/$owner/$repo/releases/$releaseId/assets?name=$encodedName"
            val effectiveMime = mimeType.ifBlank { "application/octet-stream" }
            val body = bytes.toRequestBody(effectiveMime.toMediaTypeOrNull())
            val resp = apiService.uploadReleaseAsset(uploadUrl, effectiveMime, body)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "上传 Release 附件失败"))
            }
        }
    }

    override suspend fun deleteReleaseAsset(owner: String, repo: String, assetId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteReleaseAsset(owner, repo, assetId)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "删除 Release 附件失败"))
            }
        }
    }

    override suspend fun downloadReleaseApkToCache(downloadUrl: String, fileName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = apiService.downloadFileByUrl(downloadUrl)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载 APK 失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("APK 下载响应为空")
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val dir = File(context.cacheDir, "apk_downloads").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, safeName)
                outFile.outputStream().use { out ->
                    body.byteStream().use { input -> input.copyTo(out) }
                }
                outFile
            }
        }

    override suspend fun downloadReleaseAssetToDownloads(downloadUrl: String, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = apiService.downloadFileByUrl(downloadUrl)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载附件失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("附件下载响应为空")
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GitDesk")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("无法创建系统下载文件")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            body.byteStream().use { input -> input.copyTo(out) }
                        } ?: throw IllegalStateException("无法写入下载文件")
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                    "Download/GitDesk/$safeName"
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitDesk")
                    if (!dir.exists()) dir.mkdirs()
                    val outFile = File(dir, safeName)
                    outFile.outputStream().use { out ->
                        body.byteStream().use { input -> input.copyTo(out) }
                    }
                    "Download/GitDesk/$safeName"
                }
            }
        }


    override suspend fun getUserProfile(username: String): Result<GitHubUserProfile> {
        return runCatching {
            val resp = apiService.getUserProfile(username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取用户主页失败"))
            val dto = resp.body() ?: throw IllegalStateException("用户信息为空")
            GitHubUserProfile(
                id = dto.id,
                login = dto.login,
                name = dto.name.orEmpty(),
                avatarUrl = dto.avatarUrl,
                email = dto.email.orEmpty(),
                bio = dto.bio.orEmpty(),
                company = dto.company.orEmpty(),
                location = dto.location.orEmpty(),
                blog = dto.blog.orEmpty(),
                followers = dto.followers,
                following = dto.following,
                publicRepos = dto.publicRepos
            )
        }
    }

    override suspend fun isFollowingUser(username: String): Boolean {
        return runCatching { apiService.checkFollowing(username).code() == 204 }.getOrDefault(false)
    }

    override suspend fun setFollowUser(username: String, follow: Boolean): Result<Unit> {
        return runCatching {
            val resp = if (follow) apiService.followUser(username) else apiService.unfollowUser(username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, if (follow) "关注失败" else "取消关注失败"))
        }
    }

    override suspend fun listUserFollowers(username: String): Result<List<ExploreUserItem>> {
        return runCatching {
            val resp = apiService.listUserFollowers(username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取关注者失败"))
            resp.body().orEmpty().map { ExploreUserItem(it.id, it.login, it.avatarUrl, it.type, it.htmlUrl) }
        }
    }

    override suspend fun listUserFollowing(username: String): Result<List<ExploreUserItem>> {
        return runCatching {
            val resp = apiService.listUserFollowing(username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取正在关注列表失败"))
            resp.body().orEmpty().map { ExploreUserItem(it.id, it.login, it.avatarUrl, it.type, it.htmlUrl) }
        }
    }

    override suspend fun getUserContributionHeatmap(username: String): Result<List<ContributionDay>> {
        return runCatching {
            val resp = apiService.listUserPublicEvents(username)
            val counts = mutableMapOf<String, Int>()
            if (resp.isSuccessful) {
                resp.body().orEmpty().forEach { ev ->
                    val day = ev.createdAt.take(10)
                    if (day.length == 10) {
                        counts[day] = (counts[day] ?: 0) + 1
                    }
                }
            }
            val today = LocalDate.now()
            (83 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong()).toString()
                ContributionDay(date = d, count = counts[d] ?: 0)
            }
        }
    }

    override suspend fun listRepoContributors(owner: String, repo: String): Result<List<RepoContributor>> {
        return runCatching {
            val resp = apiService.listRepoContributors(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取贡献者失败"))
            resp.body().orEmpty().map {
                RepoContributor(it.id, it.login, it.avatarUrl, it.contributions, it.htmlUrl)
            }
        }
    }

    override suspend fun listRepoStargazers(owner: String, repo: String): Result<List<ExploreUserItem>> {
        return runCatching {
            val resp = apiService.listRepoStargazers(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Star 用户失败"))
            resp.body().orEmpty().map { ExploreUserItem(it.id, it.login, it.avatarUrl, it.type, it.htmlUrl) }
        }
    }

    override suspend fun listRepoForks(owner: String, repo: String): Result<List<GitHubRepo>> {
        return runCatching {
            val resp = apiService.listRepoForks(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Forks 列表失败"))
            resp.body().orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun listMyGists(): Result<List<GitHubGist>> {
        return runCatching {
            val resp = apiService.listMyGists()
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Gists 失败（请确认 Token 具备 gist 权限）"))
            resp.body().orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun getGistDetail(gistId: String): Result<GitHubGist> {
        return runCatching {
            val resp = apiService.getGist(gistId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Gist 详情失败"))
            resp.body()?.toDomain() ?: throw IllegalStateException("Gist 详情为空")
        }
    }

    override suspend fun createGist(description: String, filename: String, content: String, isPublic: Boolean): Result<GitHubGist> {
        return runCatching {
            val cleanName = filename.trim().ifBlank { "snippet.txt" }
            val resp = apiService.createGist(
                UpsertGistRequestDto(
                    description = description.trim(),
                    public = isPublic,
                    files = mapOf(cleanName to GistFileContentDto(content = content))
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "创建 Gist 失败"))
            resp.body()?.toDomain() ?: throw IllegalStateException("未返回新建的 Gist")
        }
    }

    override suspend fun updateGist(gistId: String, description: String, filename: String, content: String): Result<GitHubGist> {
        return runCatching {
            val cleanName = filename.trim().ifBlank { "snippet.txt" }
            val resp = apiService.updateGist(
                gistId = gistId,
                body = UpsertGistRequestDto(
                    description = description.trim(),
                    files = mapOf(cleanName to GistFileContentDto(content = content))
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "更新 Gist 失败"))
            resp.body()?.toDomain() ?: throw IllegalStateException("未返回更新后的 Gist")
        }
    }

    override suspend fun deleteGist(gistId: String): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteGist(gistId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "删除 Gist 失败"))
        }
    }

    private fun GistDto.toDomain() = GitHubGist(
        id = id,
        description = description.orEmpty(),
        isPublic = public,
        htmlUrl = htmlUrl,
        updatedAt = updatedAt,
        files = files.map { (key, f) ->
            GitHubGistFile(
                filename = f.filename ?: key,
                language = f.language,
                sizeBytes = f.size,
                content = f.content
            )
        }
    )


    override suspend fun createPullRequest(
        owner: String,
        repo: String,
        title: String,
        body: String,
        head: String,
        base: String
    ): Result<RepoPullRequest> {
        return runCatching {
            val resp = apiService.createPullRequest(
                owner = owner,
                repo = repo,
                body = CreatePullRequestDto(
                    title = title.trim(),
                    body = body.trim().ifBlank { null },
                    head = head.trim(),
                    base = base.trim()
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "创建 Pull Request 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回新建的 PR")
            RepoPullRequest(
                id = dto.id,
                number = dto.number,
                title = dto.title,
                body = dto.body.orEmpty(),
                state = dto.state,
                authorLogin = dto.user.login,
                headBranch = dto.head.ref,
                baseBranch = dto.base.ref,
                isMerged = dto.merged,
                mergeable = dto.mergeable,
                additions = dto.additions,
                deletions = dto.deletions,
                changedFiles = dto.changedFiles,
                createdAt = dto.createdAt
            )
        }
    }

    override suspend fun submitPullRequestReview(
        owner: String,
        repo: String,
        pullNumber: Int,
        event: String,
        body: String
    ): Result<Unit> {
        return runCatching {
            val resp = apiService.createPullRequestReview(
                owner = owner,
                repo = repo,
                pullNumber = pullNumber,
                body = CreatePullRequestReviewDto(body = body.trim(), event = event)
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "提交 PR 审查失败"))
        }
    }

    override suspend fun listRepoLabels(owner: String, repo: String): Result<List<String>> {
        return runCatching {
            val resp = apiService.listRepoLabels(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取仓库标签失败"))
            resp.body().orEmpty().map { it.name }
        }
    }

    override suspend fun updateIssueLabelsAndAssignees(
        owner: String,
        repo: String,
        number: Int,
        labels: List<String>,
        assignees: List<String>
    ): Result<Unit> {
        return runCatching {
            val resp = apiService.updateIssue(
                owner = owner,
                repo = repo,
                issueNumber = number,
                body = UpdateIssueRequestDto(labels = labels, assignees = assignees)
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "更新标签与指派人失败"))
        }
    }


    override suspend fun getWorkflowJobFullLog(owner: String, repo: String, jobId: Long): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = apiService.getJobLogs(owner, repo, jobId)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "获取 Job 全文日志失败"))
                }
                val raw = resp.body()?.string().orEmpty()
                val cleaned = raw.replace(Regex("""\u001B\[[;\d]*[ -/]*[@-~]"""), "")
                val lines = cleaned.lines()
                if (lines.size > 3000) {
                    "（日志共 ${lines.size} 行，仅展示最后 3000 行）\n" + lines.takeLast(3000).joinToString("\n")
                } else {
                    cleaned.ifBlank { "该 Job 暂无日志输出" }
                }
            }
        }

    override suspend fun downloadRepoSourceZip(owner: String, repo: String, branch: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = apiService.downloadRepoZipball(owner, repo, branch)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载源码 ZIP 失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("源码 ZIP 响应为空")
                val safeName = "${repo}-${branch}".replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".zip"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GitDesk")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("无法创建系统下载文件")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            body.byteStream().use { input -> input.copyTo(out) }
                        } ?: throw IllegalStateException("无法写入下载文件")
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                    "Download/GitDesk/$safeName"
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitDesk")
                    if (!dir.exists()) dir.mkdirs()
                    val outFile = File(dir, safeName)
                    outFile.outputStream().use { out ->
                        body.byteStream().use { input -> input.copyTo(out) }
                    }
                    "Download/GitDesk/$safeName"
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
