package starx.app.gitdesk.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import starx.app.gitdesk.MainActivity
import starx.app.gitdesk.R
import starx.app.gitdesk.domain.model.PushStage
import starx.app.gitdesk.domain.model.PushTaskState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class GitPushForegroundService : Service() {

    @Inject
    lateinit var taskManager: PushTaskManager

    private val notificationManager by lazy {
        getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                if (!taskId.isNullOrBlank()) {
                    taskManager.cancelTask(taskId)
                }
            }
            ACTION_START -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return START_NOT_STICKY
                val initialNotification = buildNotification(
                    taskId = taskId,
                    title = "GitDesk 正在同步",
                    text = "准备推送任务…",
                    progress = 0,
                    indeterminate = true,
                    ongoing = true
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        initialNotification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, initialNotification)
                }

                taskManager.startExecution(
                    taskId = taskId,
                    onNotificationUpdate = { state -> updateNotification(state) },
                    onAllFinished = {
                        stopForeground(STOP_FOREGROUND_DETACH)
                        stopSelf()
                    }
                )
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(state: PushTaskState) {
        val title = when (state.stage) {
            PushStage.COMPLETED -> "推送成功: ${state.repoFullName}"
            PushStage.FAILED -> "推送失败: ${state.repoFullName}"
            PushStage.CANCELLED -> "已取消: ${state.repoFullName}"
            else -> "正在推送: ${state.repoFullName} (${state.branch})"
        }
        val text = when (state.stage) {
            PushStage.COMPLETED -> "Commit ${state.commitSha?.take(7) ?: ""} 已提交"
            PushStage.FAILED -> state.errorMessage ?: "发生未知错误"
            PushStage.CANCELLED -> "同步任务已取消"
            PushStage.UPLOADING_BLOBS -> "${state.stage.label}: ${state.processedCount}/${state.totalUploadCount} (${state.progressPercent}%)"
            else -> state.stage.label
        }
        val notification = buildNotification(
            taskId = state.taskId,
            title = title,
            text = text,
            progress = state.progressPercent,
            indeterminate = state.stage == PushStage.PREPARING_SHA || state.stage == PushStage.DIFFING,
            ongoing = !state.isFinished
        )
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(
        taskId: String,
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        ongoing: Boolean
    ): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openPending)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)

        if (ongoing) {
            builder.setProgress(100, progress, indeterminate)
            val cancelIntent = Intent(this, GitPushForegroundService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_TASK_ID, taskId)
            }
            val cancelPending = PendingIntent.getService(
                this,
                taskId.hashCode(),
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "取消", cancelPending)
        } else {
            builder.setProgress(0, 0, false).setAutoCancel(true)
        }
        return builder.build()
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "GitDesk 同步任务",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "显示文件上传与 GitHub 仓库同步进度"
        }
        notificationManager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "gitdesk_push_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "starx.app.gitdesk.ACTION_START_PUSH"
        const val ACTION_CANCEL = "starx.app.gitdesk.ACTION_CANCEL_PUSH"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
