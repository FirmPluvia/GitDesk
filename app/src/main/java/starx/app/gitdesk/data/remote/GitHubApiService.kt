package starx.app.gitdesk.data.remote

import starx.app.gitdesk.data.remote.dto.AddCollaboratorRequestDto
import starx.app.gitdesk.data.remote.dto.BranchDto
import starx.app.gitdesk.data.remote.dto.CollaboratorDto
import starx.app.gitdesk.data.remote.dto.CompareCommitsResponseDto
import starx.app.gitdesk.data.remote.dto.CreateReactionRequestDto
import starx.app.gitdesk.data.remote.dto.CreateWebhookRequestDto
import starx.app.gitdesk.data.remote.dto.GraphQlRequestDto
import starx.app.gitdesk.data.remote.dto.OrganizationDto
import starx.app.gitdesk.data.remote.dto.UpdatePullRequestStateDto
import starx.app.gitdesk.data.remote.dto.WebhookDto
import starx.app.gitdesk.data.remote.dto.CheckAnnotationDto
import starx.app.gitdesk.data.remote.dto.CheckRunsResponseDto
import starx.app.gitdesk.data.remote.dto.DependabotAlertDto
import starx.app.gitdesk.data.remote.dto.ContributorDto
import starx.app.gitdesk.data.remote.dto.GistDto
import starx.app.gitdesk.data.remote.dto.SearchUserDto
import starx.app.gitdesk.data.remote.dto.UpsertGistRequestDto
import starx.app.gitdesk.data.remote.dto.UserEventDto
import starx.app.gitdesk.data.remote.dto.CreateBlobRequestDto
import starx.app.gitdesk.data.remote.dto.CreateBlobResponseDto
import starx.app.gitdesk.data.remote.dto.CreateCommentRequestDto
import starx.app.gitdesk.data.remote.dto.CreateCommitRequestDto
import starx.app.gitdesk.data.remote.dto.CreateCommitResponseDto
import starx.app.gitdesk.data.remote.dto.CreateIssueRequestDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestDto
import starx.app.gitdesk.data.remote.dto.CommitActivityWeekDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestReviewCommentDto
import starx.app.gitdesk.data.remote.dto.CreatePullRequestReviewDto
import starx.app.gitdesk.data.remote.dto.PullRequestReviewCommentDto
import starx.app.gitdesk.data.remote.dto.IssueLabelDto
import starx.app.gitdesk.data.remote.dto.CreateRefRequestDto
import starx.app.gitdesk.data.remote.dto.CreateRepoRequestDto
import starx.app.gitdesk.data.remote.dto.CreateTreeRequestDto
import starx.app.gitdesk.data.remote.dto.CreateTreeResponseDto
import starx.app.gitdesk.data.remote.dto.DeleteFileRequestDto
import starx.app.gitdesk.data.remote.dto.DispatchWorkflowRequestDto
import starx.app.gitdesk.data.remote.dto.SearchCodeResponseDto
import starx.app.gitdesk.data.remote.dto.SearchReposResponseDto
import starx.app.gitdesk.data.remote.dto.SearchUsersResponseDto
import starx.app.gitdesk.data.remote.dto.GitCommitDetailDto
import starx.app.gitdesk.data.remote.dto.GitHubRepoDetailDto
import starx.app.gitdesk.data.remote.dto.GitHubRepoDto
import starx.app.gitdesk.data.remote.dto.GitHubUserDto
import starx.app.gitdesk.data.remote.dto.GitRefDto
import starx.app.gitdesk.data.remote.dto.GitTreeResponseDto
import starx.app.gitdesk.data.remote.dto.IssueCommentDto
import starx.app.gitdesk.data.remote.dto.IssueDto
import starx.app.gitdesk.data.remote.dto.MergePullRequestDto
import starx.app.gitdesk.data.remote.dto.MergeUpstreamRequestDto
import starx.app.gitdesk.data.remote.dto.MergeUpstreamResponseDto
import starx.app.gitdesk.data.remote.dto.NotificationDto
import starx.app.gitdesk.data.remote.dto.RepoTagDto
import starx.app.gitdesk.data.remote.dto.PullRequestDto
import starx.app.gitdesk.data.remote.dto.PutFileContentRequestDto
import starx.app.gitdesk.data.remote.dto.PutFileContentResponseDto
import starx.app.gitdesk.data.remote.dto.PutRepoSecretRequestDto
import starx.app.gitdesk.data.remote.dto.RepoPublicKeyDto
import starx.app.gitdesk.data.remote.dto.RepoSecretsResponseDto
import starx.app.gitdesk.data.remote.dto.RepoVariablesResponseDto
import starx.app.gitdesk.data.remote.dto.UpsertRepoVariableRequestDto
import starx.app.gitdesk.data.remote.dto.ReleaseAssetDto
import starx.app.gitdesk.data.remote.dto.ReleaseDto
import starx.app.gitdesk.data.remote.dto.ReplaceTopicsRequestDto
import starx.app.gitdesk.data.remote.dto.ReplaceTopicsResponseDto
import starx.app.gitdesk.data.remote.dto.RepoChangedFileDto
import starx.app.gitdesk.data.remote.dto.RepoCommitDetailResponseDto
import starx.app.gitdesk.data.remote.dto.RepoCommitListItemDto
import starx.app.gitdesk.data.remote.dto.RepoFileContentDto
import starx.app.gitdesk.data.remote.dto.UpdateFileContentRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateIssueRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateRefRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateRepoRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateUserProfileRequestDto
import starx.app.gitdesk.data.remote.dto.UpsertReleaseRequestDto
import starx.app.gitdesk.data.remote.dto.WorkflowJobsResponseDto
import starx.app.gitdesk.data.remote.dto.WorkflowArtifactsResponseDto
import starx.app.gitdesk.data.remote.dto.WorkflowRunsResponseDto
import starx.app.gitdesk.data.remote.dto.WorkflowsResponseDto
import kotlinx.serialization.json.JsonElement
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Header
import retrofit2.http.Streaming
import retrofit2.http.Url

