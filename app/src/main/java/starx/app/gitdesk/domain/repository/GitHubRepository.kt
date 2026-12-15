package starx.app.gitdesk.domain.repository

import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.ActivityFeedItem
import starx.app.gitdesk.domain.model.DashboardIssueItem
import starx.app.gitdesk.domain.model.ExploreCodeItem
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubNotification
import starx.app.gitdesk.domain.model.ContributionDay
import starx.app.gitdesk.domain.model.GitHubGist
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoContributor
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
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoComment
import starx.app.gitdesk.domain.model.RepoCommitDetail
import starx.app.gitdesk.domain.model.RepoCommitSummary
import starx.app.gitdesk.domain.model.RepoFileContent
import starx.app.gitdesk.domain.model.RepoIssue
import starx.app.gitdesk.domain.model.RepoPullRequest
import starx.app.gitdesk.domain.model.RepoRelease
import android.net.Uri
import starx.app.gitdesk.data.local.SavedDownloadFile
import java.io.File
import starx.app.gitdesk.domain.model.RepoSecret
import starx.app.gitdesk.domain.model.RepoVariable
import starx.app.gitdesk.domain.model.RepoTreeItem
import starx.app.gitdesk.domain.model.RepoWorkflow
import starx.app.gitdesk.domain.model.RepoWorkflowArtifact
import starx.app.gitdesk.domain.model.RepoWorkflowJob
import starx.app.gitdesk.domain.model.RepoWorkflowRun
import starx.app.gitdesk.domain.model.GitHubOrganization
import starx.app.gitdesk.domain.model.RepoCollaborator
import starx.app.gitdesk.domain.model.RepoCompareResult
import starx.app.gitdesk.domain.model.RepoDiscussion
import starx.app.gitdesk.domain.model.RepoDiscussionPage
import starx.app.gitdesk.domain.model.RepoDiscussionComment
import starx.app.gitdesk.domain.model.RepoWebhook
import starx.app.gitdesk.domain.model.UpdateRepoParams

interface GitHubRepository {
    suspend fun listRepositories(page: Int = 1, perPage: Int = 50): Result<List<GitHubRepo>>
    suspend fun listBranches(owner: String, repo: String): Result<List<RepoBranch>>
    suspend fun listCommits(owner: String, repo: String, branch: String, page: Int = 1): Result<List<RepoCommitSummary>>
    suspend fun getCommitDetail(owner: String, repo: String, sha: String): Result<RepoCommitDetail>
    suspend fun createRepository(params: CreateRepoParams): Result<GitHubRepo>
    suspend fun getRepositoryDetail(owner: String, repo: String): Result<GitHubRepoDetail>
    suspend fun updateRepository(owner: String, repo: String, params: UpdateRepoParams): Result<GitHubRepoDetail>
    suspend fun deleteRepository(owner: String, repo: String): Result<Unit>

    // Star & README
    suspend fun isStarred(owner: String, repo: String): Boolean
    suspend fun setStarred(owner: String, repo: String, starred: Boolean): Result<Unit>
    suspend fun getReadmeText(owner: String, repo: String, branch: String): Result<String?>

