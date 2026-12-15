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
import starx.app.gitdesk.data.local.DownloadFileWriter
import starx.app.gitdesk.data.local.DownloadMimeHelper
import starx.app.gitdesk.data.local.SavedDownloadFile
import starx.app.gitdesk.data.local.copyStreamWithProgress
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.data.local.SecretEncryptionHelper
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.data.remote.GitHubApiService
import starx.app.gitdesk.data.remote.dto.PutRepoSecretRequestDto
import starx.app.gitdesk.data.remote.dto.UpsertRepoVariableRequestDto
import starx.app.gitdesk.data.remote.dto.CreateCommentRequestDto
import starx.app.gitdesk.data.remote.dto.CreateIssueRequestDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestReviewCommentDto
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
import starx.app.gitdesk.domain.model.ActivityFeedItem
import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.DashboardIssueItem
import starx.app.gitdesk.domain.model.ExploreCodeItem
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubNotification
import starx.app.gitdesk.domain.model.ContributionDay
import starx.app.gitdesk.domain.model.GitHubGist
import starx.app.gitdesk.domain.model.GitHubGistFile
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoContributor
import starx.app.gitdesk.domain.model.RepoDiscussionCategory
import starx.app.gitdesk.domain.model.RepoDiscussionPage
import starx.app.gitdesk.domain.model.RepoTag
import starx.app.gitdesk.domain.model.SyncForkResult
import starx.app.gitdesk.domain.model.GitHubRepoDetail
import starx.app.gitdesk.domain.model.GitHubUserProfile
import starx.app.gitdesk.domain.model.PrReviewInlineComment
import starx.app.gitdesk.domain.model.PrCheckRun
import starx.app.gitdesk.domain.model.RepoDependabotAlert
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoLanguageStat
import starx.app.gitdesk.domain.model.RepoWeeklyCommitStat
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import starx.app.gitdesk.data.remote.dto.AddCollaboratorRequestDto
import starx.app.gitdesk.data.remote.dto.CreateReactionRequestDto
import starx.app.gitdesk.data.remote.dto.CreateWebhookRequestDto
import starx.app.gitdesk.data.remote.dto.GraphQlRequestDto
import starx.app.gitdesk.data.remote.dto.UpdatePullRequestStateDto
import starx.app.gitdesk.data.remote.dto.WebhookConfigDto
import starx.app.gitdesk.domain.model.GitHubOrganization
import starx.app.gitdesk.domain.model.RepoCollaborator
import starx.app.gitdesk.domain.model.RepoCompareResult
import starx.app.gitdesk.domain.model.RepoDiscussion
import starx.app.gitdesk.domain.model.RepoDiscussionComment
import starx.app.gitdesk.domain.model.RepoWebhook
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
    private val secretEncryptionHelper: SecretEncryptionHelper,
    private val uiPreferencesStorage: UiPreferencesStorage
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
                    isDraft = dto.draft,
                    mergeable = dto.mergeable,
                    mergeableState = dto.mergeableState.orEmpty(),
                    rebaseable = dto.rebaseable,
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
                    isDraft = dto.draft,
                mergeable = dto.mergeable,
                mergeableState = dto.mergeableState.orEmpty(),
                rebaseable = dto.rebaseable,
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

    override suspend fun listDependabotAlerts(
        owner: String,
        repo: String,
        state: String
    ): Result<List<RepoDependabotAlert>> = runCatching {
        val resp = apiService.listDependabotAlerts(owner, repo, state)
        if (!resp.isSuccessful) {
            if (resp.code() == 403 || resp.code() == 404) {
                error("HTTP ${resp.code()}: Dependabot alerts unavailable or disabled")
            }
            error("HTTP ${resp.code()}")
        }
        resp.body().orEmpty().map { dto ->
            RepoDependabotAlert(
                number = dto.number,
                state = dto.state,
                severity = dto.securityAdvisory?.severity ?: "medium",
                packageName = dto.dependency?.pkg?.name.orEmpty().ifBlank { "unknown" },
                ecosystem = dto.dependency?.pkg?.ecosystem.orEmpty(),
                manifestPath = dto.dependency?.manifestPath.orEmpty(),
                summary = dto.securityAdvisory?.summary.orEmpty(),
                cveId = dto.securityAdvisory?.cveId,
                ghsaId = dto.securityAdvisory?.ghsaId.orEmpty(),
                htmlUrl = dto.htmlUrl,
                createdAt = dto.createdAt
            )
        }
    }

    override suspend fun listCommitCheckRuns(owner: String, repo: String, ref: String): Result<List<PrCheckRun>> =
        runCatching {
            val resp = apiService.listCommitCheckRuns(owner, repo, ref)
            if (!resp.isSuccessful) error("HTTP ${resp.code()}")
            resp.body()?.checkRuns.orEmpty().map { dto ->
                PrCheckRun(
                    id = dto.id,
                    name = dto.name,
                    status = dto.status,
                    conclusion = dto.conclusion,
                    htmlUrl = dto.htmlUrl
                )
            }
        }

    override suspend fun listPullRequestReviewComments(
        owner: String,
        repo: String,
        pullNumber: Int
    ): Result<List<PrReviewInlineComment>> {
        return runCatching {
            val resp = apiService.listPullRequestReviewComments(owner, repo, pullNumber)
            if (!resp.isSuccessful) throw IllegalStateException("获取行内评审评论失败: HTTP ${resp.code()}")
            resp.body().orEmpty().map { c ->
                PrReviewInlineComment(
                    id = c.id,
                    path = c.path,
                    line = c.line ?: c.originalLine ?: 0,
                    authorLogin = c.user?.login ?: "unknown",
                    body = c.body,
                    createdAt = c.createdAt
                )
            }
        }
    }

    override suspend fun createPullRequestReviewComment(
        owner: String,
        repo: String,
        pullNumber: Int,
        path: String,
        line: Int,
        body: String
    ): Result<PrReviewInlineComment> {
        return runCatching {
            val prResp = apiService.getPullRequestDetail(owner, repo, pullNumber)
            val commitId = prResp.body()?.head?.sha.orEmpty()
            if (commitId.isBlank()) throw IllegalStateException("未获取到 PR Head Commit SHA")
            val resp = apiService.createPullRequestReviewComment(
                owner = owner,
                repo = repo,
                pullNumber = pullNumber,
                body = CreatePullRequestReviewCommentDto(
                    body = body,
                    commitId = commitId,
                    path = path,
                    line = line,
                    side = "RIGHT"
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException("发表行内评论失败: HTTP ${resp.code()}")
            val c = resp.body() ?: throw IllegalStateException("未返回行内评论结果")
            PrReviewInlineComment(
                id = c.id,
                path = c.path,
                line = c.line ?: c.originalLine ?: line,
                authorLogin = c.user?.login ?: "unknown",
                body = c.body,
                createdAt = c.createdAt
            )
        }
    }

    override suspend fun getRepoLanguages(owner: String, repo: String): Result<List<RepoLanguageStat>> {
        return runCatching {
            val resp = apiService.getRepoLanguages(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException("获取语言占比失败: HTTP ${resp.code()}")
            val map = resp.body().orEmpty()
            val total = map.values.sum().coerceAtLeast(1L)
            map.entries
                .sortedByDescending { it.value }
                .map { (name, bytes) ->
                    RepoLanguageStat(
                        name = name,
                        bytes = bytes,
                        percentage = (bytes.toFloat() / total.toFloat()) * 100f
                    )
                }
        }
    }

    override suspend fun getRepoCommitActivity(owner: String, repo: String): Result<List<RepoWeeklyCommitStat>> {
        return runCatching {
            val resp = apiService.getRepoCommitActivity(owner, repo)
            if (resp.code() == 202) return@runCatching emptyList()
            if (!resp.isSuccessful) throw IllegalStateException("获取提交趋势失败: HTTP ${resp.code()}")
            resp.body().orEmpty().map { w ->
                RepoWeeklyCommitStat(weekEpochSec = w.week, total = w.total)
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

    override suspend fun listWorkflowRuns(owner: String, repo: String, page: Int): Result<List<RepoWorkflowRun>> {
        return runCatching {
            val resp = apiService.listWorkflowRuns(owner, repo, page = page)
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

    override suspend fun dispatchWorkflow(
        owner: String,
        repo: String,
        workflowId: Long,
        ref: String,
        inputs: Map<String, String>
    ): Result<Unit> {
        return runCatching {
            val resp = apiService.dispatchWorkflow(
                owner,
                repo,
                workflowId,
                DispatchWorkflowRequestDto(ref = ref, inputs = inputs.takeIf { it.isNotEmpty() })
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "触发工作流失败（请确认工作流配置了 workflow_dispatch）"))
        }
    }

    override suspend fun listReleases(owner: String, repo: String, page: Int): Result<List<RepoRelease>> {
        return runCatching {
            apiService.listReleases(owner, repo, page = page).map { dto ->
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

    override suspend fun uploadLocalFile(
        owner: String,
        repo: String,
        path: String,
        branch: String,
        fileUri: Uri,
        message: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trim('/')
            val bytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
                ?: throw IllegalStateException("无法读取所选本地文件")
            if (bytes.size > 20 * 1024 * 1024) {
                throw IllegalStateException("单文件上传限制 20 MB 以内")
            }
            val existingSha = runCatching {
                val cur = apiService.getContents(owner, repo, cleanPath, branch)
                if (cur.isSuccessful) {
                    val obj = cur.body() as? JsonObject
                    obj?.get("sha")?.jsonPrimitive?.content
                } else null
            }.getOrNull()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val resp = apiService.updateFileContent(
                owner = owner,
                repo = repo,
                path = cleanPath,
                body = UpdateFileContentRequestDto(
                    message = message.trim().ifBlank { "upload ${cleanPath.substringAfterLast('/')}" },
                    content = b64,
                    branch = branch,
                    sha = existingSha
                )
            )
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "上传文件失败"))
            }
            resp.body()?.commit?.sha.orEmpty()
        }
    }

    override suspend fun renameOrMoveFile(
        owner: String,
        repo: String,
        oldPath: String,
        newPath: String,
        branch: String,
        oldSha: String,
        message: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOld = oldPath.trim('/')
            val cleanNew = newPath.trim('/')
            if (cleanNew.isBlank() || cleanNew == cleanOld) {
                throw IllegalStateException("请输入不同的目标路径")
            }
            val getResp = apiService.getContents(owner, repo, cleanOld, branch)
            if (!getResp.isSuccessful) {
                throw IllegalStateException(parseError(getResp, "读取原文件失败"))
            }
            val element = getResp.body() as? JsonObject
                ?: throw IllegalStateException("目标不是文件")
            val dto = json.decodeFromJsonElement<RepoFileContentDto>(element)
            val rawB64 = dto.content?.replace("\n", "")?.replace("\r", "")
                ?: throw IllegalStateException("原文件过大，暂不支持在线移动")

            val putResp = apiService.updateFileContent(
                owner = owner,
                repo = repo,
                path = cleanNew,
                body = UpdateFileContentRequestDto(
                    message = message.trim().ifBlank { "rename $cleanOld to $cleanNew" },
                    content = rawB64,
                    branch = branch,
                    sha = null
                )
            )
            if (!putResp.isSuccessful) {
                throw IllegalStateException(parseError(putResp, "写入新路径失败"))
            }
            val newSha = putResp.body()?.commit?.sha.orEmpty()
            val delResp = apiService.deleteFileContent(
                owner = owner,
                repo = repo,
                path = cleanOld,
                body = DeleteFileRequestDto(
                    message = message.trim().ifBlank { "rename $cleanOld to $cleanNew" },
                    sha = oldSha.ifBlank { dto.sha },
                    branch = branch
                )
            )
            if (!delResp.isSuccessful) {
                throw IllegalStateException(parseError(delResp, "已写入新文件，但删除旧文件失败"))
            }
            newSha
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
        artifactName: String,
        onProgress: (Long, Long) -> Unit
    ): Result<SavedDownloadFile> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = apiService.downloadWorkflowArtifact(owner, repo, artifactId)
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseError(resp, "下载构建产物失败"))
            }
            val body = resp.body() ?: throw IllegalStateException("构建产物响应为空")
            val safeName = artifactName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = if (safeName.endsWith(".zip", ignoreCase = true)) safeName else "$safeName.zip"

            DownloadFileWriter.saveStream(
                context = context,
                inputStream = body.byteStream(),
                fileName = fileName,
                mimeType = "application/zip",
                config = uiPreferencesStorage.getConfigSync(),
                totalBytes = body.contentLength(),
                onProgress = onProgress
            )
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

    override suspend fun downloadReleaseApkToCache(
        downloadUrl: String,
        fileName: String,
        onProgress: (Long, Long) -> Unit
    ): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val effectiveUrl = DownloadProxyHelper.applyProxyIfEnabled(
                    downloadUrl,
                    uiPreferencesStorage.getConfigSync()
                )
                val resp = apiService.downloadFileByUrl(effectiveUrl)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载 APK 失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("APK 下载响应为空")
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val dir = File(context.cacheDir, "apk_downloads").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, safeName)
                try {
                    outFile.outputStream().use { out ->
                        body.byteStream().use { input ->
                            copyStreamWithProgress(input, out, body.contentLength(), onProgress)
                        }
                    }
                } catch (e: Exception) {
                    runCatching { outFile.delete() }
                    throw e
                }
                outFile
            }
        }

    override suspend fun downloadReleaseAssetToDownloads(
        downloadUrl: String,
        fileName: String,
        onProgress: (Long, Long) -> Unit
    ): Result<SavedDownloadFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = uiPreferencesStorage.getConfigSync()
                val effectiveUrl = DownloadProxyHelper.applyProxyIfEnabled(downloadUrl, cfg)
                val resp = apiService.downloadFileByUrl(effectiveUrl)
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载附件失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("附件下载响应为空")
                val mime = DownloadMimeHelper.guessMimeType(fileName)
                DownloadFileWriter.saveStream(
                    context = context,
                    inputStream = body.byteStream(),
                    fileName = fileName,
                    mimeType = mime,
                    config = cfg,
                    totalBytes = body.contentLength(),
                    onProgress = onProgress
                )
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
                    isDraft = dto.draft,
                mergeable = dto.mergeable,
                mergeableState = dto.mergeableState.orEmpty(),
                rebaseable = dto.rebaseable,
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

    override suspend fun downloadRepoSourceZip(
        owner: String,
        repo: String,
        branch: String,
        onProgress: (Long, Long) -> Unit
    ): Result<SavedDownloadFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = uiPreferencesStorage.getConfigSync()
                val resp = if (cfg.enableDownloadProxy) {
                    val proxyZipUrl = DownloadProxyHelper.buildAcceleratedBranchZipUrl(owner, repo, branch, cfg)
                    apiService.downloadFileByUrl(proxyZipUrl)
                } else {
                    apiService.downloadRepoZipball(owner, repo, branch)
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseError(resp, "下载源码 ZIP 失败"))
                }
                val body = resp.body() ?: throw IllegalStateException("源码 ZIP 响应为空")
                val safeName = "${repo}-${branch}".replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".zip"
                DownloadFileWriter.saveStream(
                    context = context,
                    inputStream = body.byteStream(),
                    fileName = safeName,
                    mimeType = "application/zip",
                    config = cfg,
                    totalBytes = body.contentLength(),
                    onProgress = onProgress
                )
            }
        }

    override suspend fun compareCommits(owner: String, repo: String, base: String, head: String): Result<RepoCompareResult> {
        return runCatching {
            val baseEnc = URLEncoder.encode(base.trim(), "UTF-8").replace("+", "%20")
            val headEnc = URLEncoder.encode(head.trim(), "UTF-8").replace("+", "%20")
            val resp = apiService.compareCommits(owner, repo, "$baseEnc...$headEnc")
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "分支/Tag 对比失败"))
            val dto = resp.body() ?: throw IllegalStateException("对比结果为空")
            RepoCompareResult(
                status = dto.status,
                aheadBy = dto.aheadBy,
                behindBy = dto.behindBy,
                totalCommits = dto.totalCommits,
                commits = dto.commits.map { c ->
                    RepoCommitSummary(
                        sha = c.sha,
                        message = c.commit.message,
                        authorName = c.commit.author?.name ?: "Unknown",
                        date = c.commit.author?.date.orEmpty()
                    )
                },
                files = dto.files.map { f ->
                    RepoChangedFile(
                        filename = f.filename,
                        status = f.status,
                        additions = f.additions,
                        deletions = f.deletions,
                        patch = f.patch
                    )
                }
            )
        }
    }

    override suspend fun listFileCommits(owner: String, repo: String, branch: String, path: String): Result<List<RepoCommitSummary>> {
        return runCatching {
            val resp = apiService.listFileCommits(owner, repo, branch, path)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取文件历史失败"))
            resp.body().orEmpty().map { c ->
                RepoCommitSummary(
                    sha = c.sha,
                    message = c.commit.message,
                    authorName = c.commit.author?.name ?: "Unknown",
                    date = c.commit.author?.date.orEmpty()
                )
            }
        }
    }

    override suspend fun updateIssueComment(owner: String, repo: String, commentId: Long, body: String): Result<RepoComment> {
        return runCatching {
            val resp = apiService.updateIssueComment(owner, repo, commentId, CreateCommentRequestDto(body = body.trim()))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "更新评论失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回更新后的评论")
            RepoComment(id = dto.id, body = dto.body, authorLogin = dto.user.login, createdAt = dto.createdAt)
        }
    }

    override suspend fun deleteIssueComment(owner: String, repo: String, commentId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteIssueComment(owner, repo, commentId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "删除评论失败"))
        }
    }

    override suspend fun addIssueCommentReaction(owner: String, repo: String, commentId: Long, content: String): Result<Unit> {
        return runCatching {
            val resp = apiService.addIssueCommentReaction(owner, repo, commentId, CreateReactionRequestDto(content = content))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "添加表情回应失败"))
        }
    }

    override suspend fun updatePullRequestState(owner: String, repo: String, pullNumber: Int, state: String): Result<RepoPullRequest> {
        return runCatching {
            val resp = apiService.updatePullRequestState(owner, repo, pullNumber, UpdatePullRequestStateDto(state = state))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "更新 PR 状态失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回更新后的 PR")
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
                    isDraft = dto.draft,
                mergeable = dto.mergeable,
                mergeableState = dto.mergeableState.orEmpty(),
                rebaseable = dto.rebaseable,
                additions = dto.additions,
                deletions = dto.deletions,
                changedFiles = dto.changedFiles,
                createdAt = dto.createdAt
            )
        }
    }

    override suspend fun listMyOrganizations(): Result<List<GitHubOrganization>> {
        return runCatching {
            val resp = apiService.listMyOrganizations()
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取组织列表失败"))
            resp.body().orEmpty().map {
                GitHubOrganization(id = it.id, login = it.login, avatarUrl = it.avatarUrl, description = it.description.orEmpty())
            }
        }
    }

    override suspend fun listOrganizationRepos(org: String): Result<List<GitHubRepo>> {
        return runCatching {
            val resp = apiService.listOrganizationRepos(org)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取组织仓库失败"))
            resp.body().orEmpty().map { it.toDomain() }
        }
    }

    override suspend fun listCollaborators(owner: String, repo: String): Result<List<RepoCollaborator>> {
        return runCatching {
            val resp = apiService.listCollaborators(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取协作者列表失败"))
            resp.body().orEmpty().map {
                RepoCollaborator(id = it.id, login = it.login, avatarUrl = it.avatarUrl, roleName = it.roleName ?: "collaborator")
            }
        }
    }

    override suspend fun addCollaborator(owner: String, repo: String, username: String, permission: String): Result<Unit> {
        return runCatching {
            val resp = apiService.addCollaborator(owner, repo, username, AddCollaboratorRequestDto(permission = permission))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "邀请协作者失败"))
        }
    }

    override suspend fun removeCollaborator(owner: String, repo: String, username: String): Result<Unit> {
        return runCatching {
            val resp = apiService.removeCollaborator(owner, repo, username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "移除协作者失败"))
        }
    }

    override suspend fun listWebhooks(owner: String, repo: String): Result<List<RepoWebhook>> {
        return runCatching {
            val resp = apiService.listWebhooks(owner, repo)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Webhooks 失败"))
            resp.body().orEmpty().map {
                RepoWebhook(id = it.id, name = it.name, active = it.active, events = it.events, url = it.config?.url.orEmpty())
            }
        }
    }

    override suspend fun createWebhook(owner: String, repo: String, url: String, events: List<String>): Result<RepoWebhook> {
        return runCatching {
            val resp = apiService.createWebhook(
                owner,
                repo,
                CreateWebhookRequestDto(events = events, config = WebhookConfigDto(url = url))
            )
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "创建 Webhook 失败"))
            val dto = resp.body() ?: throw IllegalStateException("未返回新建 Webhook")
            RepoWebhook(id = dto.id, name = dto.name, active = dto.active, events = dto.events, url = dto.config?.url.orEmpty())
        }
    }

    override suspend fun deleteWebhook(owner: String, repo: String, hookId: Long): Result<Unit> {
        return runCatching {
            val resp = apiService.deleteWebhook(owner, repo, hookId)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "删除 Webhook 失败"))
        }
    }

    override suspend fun listRepoDiscussions(owner: String, repo: String): Result<List<RepoDiscussion>> {
        return listRepoDiscussionsPage(owner, repo, afterCursor = null).map { it.discussions }
    }

    private fun parseDiscussionNode(obj: JsonObject): RepoDiscussion {
        val catObj = obj["category"] as? JsonObject
        val answerObj = obj["answer"] as? JsonObject
        return RepoDiscussion(
            id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
            number = obj["number"]?.jsonPrimitive?.intOrNull ?: 0,
            title = obj["title"]?.jsonPrimitive?.content.orEmpty(),
            body = obj["body"]?.jsonPrimitive?.content.orEmpty(),
            categoryName = catObj?.get("name")?.jsonPrimitive?.content.orEmpty(),
            authorLogin = (obj["author"] as? JsonObject)?.get("login")?.jsonPrimitive?.content ?: "ghost",
            createdAt = obj["createdAt"]?.jsonPrimitive?.content.orEmpty(),
            commentsCount = (obj["comments"] as? JsonObject)?.get("totalCount")?.jsonPrimitive?.intOrNull ?: 0,
            url = obj["url"]?.jsonPrimitive?.content.orEmpty(),
            isClosed = obj["closed"]?.jsonPrimitive?.booleanOrNull ?: false,
            isAnswered = answerObj != null,
            isAnswerable = catObj?.get("isAnswerable")?.jsonPrimitive?.booleanOrNull ?: false,
            viewerCanClose = obj["viewerCanClose"]?.jsonPrimitive?.booleanOrNull ?: false,
            viewerCanReopen = obj["viewerCanReopen"]?.jsonPrimitive?.booleanOrNull ?: false
        )
    }

    override suspend fun listRepoDiscussionsPage(
        owner: String,
        repo: String,
        afterCursor: String?
    ): Result<RepoDiscussionPage> {
        return runCatching {
            val query = """
                query(${'$'}owner: String!, ${'$'}name: String!, ${'$'}after: String) {
                  repository(owner: ${'$'}owner, name: ${'$'}name) {
                    id
                    discussionCategories(first: 20) {
                      nodes {
                        id
                        name
                        description
                        isAnswerable
                      }
                    }
                    discussions(first: 25, after: ${'$'}after, orderBy: {field: UPDATED_AT, direction: DESC}) {
                      pageInfo {
                        hasNextPage
                        endCursor
                      }
                      nodes {
                        id
                        number
                        title
                        body
                        url
                        createdAt
                        closed
                        viewerCanClose
                        viewerCanReopen
                        category { name isAnswerable }
                        answer { id }
                        author { login }
                        comments { totalCount }
                      }
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("owner", JsonPrimitive(owner))
                put("name", JsonPrimitive(repo))
                if (!afterCursor.isNullOrBlank()) {
                    put("after", JsonPrimitive(afterCursor))
                }
            }
            val resp = apiService.graphql(GraphQlRequestDto(query = query, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Discussions 失败"))
            val root = resp.body()?.jsonObject
                ?: return@runCatching RepoDiscussionPage("", emptyList(), emptyList(), null, false)
            val errors = root["errors"]?.jsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "GraphQL 查询失败"
                throw IllegalStateException(msg)
            }
            val repoObj = root["data"]?.jsonObject?.get("repository")?.jsonObject
                ?: return@runCatching RepoDiscussionPage("", emptyList(), emptyList(), null, false)
            val repoId = repoObj["id"]?.jsonPrimitive?.content.orEmpty()
            val categories = repoObj["discussionCategories"]?.jsonObject
                ?.get("nodes")?.jsonArray
                ?.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    RepoDiscussionCategory(
                        id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
                        name = obj["name"]?.jsonPrimitive?.content.orEmpty(),
                        description = obj["description"]?.jsonPrimitive?.content.orEmpty(),
                        isAnswerable = obj["isAnswerable"]?.jsonPrimitive?.booleanOrNull ?: false
                    )
                }.orEmpty()
            val discConn = repoObj["discussions"]?.jsonObject
            val pageInfo = discConn?.get("pageInfo")?.jsonObject
            val hasNextPage = pageInfo?.get("hasNextPage")?.jsonPrimitive?.booleanOrNull ?: false
            val endCursor = pageInfo?.get("endCursor")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            val discussions = discConn?.get("nodes")?.jsonArray
                ?.mapNotNull { el -> (el as? JsonObject)?.let(::parseDiscussionNode) }
                .orEmpty()
            RepoDiscussionPage(
                repositoryId = repoId,
                categories = categories,
                discussions = discussions,
                endCursor = endCursor,
                hasNextPage = hasNextPage
            )
        }
    }

    override suspend fun createDiscussion(
        repositoryId: String,
        categoryId: String,
        title: String,
        body: String
    ): Result<RepoDiscussion> {
        return runCatching {
            val mutation = """
                mutation(${'$'}repositoryId: ID!, ${'$'}categoryId: ID!, ${'$'}title: String!, ${'$'}body: String!) {
                  createDiscussion(input: {repositoryId: ${'$'}repositoryId, categoryId: ${'$'}categoryId, title: ${'$'}title, body: ${'$'}body}) {
                    discussion {
                      id
                      number
                      title
                      body
                      url
                      createdAt
                      closed
                      viewerCanClose
                      viewerCanReopen
                      category { name isAnswerable }
                      answer { id }
                      author { login }
                      comments { totalCount }
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("repositoryId", JsonPrimitive(repositoryId))
                put("categoryId", JsonPrimitive(categoryId))
                put("title", JsonPrimitive(title))
                put("body", JsonPrimitive(body))
            }
            val resp = apiService.graphql(GraphQlRequestDto(query = mutation, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "发布 Discussion 失败"))
            val root = resp.body()?.jsonObject ?: throw IllegalStateException("响应为空")
            val errors = root["errors"]?.jsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "发布失败"
                throw IllegalStateException(msg)
            }
            val obj = root["data"]?.jsonObject
                ?.get("createDiscussion")?.jsonObject
                ?.get("discussion")?.jsonObject
                ?: throw IllegalStateException("未返回新建讨论")
            parseDiscussionNode(obj)
        }
    }

    override suspend fun listDiscussionComments(owner: String, repo: String, number: Int): Result<List<RepoDiscussionComment>> {
        return runCatching {
            val query = """
                query(${'$'}owner: String!, ${'$'}name: String!, ${'$'}number: Int!) {
                  repository(owner: ${'$'}owner, name: ${'$'}name) {
                    discussion(number: ${'$'}number) {
                      comments(first: 50) {
                        nodes {
                          id
                          body
                          createdAt
                          isAnswer
                          viewerCanMarkAsAnswer
                          viewerCanUnmarkAsAnswer
                          author { login }
                          replies(first: 20) {
                            nodes {
                              id
                              body
                              createdAt
                              author { login }
                            }
                          }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("owner", JsonPrimitive(owner))
                put("name", JsonPrimitive(repo))
                put("number", JsonPrimitive(number))
            }
            val resp = apiService.graphql(GraphQlRequestDto(query = query, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取 Discussion 评论失败"))
            val root = resp.body()?.jsonObject ?: return@runCatching emptyList()
            val nodes = root["data"]?.jsonObject
                ?.get("repository")?.jsonObject
                ?.get("discussion")?.jsonObject
                ?.get("comments")?.jsonObject
                ?.get("nodes")?.jsonArray
                ?: return@runCatching emptyList()
            nodes.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val replies = (obj["replies"] as? JsonObject)
                    ?.get("nodes")?.jsonArray
                    ?.mapNotNull { rEl ->
                        val rObj = rEl as? JsonObject ?: return@mapNotNull null
                        RepoDiscussionComment(
                            id = rObj["id"]?.jsonPrimitive?.content.orEmpty(),
                            body = rObj["body"]?.jsonPrimitive?.content.orEmpty(),
                            authorLogin = (rObj["author"] as? JsonObject)?.get("login")?.jsonPrimitive?.content ?: "ghost",
                            createdAt = rObj["createdAt"]?.jsonPrimitive?.content.orEmpty()
                        )
                    }.orEmpty()
                RepoDiscussionComment(
                    id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
                    body = obj["body"]?.jsonPrimitive?.content.orEmpty(),
                    authorLogin = (obj["author"] as? JsonObject)?.get("login")?.jsonPrimitive?.content ?: "ghost",
                    createdAt = obj["createdAt"]?.jsonPrimitive?.content.orEmpty(),
                    isAnswer = obj["isAnswer"]?.jsonPrimitive?.booleanOrNull ?: false,
                    viewerCanMarkAsAnswer = obj["viewerCanMarkAsAnswer"]?.jsonPrimitive?.booleanOrNull ?: false,
                    viewerCanUnmarkAsAnswer = obj["viewerCanUnmarkAsAnswer"]?.jsonPrimitive?.booleanOrNull ?: false,
                    replies = replies
                )
            }
        }
    }

    override suspend fun addDiscussionComment(
        discussionId: String,
        body: String,
        replyToId: String?
    ): Result<RepoDiscussionComment> {
        return runCatching {
            val mutation = """
                mutation(${'$'}discussionId: ID!, ${'$'}body: String!, ${'$'}replyToId: ID) {
                  addDiscussionComment(input: {discussionId: ${'$'}discussionId, body: ${'$'}body, replyToId: ${'$'}replyToId}) {
                    comment {
                      id
                      body
                      createdAt
                      isAnswer
                      viewerCanMarkAsAnswer
                      viewerCanUnmarkAsAnswer
                      author { login }
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("discussionId", JsonPrimitive(discussionId))
                put("body", JsonPrimitive(body))
                if (!replyToId.isNullOrBlank()) {
                    put("replyToId", JsonPrimitive(replyToId))
                }
            }
            val resp = apiService.graphql(GraphQlRequestDto(query = mutation, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "回复 Discussion 失败"))
            val root = resp.body()?.jsonObject ?: throw IllegalStateException("响应为空")
            val errors = root["errors"]?.jsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "回复失败"
                throw IllegalStateException(msg)
            }
            val obj = root["data"]?.jsonObject
                ?.get("addDiscussionComment")?.jsonObject
                ?.get("comment")?.jsonObject
                ?: throw IllegalStateException("未返回新建回复")
            RepoDiscussionComment(
                id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
                body = obj["body"]?.jsonPrimitive?.content.orEmpty(),
                authorLogin = (obj["author"] as? JsonObject)?.get("login")?.jsonPrimitive?.content ?: "me",
                createdAt = obj["createdAt"]?.jsonPrimitive?.content.orEmpty(),
                isAnswer = obj["isAnswer"]?.jsonPrimitive?.booleanOrNull ?: false,
                viewerCanMarkAsAnswer = obj["viewerCanMarkAsAnswer"]?.jsonPrimitive?.booleanOrNull ?: false,
                viewerCanUnmarkAsAnswer = obj["viewerCanUnmarkAsAnswer"]?.jsonPrimitive?.booleanOrNull ?: false
            )
        }
    }

    override suspend fun markDiscussionCommentAsAnswer(commentId: String, isAnswer: Boolean): Result<Unit> {
        return runCatching {
            val op = if (isAnswer) "markDiscussionCommentAsAnswer" else "unmarkDiscussionCommentAsAnswer"
            val mutation = """
                mutation(${'$'}id: ID!) {
                  $op(input: {id: ${'$'}id}) {
                    discussion { id }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject { put("id", JsonPrimitive(commentId)) }
            val resp = apiService.graphql(GraphQlRequestDto(query = mutation, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "操作失败"))
            val root = resp.body()?.jsonObject ?: throw IllegalStateException("响应为空")
            val errors = root["errors"]?.jsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "操作失败"
                throw IllegalStateException(msg)
            }
        }
    }

    override suspend fun setDiscussionClosed(discussionId: String, closed: Boolean): Result<Unit> {
        return runCatching {
            val op = if (closed) "closeDiscussion" else "reopenDiscussion"
            val mutation = """
                mutation(${'$'}discussionId: ID!) {
                  $op(input: {discussionId: ${'$'}discussionId}) {
                    discussion { id closed }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject { put("discussionId", JsonPrimitive(discussionId)) }
            val resp = apiService.graphql(GraphQlRequestDto(query = mutation, variables = vars))
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "操作失败"))
            val root = resp.body()?.jsonObject ?: throw IllegalStateException("响应为空")
            val errors = root["errors"]?.jsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg = errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "操作失败"
                throw IllegalStateException(msg)
            }
        }
    }

    private fun isBinaryExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "ico", "pdf", "zip", "jar", "apk", "so", "ttf", "otf", "woff2", "mp4", "mp3", "exe", "bin", "class", "dex")
    }

    override suspend fun searchDashboardIssues(query: String): Result<List<DashboardIssueItem>> {
        return runCatching {
            val resp = apiService.searchIssues(query = query)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "查询待办失败"))
            val items = resp.body()?.jsonObject?.get("items")?.jsonArray ?: return@runCatching emptyList()
            items.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.content?.toLongOrNull() ?: return@mapNotNull null
                val number = obj["number"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                val repoUrl = obj["repository_url"]?.jsonPrimitive?.content.orEmpty()
                val repoFullName = repoUrl.substringAfter("/repos/", "")
                val state = obj["state"]?.jsonPrimitive?.content ?: "open"
                val isPr = obj.containsKey("pull_request")
                val author = obj["user"]?.jsonObject?.get("login")?.jsonPrimitive?.content.orEmpty()
                val updatedAt = obj["updated_at"]?.jsonPrimitive?.content.orEmpty()
                val comments = obj["comments"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.content.orEmpty()
                DashboardIssueItem(
                    id = id,
                    number = number,
                    title = title,
                    repoFullName = repoFullName,
                    state = state,
                    isPullRequest = isPr,
                    authorLogin = author,
                    updatedAt = updatedAt,
                    commentsCount = comments,
                    htmlUrl = htmlUrl
                )
            }
        }
    }

    override suspend fun listReceivedEvents(username: String): Result<List<ActivityFeedItem>> {
        return runCatching {
            val resp = apiService.listReceivedEvents(username = username)
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "获取动态流失败"))
            val arr = resp.body()?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val type = obj["type"]?.jsonPrimitive?.content.orEmpty()
                val actor = obj["actor"]?.jsonObject
                val actorLogin = actor?.get("login")?.jsonPrimitive?.content.orEmpty()
                val actorAvatar = actor?.get("avatar_url")?.jsonPrimitive?.content
                val repoName = obj["repo"]?.jsonObject?.get("name")?.jsonPrimitive?.content.orEmpty()
                val payload = obj["payload"]?.jsonObject
                val createdAt = obj["created_at"]?.jsonPrimitive?.content.orEmpty()
                val summary = when (type) {
                    "WatchEvent" -> "标星了仓库 $repoName"
                    "ForkEvent" -> "Fork 了仓库 $repoName"
                    "PushEvent" -> {
                        val ref = payload?.get("ref")?.jsonPrimitive?.content.orEmpty().removePrefix("refs/heads/")
                        val size = payload?.get("size")?.jsonPrimitive?.content?.toIntOrNull() ?: 1
                        "向 $repoName ($ref) 推送了 $size 条提交"
                    }
                    "ReleaseEvent" -> {
                        val tag = payload?.get("release")?.jsonObject?.get("tag_name")?.jsonPrimitive?.content.orEmpty()
                        "发布了 $repoName $tag"
                    }
                    "IssuesEvent" -> {
                        val action = payload?.get("action")?.jsonPrimitive?.content.orEmpty()
                        val num = payload?.get("issue")?.jsonObject?.get("number")?.jsonPrimitive?.content.orEmpty()
                        "$action Issue #$num · $repoName"
                    }
                    "PullRequestEvent" -> {
                        val action = payload?.get("action")?.jsonPrimitive?.content.orEmpty()
                        val num = payload?.get("pull_request")?.jsonObject?.get("number")?.jsonPrimitive?.content.orEmpty()
                        "$action PR #$num · $repoName"
                    }
                    "CreateEvent" -> {
                        val refType = payload?.get("ref_type")?.jsonPrimitive?.content.orEmpty()
                        val ref = payload?.get("ref")?.jsonPrimitive?.content.orEmpty()
                        "在 $repoName 创建了 $refType $ref".trim()
                    }
                    else -> "$type · $repoName"
                }
                ActivityFeedItem(
                    id = id,
                    type = type,
                    actorLogin = actorLogin,
                    actorAvatarUrl = actorAvatar,
                    repoFullName = repoName,
                    summary = summary,
                    createdAt = createdAt
                )
            }
        }
    }

    override suspend fun mergeBranches(
        owner: String,
        repo: String,
        base: String,
        head: String,
        commitMessage: String?
    ): Result<String> {
        return runCatching {
            val body = buildJsonObject {
                put("base", JsonPrimitive(base))
                put("head", JsonPrimitive(head))
                if (!commitMessage.isNullOrBlank()) {
                    put("commit_message", JsonPrimitive(commitMessage))
                }
            }
            val resp = apiService.mergeBranches(owner, repo, body)
            if (resp.code() == 204) return@runCatching "分支 $base 已包含 $head 的全部提交，无需合并"
            if (!resp.isSuccessful) throw IllegalStateException(parseError(resp, "合并分支失败"))
            val sha = resp.body()?.jsonObject?.get("sha")?.jsonPrimitive?.content?.take(7).orEmpty()
            "已成功将 $head 合并至 $base${if (sha.isNotBlank()) " ($sha)" else ""}"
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
        htmlUrl = htmlUrl,
        canPush = permissions?.let { it.push || it.maintain || it.admin } ?: false,
        canAdmin = permissions?.admin ?: false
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
        hasDiscussions = hasDiscussions,
        canPush = permissions?.let { it.push || it.maintain || it.admin } ?: false,
        canAdmin = permissions?.admin ?: false
    )
}
