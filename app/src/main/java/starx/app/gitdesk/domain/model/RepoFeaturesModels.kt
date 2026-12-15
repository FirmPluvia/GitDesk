package starx.app.gitdesk.domain.model

data class RepoIssue(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String,
    val state: String,
    val authorLogin: String,
    val commentsCount: Int,
    val labels: List<String> = emptyList(),
    val createdAt: String,
    val updatedAt: String = ""
)

data class RepoComment(
    val id: Long,
    val body: String,
    val authorLogin: String,
    val createdAt: String
)

data class RepoPullRequest(
    val id: Long,
    val number: Int,
    val title: String,
    val body: String,
    val state: String,
    val authorLogin: String,
    val headBranch: String,
    val headSha: String = "",
    val baseBranch: String,
    val isMerged: Boolean,
    val isDraft: Boolean = false,
    val mergeable: Boolean? = null,
    val mergeableState: String = "",
    val rebaseable: Boolean? = null,
    val additions: Int,
    val deletions: Int,
    val changedFiles: Int,
    val createdAt: String
)

data class RepoChangedFile(
    val filename: String,
    val status: String,
    val additions: Int,
    val deletions: Int,
    val patch: String?
)

data class RepoCommitDetail(
    val sha: String,
    val message: String,
    val authorName: String,
    val date: String,
    val additions: Int,
    val deletions: Int,
    val files: List<RepoChangedFile>
)

data class RepoWorkflow(
    val id: Long,
    val name: String,
    val path: String,
    val state: String
)

data class RepoWorkflowRun(
    val id: Long,
    val title: String,
    val runNumber: Int,
    val event: String,
    val status: String,
    val conclusion: String?,
    val branch: String,
    val actorLogin: String,
    val createdAt: String,
    val htmlUrl: String
)

data class RepoWorkflowJob(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val steps: List<RepoWorkflowStep>,
    val annotations: List<RepoCheckAnnotation> = emptyList(),
    val errorLogExcerpt: String? = null
)

data class RepoCheckAnnotation(
    val path: String,
    val startLine: Int,
    val level: String,
    val message: String
)

data class RepoWorkflowStep(
    val number: Int,
    val name: String,
    val status: String,
    val conclusion: String?
)

data class RepoRelease(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val isPrerelease: Boolean,
    val createdAt: String,
    val assets: List<RepoReleaseAsset>
)

data class RepoReleaseAsset(
    val id: Long,
    val name: String,
    val sizeBytes: Long,
    val downloadCount: Int,
    val downloadUrl: String
)

data class RepoWorkflowArtifact(
    val id: Long,
    val name: String,
    val sizeBytes: Long,
    val archiveDownloadUrl: String,
    val expired: Boolean,
    val createdAt: String
)

data class PrReviewInlineComment(
    val id: Long,
    val path: String,
    val line: Int,
    val authorLogin: String,
    val body: String,
    val createdAt: String
)

data class RepoLanguageStat(
    val name: String,
    val bytes: Long,
    val percentage: Float
)

data class RepoWeeklyCommitStat(
    val weekEpochSec: Long,
    val total: Int
)

data class PrCheckRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val htmlUrl: String = ""
)

data class RepoDependabotAlert(
    val number: Int,
    val state: String,
    val severity: String,
    val packageName: String,
    val ecosystem: String,
    val manifestPath: String,
    val summary: String,
    val cveId: String?,
    val ghsaId: String,
    val htmlUrl: String,
    val createdAt: String
)