interface GitHubApiService {
    @GET("user")
    suspend fun getAuthenticatedUser(): Response<GitHubUserDto>

    @PATCH("user")
    suspend fun updateAuthenticatedUser(@Body body: UpdateUserProfileRequestDto): Response<GitHubUserDto>

    @GET("user/repos")
    suspend fun listUserRepos(
        @Query("sort") sort: String = "updated",
        @Query("direction") direction: String = "desc",
        @Query("affiliation") affiliation: String = "owner,collaborator,organization_member",
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1
    ): List<GitHubRepoDto>

    @POST("user/repos")
    suspend fun createRepository(@Body body: CreateRepoRequestDto): Response<GitHubRepoDto>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepositoryDetail(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubRepoDetailDto>

    @PATCH("repos/{owner}/{repo}")
    suspend fun updateRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: UpdateRepoRequestDto
    ): Response<GitHubRepoDetailDto>

    @PUT("repos/{owner}/{repo}/topics")
    suspend fun replaceTopics(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: ReplaceTopicsRequestDto
    ): Response<ReplaceTopicsResponseDto>

    @DELETE("repos/{owner}/{repo}")
    suspend fun deleteRepository(@Path("owner") owner: String, @Path("repo") repo: String): Response<Unit>

    @GET("user/starred/{owner}/{repo}")
    suspend fun checkStarred(@Path("owner") owner: String, @Path("repo") repo: String): Response<Unit>

    @PUT("user/starred/{owner}/{repo}")
    suspend fun starRepository(@Path("owner") owner: String, @Path("repo") repo: String): Response<Unit>

    @DELETE("user/starred/{owner}/{repo}")
    suspend fun unstarRepository(@Path("owner") owner: String, @Path("repo") repo: String): Response<Unit>

