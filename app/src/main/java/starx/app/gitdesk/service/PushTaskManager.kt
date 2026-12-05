package starx.app.gitdesk.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import starx.app.gitdesk.data.local.db.TaskHistoryDao
import starx.app.gitdesk.data.local.db.TaskHistoryEntity
import starx.app.gitdesk.data.repository.GitSyncEngine
import starx.app.gitdesk.domain.model.PushRequest
import starx.app.gitdesk.domain.model.PushStage
import starx.app.gitdesk.domain.model.PushTaskState
import starx.app.gitdesk.domain.model.SyncStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val syncEngine: GitSyncEngine,
    private val taskHistoryDao: TaskHistoryDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _liveTasks = MutableStateFlow<Map<String, PushTaskState>>(emptyMap())

    val tasks: StateFlow<List<PushTaskState>> = combine(
        _liveTasks,
        taskHistoryDao.observeAll()
    ) { liveMap, dbList ->
        val merged = LinkedHashMap<String, PushTaskState>()
        for (entity in dbList) {
            merged[entity.taskId] = entity.toDomain()
        }
        for ((id, live) in liveMap) {
            merged[id] = live
        }
        merged.values.sortedByDescending { it.startedAtMs }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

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
        _liveTasks.update { it + (request.taskId to initial) }
        persistTask(initial)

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
        val task = _liveTasks.value[taskId] ?: return
        val request = task.request ?: return

        val job = scope.launch {
            try {
                val result = syncEngine.executePush(request) { stage, processed, total, percent, rateLimit, logLine ->
                    updateTask(taskId, persist = false) { current ->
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
                    _liveTasks.value[taskId]?.let(onNotificationUpdate)
                }

                result.fold(
                    onSuccess = { commitSha ->
                        updateTask(taskId, persist = true) { current ->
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
                        updateTask(taskId, persist = true) { current ->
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
                updateTask(taskId, persist = true) { current ->
                    current.copy(
                        stage = PushStage.CANCELLED,
                        logs = (current.logs + formatLog("任务已被用户取消")).takeLast(300),
                        finishedAtMs = System.currentTimeMillis()
                    )
                }
            } finally {
                activeJobs.remove(taskId)
                _liveTasks.value[taskId]?.let(onNotificationUpdate)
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
        val old = _liveTasks.value[taskId] ?: return
        val oldReq = old.request ?: return
        val newReq = oldReq.copy(taskId = UUID.randomUUID().toString())
        enqueueAndStart(newReq)
    }

    fun clearHistory() {
        scope.launch {
            taskHistoryDao.clearAll()
            _liveTasks.update { map -> map.filterValues { !it.isFinished } }
        }
    }

    private fun updateTask(taskId: String, persist: Boolean, transform: (PushTaskState) -> PushTaskState) {
        _liveTasks.update { map ->
            val current = map[taskId] ?: return@update map
            val updated = transform(current)
            if (persist) persistTask(updated)
            map + (taskId to updated)
        }
    }

    private fun persistTask(state: PushTaskState) {
        scope.launch {
            taskHistoryDao.upsert(
                TaskHistoryEntity(
                    taskId = state.taskId,
                    repoFullName = state.repoFullName,
                    branch = state.branch,
                    strategyName = state.strategy.name,
                    stageName = state.stage.name,
                    processedCount = state.processedCount,
                    totalUploadCount = state.totalUploadCount,
                    progressPercent = state.progressPercent,
                    rateLimitRemaining = state.rateLimitRemaining,
                    commitSha = state.commitSha,
                    errorMessage = state.errorMessage,
                    logsText = state.logs.joinToString("\n"),
                    startedAtMs = state.startedAtMs,
                    finishedAtMs = state.finishedAtMs
                )
            )
        }
    }

    private fun TaskHistoryEntity.toDomain(): PushTaskState {
        val strategy = runCatching { SyncStrategy.valueOf(strategyName) }.getOrDefault(SyncStrategy.MERGE_UPDATE)
        val stage = runCatching { PushStage.valueOf(stageName) }.getOrDefault(PushStage.FAILED)
        return PushTaskState(
            taskId = taskId,
            repoFullName = repoFullName,
            branch = branch,
            strategy = strategy,
            stage = stage,
            processedCount = processedCount,
            totalUploadCount = totalUploadCount,
            progressPercent = progressPercent,
            rateLimitRemaining = rateLimitRemaining,
            commitSha = commitSha,
            errorMessage = errorMessage,
            logs = if (logsText.isBlank()) emptyList() else logsText.lines(),
            startedAtMs = startedAtMs,
            finishedAtMs = finishedAtMs,
            request = null
        )
    }

    private fun formatLog(message: String): String {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        return "[$ts] $message"
    }
}