    // Issues & PRs
    suspend fun listIssues(owner: String, repo: String, state: String, page: Int = 1): Result<List<RepoIssue>>
    suspend fun createIssue(owner: String, repo: String, title: String, body: String): Result<RepoIssue>
    suspend fun updateIssue(owner: String, repo: String, issueNumber: Int, title: String?, body: String?, state: String?): Result<RepoIssue>
    suspend fun listIssueComments(owner: String, repo: String, issueNumber: Int): Result<List<RepoComment>>
    suspend fun addIssueComment(owner: String, repo: String, issueNumber: Int, body: String): Result<RepoComment>
    suspend fun listPullRequests(owner: String, repo: String, state: String, page: Int = 1): Result<List<RepoPullRequest>>
    suspend fun getPullRequestDetail(owner: String, repo: String, pullNumber: Int): Result<RepoPullRequest>
    suspend fun listPullRequestFiles(owner: String, repo: String, pullNumber: Int): Result<List<RepoChangedFile>>
    suspend fun listDependabotAlerts(owner: String, repo: String, state: String = "open"): Result<List<RepoDependabotAlert>>
    suspend fun listCommitCheckRuns(owner: String, repo: String, ref: String): Result<List<PrCheckRun>>
    suspend fun listPullRequestReviewComments(owner: String, repo: String, pullNumber: Int): Result<List<PrReviewInlineComment>>
    suspend fun createPullRequestReviewComment(owner: String, repo: String, pullNumber: Int, path: String, line: Int, body: String): Result<PrReviewInlineComment>
    suspend fun getRepoLanguages(owner: String, repo: String): Result<List<RepoLanguageStat>>
    suspend fun getRepoCommitActivity(owner: String, repo: String): Result<List<RepoWeeklyCommitStat>>
    suspend fun mergePullRequest(owner: String, repo: String, pullNumber: Int, commitTitle: String?, mergeMethod: String = "merge"): Result<Unit>

    // Actions & Releases
    suspend fun listWorkflows(owner: String, repo: String): Result<List<RepoWorkflow>>
    suspend fun listWorkflowRuns(owner: String, repo: String, page: Int = 1): Result<List<RepoWorkflowRun>>
    suspend fun listWorkflowJobs(owner: String, repo: String, runId: Long): Result<List<RepoWorkflowJob>>
    suspend fun rerunWorkflowRun(owner: String, repo: String, runId: Long): Result<Unit>
    suspend fun cancelWorkflowRun(owner: String, repo: String, runId: Long): Result<Unit>
    suspend fun dispatchWorkflow(owner: String, repo: String, workflowId: Long, ref: String, inputs: Map<String, String> = emptyMap()): Result<Unit>
    suspend fun listReleases(owner: String, repo: String, page: Int = 1): Result<List<RepoRelease>>
    suspend fun createRelease(owner: String, repo: String, tagName: String, name: String, body: String, isPrerelease: Boolean): Result<RepoRelease>
    suspend fun updateRelease(owner: String, repo: String, releaseId: Long, tagName: String, name: String, body: String, isPrerelease: Boolean): Result<RepoRelease>
    suspend fun deleteRelease(owner: String, repo: String, releaseId: Long): Result<Unit>

    // Code viewer & editor
    suspend fun listDirectoryContents(owner: String, repo: String, path: String, branch: String): Result<List<RepoTreeItem>>
    suspend fun listAllFilePaths(owner: String, repo: String, branch: String): Result<List<RepoTreeItem>>
    suspend fun getFileContent(owner: String, repo: String, path: String, branch: String): Result<RepoFileContent>
    suspend fun saveFileContent(owner: String, repo: String, path: String, branch: String, content: String, message: String, sha: String?): Result<String>
    suspend fun deleteFile(owner: String, repo: String, path: String, branch: String, sha: String, message: String): Result<Unit>
    suspend fun uploadLocalFile(owner: String, repo: String, path: String, branch: String, fileUri: Uri, message: String): Result<String>
    suspend fun renameOrMoveFile(owner: String, repo: String, oldPath: String, newPath: String, branch: String, oldSha: String, message: String): Result<String>

    // Actions Secrets
    suspend fun listRepoSecrets(owner: String, repo: String): Result<List<RepoSecret>>
    suspend fun upsertRepoSecret(owner: String, repo: String, secretName: String, plainValue: String): Result<Unit>
    suspend fun deleteRepoSecret(owner: String, repo: String, secretName: String): Result<Unit>

    // Actions Artifacts
    suspend fun listWorkflowArtifacts(owner: String, repo: String, runId: Long): Result<List<RepoWorkflowArtifact>>
    suspend fun downloadWorkflowArtifactToDownloads(owner: String, repo: String, artifactId: Long, artifactName: String, onProgress: (Long, Long) -> Unit = { _, _ -> }): Result<SavedDownloadFile>