    @GET("repos/{owner}/{repo}/readme")
    suspend fun getReadme(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("ref") ref: String
    ): Response<RepoFileContentDto>

    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): List<BranchDto>

    @GET("repos/{owner}/{repo}/commits")
    suspend fun listCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") branch: String,
        @Query("per_page") perPage: Int = 25,
        @Query("page") page: Int = 1
    ): List<RepoCommitListItemDto>

    @GET("repos/{owner}/{repo}/commits/{ref}")
    suspend fun getCommitDetail(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("ref") ref: String
    ): Response<RepoCommitDetailResponseDto>

    // --- Issues & Pull Requests ---
    @GET("repos/{owner}/{repo}/issues")
    suspend fun listIssues(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): List<IssueDto>

    @POST("repos/{owner}/{repo}/issues")
    suspend fun createIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateIssueRequestDto
    ): Response<IssueDto>

    @PATCH("repos/{owner}/{repo}/issues/{issue_number}")
    suspend fun updateIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int,
        @Body body: UpdateIssueRequestDto
    ): Response<IssueDto>

    @GET("repos/{owner}/{repo}/issues/{issue_number}/comments")
    suspend fun listIssueComments(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int
    ): List<IssueCommentDto>

    @POST("repos/{owner}/{repo}/issues/{issue_number}/comments")
    suspend fun createIssueComment(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("issue_number") issueNumber: Int,
        @Body body: CreateCommentRequestDto
    ): Response<IssueCommentDto>

    @GET("repos/{owner}/{repo}/pulls")
    suspend fun listPullRequests(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): List<PullRequestDto>

    @GET("repos/{owner}/{repo}/pulls/{pull_number}")
    suspend fun getPullRequestDetail(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int
    ): Response<PullRequestDto>

    @GET("repos/{owner}/{repo}/pulls/{pull_number}/files")
    suspend fun listPullRequestFiles(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Query("per_page") perPage: Int = 50
    ): List<RepoChangedFileDto>

    @PUT("repos/{owner}/{repo}/pulls/{pull_number}/merge")
    suspend fun mergePullRequest(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body body: MergePullRequestDto
    ): Response<Unit>

    // --- GitHub Actions ---
    @GET("repos/{owner}/{repo}/actions/workflows")
    suspend fun listWorkflows(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<WorkflowsResponseDto>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 25,
        @Query("page") page: Int = 1
    ): Response<WorkflowRunsResponseDto>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    suspend fun listWorkflowJobs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<WorkflowJobsResponseDto>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/artifacts")
    suspend fun listWorkflowArtifacts(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<WorkflowArtifactsResponseDto>

    @Streaming
    @GET("repos/{owner}/{repo}/actions/artifacts/{artifact_id}/zip")
    suspend fun downloadWorkflowArtifact(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("artifact_id") artifactId: Long
    ): Response<ResponseBody>

    @GET("repos/{owner}/{repo}/actions/jobs/{job_id}/logs")
    suspend fun getJobLogs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("job_id") jobId: Long
    ): Response<ResponseBody>

    @GET("repos/{owner}/{repo}/dependabot/alerts")
    suspend fun listDependabotAlerts(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
        @Query("per_page") perPage: Int = 50
    ): Response<List<DependabotAlertDto>>

    @GET("repos/{owner}/{repo}/commits/{ref}/check-runs")
    suspend fun listCommitCheckRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("ref") ref: String,
        @Query("per_page") perPage: Int = 50
    ): Response<CheckRunsResponseDto>

    @GET("repos/{owner}/{repo}/check-runs/{check_run_id}/annotations")
    suspend fun getCheckRunAnnotations(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("check_run_id") checkRunId: Long
    ): Response<List<CheckAnnotationDto>>

    @POST("repos/{owner}/{repo}/actions/runs/{run_id}/rerun")
    suspend fun rerunWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/actions/runs/{run_id}/cancel")
    suspend fun cancelWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    suspend fun dispatchWorkflow(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow_id") workflowId: Long,
        @Body body: DispatchWorkflowRequestDto
    ): Response<Unit>

    // --- GitHub Actions Secrets ---
    @GET("repos/{owner}/{repo}/actions/secrets")
    suspend fun listRepoSecrets(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): Response<RepoSecretsResponseDto>

    @GET("repos/{owner}/{repo}/actions/secrets/public-key")
    suspend fun getRepoPublicKey(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepoPublicKeyDto>

    @PUT("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun upsertRepoSecret(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String,
        @Body body: PutRepoSecretRequestDto
    ): Response<Unit>

    @DELETE("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun deleteRepoSecret(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String
    ): Response<Unit>

    // --- Releases ---
    @GET("repos/{owner}/{repo}/releases")
    suspend fun listReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): List<ReleaseDto>

    @POST("repos/{owner}/{repo}/releases")
    suspend fun createRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: UpsertReleaseRequestDto
    ): Response<ReleaseDto>

    @PATCH("repos/{owner}/{repo}/releases/{release_id}")
    suspend fun updateRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("release_id") releaseId: Long,
        @Body body: UpsertReleaseRequestDto
    ): Response<ReleaseDto>

    @DELETE("repos/{owner}/{repo}/releases/{release_id}")
    suspend fun deleteRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("release_id") releaseId: Long
    ): Response<Unit>

    // --- Contents API for Code Browser & Editor ---
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String
    ): Response<JsonElement>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun updateFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: UpdateFileContentRequestDto
    ): Response<PutFileContentResponseDto>

    @HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: DeleteFileRequestDto
    ): Response<PutFileContentResponseDto>

    // --- Git Data API ---
    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    suspend fun getBranchRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String
    ): Response<GitRefDto>

    @GET("repos/{owner}/{repo}/git/commits/{commit_sha}")
    suspend fun getGitCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("commit_sha") commitSha: String
    ): Response<GitCommitDetailDto>

    @GET("repos/{owner}/{repo}/git/trees/{tree_sha}")
    suspend fun getGitTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tree_sha") treeSha: String,
        @Query("recursive") recursive: Int = 1
    ): Response<GitTreeResponseDto>

    @POST("repos/{owner}/{repo}/git/blobs")
    suspend fun createBlob(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateBlobRequestDto
    ): Response<CreateBlobResponseDto>

    @POST("repos/{owner}/{repo}/git/trees")
    suspend fun createTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateTreeRequestDto
    ): Response<CreateTreeResponseDto>

    @POST("repos/{owner}/{repo}/git/commits")
    suspend fun createCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateCommitRequestDto
    ): Response<CreateCommitResponseDto>

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    suspend fun updateRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String,
        @Body body: UpdateRefRequestDto
    ): Response<GitRefDto>

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateRefRequestDto
    ): Response<GitRefDto>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: PutFileContentRequestDto
    ): Response<PutFileContentResponseDto>

    // --- Explore & Search & Fork ---
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<SearchReposResponseDto>

    @GET("search/users")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<SearchUsersResponseDto>

    @GET("search/code")
    suspend fun searchCode(
        @Query("q") query: String,
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): Response<SearchCodeResponseDto>

    @GET("users/{username}/repos")
    suspend fun listUserPublicRepos(
        @Path("username") username: String,
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 40
    ): Response<List<GitHubRepoDto>>

    @POST("repos/{owner}/{repo}/forks")
    suspend fun forkRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubRepoDto>

    // --- Notifications, Starred Repos, Tags, Refs & Sync Fork ---
    @GET("notifications")
    suspend fun listNotifications(
        @Query("all") all: Boolean = false,
        @Query("per_page") perPage: Int = 50
    ): Response<List<NotificationDto>>

    @PUT("notifications")
    suspend fun markAllNotificationsRead(): Response<Unit>

    @PATCH("notifications/threads/{thread_id}")
    suspend fun markNotificationRead(
        @Path("thread_id") threadId: String
    ): Response<Unit>

    @GET("user/starred")
    suspend fun listStarredRepos(
        @Query("sort") sort: String = "updated",
        @Query("direction") direction: String = "desc",
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1
    ): Response<List<GitHubRepoDto>>

    @GET("repos/{owner}/{repo}/tags")
    suspend fun listTags(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): Response<List<RepoTagDto>>

    @DELETE("repos/{owner}/{repo}/git/refs/{ref}")
    suspend fun deleteGitRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("ref", encoded = true) ref: String
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/merge-upstream")
    suspend fun mergeUpstream(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: MergeUpstreamRequestDto
    ): Response<MergeUpstreamResponseDto>

    // --- GitHub Actions Variables ---
    @GET("repos/{owner}/{repo}/actions/variables")
    suspend fun listRepoVariables(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): Response<RepoVariablesResponseDto>

    @POST("repos/{owner}/{repo}/actions/variables")
    suspend fun createRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: UpsertRepoVariableRequestDto
    ): Response<Unit>

    @PATCH("repos/{owner}/{repo}/actions/variables/{name}")
    suspend fun updateRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("name") name: String,
        @Body body: UpsertRepoVariableRequestDto
    ): Response<Unit>

    @DELETE("repos/{owner}/{repo}/actions/variables/{name}")
    suspend fun deleteRepoVariable(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("name") name: String
    ): Response<Unit>

    // --- Release Assets Upload / Delete / Download ---
    @POST
    suspend fun uploadReleaseAsset(
        @Url uploadUrl: String,
        @Header("Content-Type") contentType: String,
        @Body body: RequestBody
    ): Response<ReleaseAssetDto>

    @DELETE("repos/{owner}/{repo}/releases/assets/{asset_id}")
    suspend fun deleteReleaseAsset(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("asset_id") assetId: Long
    ): Response<Unit>

    @Streaming
    @GET
    suspend fun downloadFileByUrl(@Url url: String): Response<ResponseBody>

    // --- User Profile, Follow, Followers/Following, Activity Events ---
    @GET("users/{username}")
    suspend fun getUserProfile(@Path("username") username: String): Response<GitHubUserDto>

    @GET("user/following/{username}")
    suspend fun checkFollowing(@Path("username") username: String): Response<Unit>

    @PUT("user/following/{username}")
    suspend fun followUser(@Path("username") username: String): Response<Unit>

    @DELETE("user/following/{username}")
    suspend fun unfollowUser(@Path("username") username: String): Response<Unit>

    @GET("users/{username}/followers")
    suspend fun listUserFollowers(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<SearchUserDto>>

    @GET("users/{username}/following")
    suspend fun listUserFollowing(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<SearchUserDto>>

    @GET("users/{username}/events/public")
    suspend fun listUserPublicEvents(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 100
    ): Response<List<UserEventDto>>

    // --- Repo Contributors, Stargazers, Forks ---
    @GET("repos/{owner}/{repo}/contributors")
    suspend fun listRepoContributors(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<ContributorDto>>

    @GET("repos/{owner}/{repo}/stargazers")
    suspend fun listRepoStargazers(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<SearchUserDto>>

    @GET("repos/{owner}/{repo}/forks")
    suspend fun listRepoForks(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sort") sort: String = "newest",
        @Query("per_page") perPage: Int = 50
    ): Response<List<GitHubRepoDto>>

    // --- Gists ---
    @GET("gists")
    suspend fun listMyGists(
        @Query("per_page") perPage: Int = 50
    ): Response<List<GistDto>>

    @GET("gists/{gist_id}")
    suspend fun getGist(@Path("gist_id") gistId: String): Response<GistDto>

    @POST("gists")
    suspend fun createGist(@Body body: UpsertGistRequestDto): Response<GistDto>

    @PATCH("gists/{gist_id}")
    suspend fun updateGist(
        @Path("gist_id") gistId: String,
        @Body body: UpsertGistRequestDto
    ): Response<GistDto>

    @DELETE("gists/{gist_id}")
    suspend fun deleteGist(@Path("gist_id") gistId: String): Response<Unit>

    // --- Create PR, PR Review, Repo Labels ---
    @POST("repos/{owner}/{repo}/pulls")
    suspend fun createPullRequest(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreatePullRequestDto
    ): Response<PullRequestDto>

    @POST("repos/{owner}/{repo}/pulls/{pull_number}/reviews")
    suspend fun createPullRequestReview(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body body: CreatePullRequestReviewDto
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/pulls/{pull_number}/comments")
    suspend fun listPullRequestReviewComments(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Query("per_page") perPage: Int = 100
    ): Response<List<PullRequestReviewCommentDto>>

    @POST("repos/{owner}/{repo}/pulls/{pull_number}/comments")
    suspend fun createPullRequestReviewComment(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body body: CreatePullRequestReviewCommentDto
    ): Response<PullRequestReviewCommentDto>

    @GET("repos/{owner}/{repo}/languages")
    suspend fun getRepoLanguages(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Map<String, Long>>

    @GET("repos/{owner}/{repo}/stats/commit_activity")
    suspend fun getRepoCommitActivity(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<CommitActivityWeekDto>>

    @GET("repos/{owner}/{repo}/labels")
    suspend fun listRepoLabels(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): Response<List<IssueLabelDto>>

    // --- Repo Source Zipball ---
    @Streaming
    @GET("repos/{owner}/{repo}/zipball/{ref}")
    suspend fun downloadRepoZipball(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("ref", encoded = true) ref: String
    ): Response<ResponseBody>

    // --- Goal 2: Compare, File Commits, Comment Reactions/Edit/Delete, PR State, Orgs, Collaborators, Webhooks, GraphQL ---
    @GET("repos/{owner}/{repo}/compare/{basehead}")
    suspend fun compareCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("basehead", encoded = true) basehead: String
    ): Response<CompareCommitsResponseDto>

    @GET("repos/{owner}/{repo}/commits")
    suspend fun listFileCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") branch: String,
        @Query("path") path: String,
        @Query("per_page") perPage: Int = 25
    ): Response<List<RepoCommitListItemDto>>

    @PATCH("repos/{owner}/{repo}/issues/comments/{comment_id}")
    suspend fun updateIssueComment(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("comment_id") commentId: Long,
        @Body body: CreateCommentRequestDto
    ): Response<IssueCommentDto>

    @DELETE("repos/{owner}/{repo}/issues/comments/{comment_id}")
    suspend fun deleteIssueComment(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("comment_id") commentId: Long
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/issues/comments/{comment_id}/reactions")
    suspend fun addIssueCommentReaction(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("comment_id") commentId: Long,
        @Body body: CreateReactionRequestDto
    ): Response<JsonElement>

    @PATCH("repos/{owner}/{repo}/pulls/{pull_number}")
    suspend fun updatePullRequestState(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("pull_number") pullNumber: Int,
        @Body body: UpdatePullRequestStateDto
    ): Response<PullRequestDto>

    @GET("user/orgs")
    suspend fun listMyOrganizations(
        @Query("per_page") perPage: Int = 50
    ): Response<List<OrganizationDto>>

    @GET("orgs/{org}/repos")
    suspend fun listOrganizationRepos(
        @Path("org") org: String,
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 50
    ): Response<List<GitHubRepoDto>>

    @GET("repos/{owner}/{repo}/collaborators")
    suspend fun listCollaborators(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<CollaboratorDto>>

    @PUT("repos/{owner}/{repo}/collaborators/{username}")
    suspend fun addCollaborator(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("username") username: String,
        @Body body: AddCollaboratorRequestDto
    ): Response<JsonElement>

    @DELETE("repos/{owner}/{repo}/collaborators/{username}")
    suspend fun removeCollaborator(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("username") username: String
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/hooks")
    suspend fun listWebhooks(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50
    ): Response<List<WebhookDto>>

    @POST("repos/{owner}/{repo}/hooks")
    suspend fun createWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateWebhookRequestDto
    ): Response<WebhookDto>

    @DELETE("repos/{owner}/{repo}/hooks/{hook_id}")
    suspend fun deleteWebhook(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("hook_id") hookId: Long
    ): Response<Unit>

    @POST("graphql")
    suspend fun graphql(@Body body: GraphQlRequestDto): Response<JsonElement>

    @GET("search/issues")
    suspend fun searchIssues(
        @Query("q") query: String,
        @Query("sort") sort: String = "updated",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 30
    ): Response<JsonElement>

    @GET("users/{username}/received_events")
    suspend fun listReceivedEvents(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 30
    ): Response<JsonElement>

    @POST("repos/{owner}/{repo}/merges")
    suspend fun mergeBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: JsonElement
    ): Response<JsonElement>
}
