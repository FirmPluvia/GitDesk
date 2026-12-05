package starx.app.gitdesk.domain.model

enum class SyncStrategy(val label: String, val description: String) {
    MERGE_UPDATE("增量覆盖", "仅上传新增或 SHA-1 变更的文件，保留远程其他文件"),
    MIRROR_SYNC("完全镜像同步", "上传变更文件并删除远程多余文件，使目标分支与本地完全一致"),
    SUBDIRECTORY("子目录推送", "将本地内容推送到远程仓库指定的子路径下")
}

enum class DiffChangeType(val label: String) {
    ADD("新增"),
    MODIFY("修改"),
    DELETE("删除"),
    UNCHANGED("未变更")
}

data class DiffFileItem(
    val remotePath: String,
    val localAbsolutePath: String?,
    val sizeBytes: Long,
    val localSha: String?,
    val remoteSha: String?,
    val changeType: DiffChangeType
)

data class PushDiffSummary(
    val owner: String,
    val repoName: String,
    val targetBranch: String,
    val createNewBranch: Boolean,
    val baseBranch: String,
    val strategy: SyncStrategy,
    val subdirectoryPrefix: String,
    val isEmptyRepo: Boolean,
    val baseCommitSha: String?,
    val baseTreeSha: String?,
    val items: List<DiffFileItem>,
    val remoteKeepEntries: List<RemoteTreeBlob>
) {
    val addedCount: Int get() = items.count { it.changeType == DiffChangeType.ADD }
    val modifiedCount: Int get() = items.count { it.changeType == DiffChangeType.MODIFY }
    val deletedCount: Int get() = items.count { it.changeType == DiffChangeType.DELETE }
    val unchangedCount: Int get() = items.count { it.changeType == DiffChangeType.UNCHANGED }
    val uploadItems: List<DiffFileItem>
        get() = items.filter { it.changeType == DiffChangeType.ADD || it.changeType == DiffChangeType.MODIFY }
    val totalUploadBytes: Long get() = uploadItems.sumOf { it.sizeBytes }
}

data class RemoteTreeBlob(
    val path: String,
    val sha: String,
    val mode: String = "100644"
)

enum class PushStage(val label: String) {
    QUEUED("排队中"),
    PREPARING_SHA("计算本地 SHA-1"),
    DIFFING("比对远程文件树"),
    UPLOADING_BLOBS("并发上传 Blob"),
    CREATING_TREE("生成 Git Tree"),
    CREATING_COMMIT("生成原子 Commit"),
    UPDATING_REF("更新分支引用"),
    COMPLETED("推送完成"),
    FAILED("推送失败"),
    CANCELLED("已取消")
}

data class PushRequest(
    val taskId: String,
    val owner: String,
    val repoName: String,
    val targetBranch: String,
    val baseBranch: String,
    val createNewBranch: Boolean,
    val strategy: SyncStrategy,
    val subdirectoryPrefix: String,
    val commitMessage: String,
    val workspace: PreparedWorkspace
)

data class PushTaskState(
    val taskId: String,
    val repoFullName: String,
    val branch: String,
    val strategy: SyncStrategy,
    val stage: PushStage = PushStage.QUEUED,
    val processedCount: Int = 0,
    val totalUploadCount: Int = 0,
    val progressPercent: Int = 0,
    val rateLimitRemaining: String? = null,
    val commitSha: String? = null,
    val errorMessage: String? = null,
    val logs: List<String> = emptyList(),
    val startedAtMs: Long = System.currentTimeMillis(),
    val finishedAtMs: Long? = null,
    val request: PushRequest? = null
) {
    val isFinished: Boolean
        get() = stage == PushStage.COMPLETED || stage == PushStage.FAILED || stage == PushStage.CANCELLED
}
