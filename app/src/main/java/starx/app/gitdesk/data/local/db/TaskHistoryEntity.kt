package starx.app.gitdesk.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_history")
data class TaskHistoryEntity(
    @PrimaryKey val taskId: String,
    val repoFullName: String,
    val branch: String,
    val strategyName: String,
    val stageName: String,
    val processedCount: Int,
    val totalUploadCount: Int,
    val progressPercent: Int,
    val rateLimitRemaining: String?,
    val commitSha: String?,
    val errorMessage: String?,
    val logsText: String,
    val startedAtMs: Long,
    val finishedAtMs: Long?
)