    // User Profile
    suspend fun getMyProfile(): Result<GitHubUserProfile>
    suspend fun updateMyProfile(name: String, bio: String, company: String, location: String, blog: String): Result<GitHubUserProfile>

    // Explore, Search & Fork
    suspend fun searchRepositories(query: String, sort: String = "stars", page: Int = 1): Result<List<GitHubRepo>>
    suspend fun searchUsers(query: String, page: Int = 1): Result<List<ExploreUserItem>>
    suspend fun searchCode(query: String, page: Int = 1): Result<List<ExploreCodeItem>>
    suspend fun listUserPublicRepos(username: String): Result<List<GitHubRepo>>
    suspend fun forkRepository(owner: String, repo: String): Result<GitHubRepo>

    // Notifications, Starred, Branch/Tag Management & Sync Fork
    suspend fun listStarredRepositories(page: Int = 1, perPage: Int = 50): Result<List<GitHubRepo>>
    suspend fun listNotifications(includeRead: Boolean = false): Result<List<GitHubNotification>>
    suspend fun markAllNotificationsRead(): Result<Unit>
    suspend fun markNotificationRead(threadId: String): Result<Unit>
    suspend fun listTags(owner: String, repo: String): Result<List<RepoTag>>
    suspend fun createBranch(owner: String, repo: String, newBranchName: String, fromCommitSha: String): Result<Unit>
    suspend fun deleteBranch(owner: String, repo: String, branchName: String): Result<Unit>
    suspend fun createTag(owner: String, repo: String, tagName: String, commitSha: String): Result<Unit>
    suspend fun deleteTag(owner: String, repo: String, tagName: String): Result<Unit>
    suspend fun syncFork(owner: String, repo: String, branch: String): Result<SyncForkResult>

    // Actions Variables
    suspend fun listRepoVariables(owner: String, repo: String): Result<List<RepoVariable>>
    suspend fun createRepoVariable(owner: String, repo: String, name: String, value: String): Result<Unit>
    suspend fun updateRepoVariable(owner: String, repo: String, name: String, value: String): Result<Unit>
    suspend fun deleteRepoVariable(owner: String, repo: String, name: String): Result<Unit>

    // Release Assets Upload / Delete / Download
    suspend fun uploadReleaseAsset(owner: String, repo: String, releaseId: Long, fileUri: Uri, fileName: String, mimeType: String): Result<Unit>
    suspend fun deleteReleaseAsset(owner: String, repo: String, assetId: Long): Result<Unit>
    suspend fun downloadReleaseApkToCache(downloadUrl: String, fileName: String, onProgress: (Long, Long) -> Unit = { _, _ -> }): Result<File>
    suspend fun downloadReleaseAssetToDownloads(downloadUrl: String, fileName: String, onProgress: (Long, Long) -> Unit = { _, _ -> }): Result<SavedDownloadFile>

    // User Profile, Follow & Activity
    suspend fun getUserProfile(username: String): Result<GitHubUserProfile>
    suspend fun isFollowingUser(username: String): Boolean
    suspend fun setFollowUser(username: String, follow: Boolean): Result<Unit>
    suspend fun listUserFollowers(username: String): Result<List<ExploreUserItem>>
    suspend fun listUserFollowing(username: String): Result<List<ExploreUserItem>>
    suspend fun getUserContributionHeatmap(username: String): Result<List<ContributionDay>>

    // Repo Community
    suspend fun listRepoContributors(owner: String, repo: String): Result<List<RepoContributor>>
    suspend fun listRepoStargazers(owner: String, repo: String): Result<List<ExploreUserItem>>
    suspend fun listRepoForks(owner: String, repo: String): Result<List<GitHubRepo>>

