package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IssueLabelDto(
    val name: String,
    val color: String = "888888"
)

@Serializable
data class IssueDto(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String? = null,
    val state: String,
    val user: RepoOwnerDto,
    val comments: Int = 0,
    val labels: List<IssueLabelDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("pull_request") val pullRequestRef: kotlinx.serialization.json.JsonElement? = null
)

@Serializable
data class IssueCommentDto(
    val id: Long,
    val body: String,
    val user: RepoOwnerDto,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreateIssueRequestDto(
    val title: String,
    val body: String? = null
)

@Serializable
data class UpdateIssueRequestDto(
    val state: String? = null,
    val title: String? = null,
    val body: String? = null,
    val labels: List<String>? = null,
    val assignees: List<String>? = null
)

@Serializable
data class CreatePullRequestDto(
    val title: String,
    val body: String? = null,
    val head: String,
    val base: String
)

@Serializable
data class CreatePullRequestReviewDto(
    val body: String = "",
    val event: String // APPROVE, REQUEST_CHANGES, COMMENT
)

@Serializable
data class PullRequestReviewCommentDto(
    val id: Long,
    val path: String = "",
    val line: Int? = null,
    @SerialName("original_line") val originalLine: Int? = null,
    val body: String = "",
    val user: RepoOwnerDto? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreatePullRequestReviewCommentDto(
    val body: String,
    @SerialName("commit_id") val commitId: String,
    val path: String,
    val line: Int,
    val side: String = "RIGHT"
)

@Serializable
data class CommitActivityWeekDto(
    val total: Int = 0,
    val week: Long = 0L
)

@Serializable
data class CreateCommentRequestDto(
    val body: String
)

@Serializable
data class PullRequestDto(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String? = null,
    val state: String,
    val user: RepoOwnerDto,
    val head: PrBranchRefDto,
    val base: PrBranchRefDto,
    val merged: Boolean = false,
    val draft: Boolean = false,
    val mergeable: Boolean? = null,
    @SerialName("mergeable_state") val mergeableState: String? = null,
    val rebaseable: Boolean? = null,
    val additions: Int = 0,
    val deletions: Int = 0,
    @SerialName("changed_files") val changedFiles: Int = 0,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class PrBranchRefDto(
    val ref: String,
    val sha: String = ""
)

@Serializable
data class MergePullRequestDto(
    @SerialName("commit_title") val commitTitle: String? = null,
    @SerialName("merge_method") val mergeMethod: String = "merge"
)

@Serializable
data class RepoChangedFileDto(
    val filename: String,
    val status: String, // added, modified, removed, renamed
    val additions: Int = 0,
    val deletions: Int = 0,
    val patch: String? = null
)

@Serializable
data class RepoCommitDetailResponseDto(
    val sha: String,
    val commit: CommitInnerDto,
    val stats: CommitStatsDto? = null,
    val files: List<RepoChangedFileDto> = emptyList()
)

@Serializable
data class CommitStatsDto(
    val total: Int = 0,
    val additions: Int = 0,
    val deletions: Int = 0
)

@Serializable
data class WorkflowsResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val workflows: List<WorkflowDto> = emptyList()
)

@Serializable
data class WorkflowDto(
    val id: Long,
    val name: String,
    val path: String,
    val state: String
)

@Serializable
data class WorkflowRunsResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRunDto> = emptyList()
)

@Serializable
data class WorkflowRunDto(
    val id: Long,
    val name: String? = null,
    @SerialName("display_title") val displayTitle: String? = null,
    @SerialName("run_number") val runNumber: Int = 0,
    val event: String = "",
    val status: String = "",
    val conclusion: String? = null,
    @SerialName("head_branch") val headBranch: String? = null,
    val actor: RepoOwnerDto? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class WorkflowJobsResponseDto(
    val jobs: List<WorkflowJobDto> = emptyList()
)

@Serializable
data class WorkflowJobDto(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String? = null,
    val steps: List<WorkflowStepDto> = emptyList()
)

@Serializable
data class WorkflowStepDto(
    val name: String,
    val status: String,
    val conclusion: String? = null,
    val number: Int
)

@Serializable
data class CheckAnnotationDto(
    val path: String = "",
    @SerialName("start_line") val startLine: Int = 0,
    @SerialName("annotation_level") val annotationLevel: String = "",
    val message: String = "",
    val title: String? = null
)

@Serializable
data class DispatchWorkflowRequestDto(
    val ref: String,
    val inputs: Map<String, String>? = null
)

@Serializable
data class ReleaseDto(
    val id: Long,
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    val assets: List<ReleaseAssetDto> = emptyList()
)

@Serializable
data class ReleaseAssetDto(
    val id: Long,
    val name: String,
    val size: Long,
    @SerialName("download_count") val downloadCount: Int = 0,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

@Serializable
data class UpsertReleaseRequestDto(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false
)

@Serializable
data class WorkflowArtifactsResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val artifacts: List<WorkflowArtifactDto> = emptyList()
)

@Serializable
data class WorkflowArtifactDto(
    val id: Long,
    val name: String,
    @SerialName("size_in_bytes") val sizeInBytes: Long = 0L,
    @SerialName("archive_download_url") val archiveDownloadUrl: String = "",
    val expired: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CheckRunsResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    @SerialName("check_runs") val checkRuns: List<CheckRunItemDto> = emptyList()
)

@Serializable
data class CheckRunItemDto(
    val id: Long,
    val name: String = "",
    val status: String = "queued",
    val conclusion: String? = null,
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class DependabotAlertDto(
    val number: Int,
    val state: String = "open",
    val dependency: DependabotDependencyDto? = null,
    @SerialName("security_advisory") val securityAdvisory: DependabotAdvisoryDto? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class DependabotDependencyDto(
    @SerialName("package") val pkg: DependabotPackageDto? = null,
    @SerialName("manifest_path") val manifestPath: String = ""
)

@Serializable
data class DependabotPackageDto(
    val ecosystem: String = "",
    val name: String = ""
)

@Serializable
data class DependabotAdvisoryDto(
    val severity: String = "medium",
    val summary: String = "",
    @SerialName("cve_id") val cveId: String? = null,
    @SerialName("ghsa_id") val ghsaId: String = ""
)
