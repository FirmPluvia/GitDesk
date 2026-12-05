package com.gitdrop.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.gitdrop.app.data.repository.GitSyncEngine
import com.gitdrop.app.domain.model.PushRequest
import com.gitdrop.app.domain.model.PushStage
import com.gitdrop.app.domain.model.PushTaskState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushTaskManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncEngine: GitSyncEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _tasks = MutableStateFlow<List<PushTaskState>>(emptyList())
    val tasks: StateFlow<List<PushTaskState>> = _tasks.asStateFlow()

    fun enqueueAndStart(request: PushRequest): String {
        val initial = PushTaskState(
            taskId = request.taskId,
            repoFullName = "${request.owner}/${request.repoName}",
            branch = request.targetBranch,
            strategy = request.strategy,
            stage = PushStage.QUEUED,
            logs = listOf(formatLog("任务已创建: ${request.owner}/${request.repoName} -> ${request.targetBranch}")),
            request = request
        )
        _tasks.update { listOf(initial) + it }

        val intent = Intent(context, GitPushForegroundService::class.java).apply {
            action = GitPushForegroundService.ACTION_START
            putExtra(GitPushForegroundService.EXTRA_TASK_ID, request.taskId)
        }
        ContextCompat.startForegroundService(context, intent)
        return request.taskId
    }

    fun startExecution(
        taskId: String,
        onNotificationUpdate: (PushTaskState) -> Unit,
        onAllFinished: () -> Unit
    ) {
        val task = _tasks.value.firstOrNull { it.taskId == taskId } ?: return
        val request = task.request ?: return

        val job = scope.launch {
            try {
                val result = syncEngine.executePush(request) { stage, processed, total, percent, rateLimit, logLine ->
                    updateTask(taskId) { current ->
                        val nextLogs = if (logLine != null) {
                            (current.logs + formatLog(logLine)).takeLast(300)
                        } else current.logs
                        current.copy(
                            stage = stage,
                            processedCount = processed,
                            totalUploadCount = total,
                            progressPercent = percent,
                            rateLimitRemaining = rateLimit ?: current.rateLimitRemaining,
                            logs = nextLogs
                        )
                    }
                    _tasks.value.firstOrNull { it.taskId == taskId }?.let(onNotificationUpdate)
                }

                result.fold(
                    onSuccess = { commitSha ->
                        updateTask(taskId) { current ->
                            current.copy(
                                stage = PushStage.COMPLETED,
                                progressPercent = 100,
                                commitSha = commitSha,
                                finishedAtMs = System.currentTimeMillis()
                            )
                        }
                        runCatching { File(request.workspace.stagingDirPath).deleteRecursively() }
                    },
                    onFailure = { err ->
                        if (err is CancellationException) throw err
                        updateTask(taskId) { current ->
                            current.copy(
                                stage = PushStage.FAILED,
                                errorMessage = err.message ?: "推送失败",
                                logs = (current.logs + formatLog("错误: ${err.message}")).takeLast(300),
                                finishedAtMs = System.currentTimeMillis()
                            )
                        }
                    }
                )
            } catch (ce: CancellationException) {
                updateTask(taskId) { current ->
                    current.copy(
                        stage = PushStage.CANCELLED,
                        logs = (current.logs + formatLog("任务已被用户取消")).takeLast(300),
                        finishedAtMs = System.currentTimeMillis()
                    )
                }
            } finally {
                activeJobs.remove(taskId)
                _tasks.value.firstOrNull { it.taskId == taskId }?.let(onNotificationUpdate)
                if (activeJobs.isEmpty()) {
                    onAllFinished()
                }
            }
        }
        activeJobs[taskId] = job
    }

    fun cancelTask(taskId: String) {
        activeJobs[taskId]?.cancel()
    }

    fun retryTask(taskId: String) {
        val old = _tasks.value.firstOrNull { it.taskId == taskId } ?: return
        val oldReq = old.request ?: return
        val newReq = oldReq.copy(taskId = UUID.randomUUID().toString())
        enqueueAndStart(newReq)
    }

    private fun updateTask(taskId: String, transform: (PushTaskState) -> PushTaskState) {
        _tasks.update { list ->
            list.map { if (it.taskId == taskId) transform(it) else it }
        }
    }

    private fun formatLog(message: String): String {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        return "[$ts] $message"
    }
}