    // Gists
    suspend fun listMyGists(): Result<List<GitHubGist>>
    suspend fun getGistDetail(gistId: String): Result<GitHubGist>
    suspend fun createGist(description: String, filename: String, content: String, isPublic: Boolean): Result<GitHubGist>
    suspend fun updateGist(gistId: String, description: String, filename: String, content: String): Result<GitHubGist>
    suspend fun deleteGist(gistId: String): Result<Unit>

    // Create PR, PR Review & Labels/Assignees
    suspend fun createPullRequest(owner: String, repo: String, title: String, body: String, head: String, base: String): Result<RepoPullRequest>
    suspend fun submitPullRequestReview(owner: String, repo: String, pullNumber: Int, event: String, body: String): Result<Unit>
    suspend fun listRepoLabels(owner: String, repo: String): Result<List<String>>
    suspend fun updateIssueLabelsAndAssignees(owner: String, repo: String, number: Int, labels: List<String>, assignees: List<String>): Result<Unit>

    // Full Job Logs & Source ZIP
    suspend fun getWorkflowJobFullLog(owner: String, repo: String, jobId: Long): Result<String>
    suspend fun downloadRepoSourceZip(owner: String, repo: String, branch: String, onProgress: (Long, Long) -> Unit = { _, _ -> }): Result<SavedDownloadFile>

    // Goal 2: Compare, File History, Comment Edit/Delete/Reactions, PR State, Orgs, Collaborators, Webhooks, Discussions
    suspend fun compareCommits(owner: String, repo: String, base: String, head: String): Result<RepoCompareResult>
    suspend fun listFileCommits(owner: String, repo: String, branch: String, path: String): Result<List<RepoCommitSummary>>
    suspend fun updateIssueComment(owner: String, repo: String, commentId: Long, body: String): Result<RepoComment>
    suspend fun deleteIssueComment(owner: String, repo: String, commentId: Long): Result<Unit>
    suspend fun addIssueCommentReaction(owner: String, repo: String, commentId: Long, content: String): Result<Unit>
    suspend fun updatePullRequestState(owner: String, repo: String, pullNumber: Int, state: String): Result<RepoPullRequest>
    suspend fun listMyOrganizations(): Result<List<GitHubOrganization>>
    suspend fun listOrganizationRepos(org: String): Result<List<GitHubRepo>>
    suspend fun listCollaborators(owner: String, repo: String): Result<List<RepoCollaborator>>
    suspend fun addCollaborator(owner: String, repo: String, username: String, permission: String = "push"): Result<Unit>
    suspend fun removeCollaborator(owner: String, repo: String, username: String): Result<Unit>
    suspend fun listWebhooks(owner: String, repo: String): Result<List<RepoWebhook>>
    suspend fun createWebhook(owner: String, repo: String, url: String, events: List<String>): Result<RepoWebhook>
    suspend fun deleteWebhook(owner: String, repo: String, hookId: Long): Result<Unit>
    suspend fun listRepoDiscussions(owner: String, repo: String): Result<List<RepoDiscussion>>
    suspend fun listRepoDiscussionsPage(owner: String, repo: String, afterCursor: String? = null): Result<RepoDiscussionPage>
    suspend fun createDiscussion(repositoryId: String, categoryId: String, title: String, body: String): Result<RepoDiscussion>
    suspend fun listDiscussionComments(owner: String, repo: String, number: Int): Result<List<RepoDiscussionComment>>
    suspend fun addDiscussionComment(discussionId: String, body: String, replyToId: String? = null): Result<RepoDiscussionComment>
    suspend fun markDiscussionCommentAsAnswer(commentId: String, isAnswer: Boolean): Result<Unit>
    suspend fun setDiscussionClosed(discussionId: String, closed: Boolean): Result<Unit>

    // Personal Dashboard, Activity Feed & Branch Merge
    suspend fun searchDashboardIssues(query: String): Result<List<DashboardIssueItem>>
    suspend fun listReceivedEvents(username: String): Result<List<ActivityFeedItem>>
    suspend fun mergeBranches(owner: String, repo: String, base: String, head: String, commitMessage: String? = null): Result<String>
}
