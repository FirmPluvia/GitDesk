package starx.app.gitdesk.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import starx.app.gitdesk.MainActivity
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.widget.ContributionWidgetProvider
import starx.app.gitdesk.widget.GitDeskWidgetProvider
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackgroundMonitorEntryPoint {
    fun gitHubRepository(): GitHubRepository
    fun tokenStorage(): TokenStorage
    fun uiPreferencesStorage(): UiPreferencesStorage
}

class BackgroundMonitorWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            BackgroundMonitorEntryPoint::class.java
        )
        val tokenStorage = entryPoint.tokenStorage()
        if (tokenStorage.getActiveAccountSync() == null) {
            return Result.success()
        }

        val repo = entryPoint.gitHubRepository()
        val uiCfg = entryPoint.uiPreferencesStorage().getConfigSync()
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. Check unread GitHub notifications
        val notifications = repo.listNotifications(includeRead = false).getOrNull()
        if (notifications != null) {
            prefs.edit().putInt(KEY_UNREAD_COUNT, notifications.size).apply()
            val latest = notifications.firstOrNull()
            val lastNotifiedId = prefs.getString(KEY_LAST_NOTIF_ID, null)
            if (latest != null && latest.id != lastNotifiedId) {
                prefs.edit().putString(KEY_LAST_NOTIF_ID, latest.id).apply()
                if (uiCfg.notifyUnreadInbox) {
                    postNotification(
                        id = 3101,
                        title = "GitHub 新通知 (${notifications.size} 条未读)",
                        body = "${latest.repo.fullName}: ${latest.subjectTitle}",
                        targetUrl = "https://github.com/${latest.repo.fullName}"
                    )
                }
            }
        }

        // 2. Check latest workflow run on most recently updated repo
        val repos = repo.listRepositories(page = 1, perPage = 3).getOrNull()
        if (repos != null) {
            val topRepo = repos.firstOrNull()
            if (topRepo != null) {
                val runs = repo.listWorkflowRuns(topRepo.ownerLogin, topRepo.name).getOrNull()
                val latestCompleted = runs?.firstOrNull { it.status == "completed" }
                if (latestCompleted != null) {
                    val lastRunKey = "${topRepo.fullName}#${latestCompleted.id}"
                    val prevRunKey = prefs.getString(KEY_LAST_RUN_KEY, null)
                    if (prevRunKey != null && prevRunKey != lastRunKey) {
                        val isFailure = latestCompleted.conclusion != "success"
                        if (!uiCfg.notifyActionsOnlyFailures || isFailure) {
                            val statusText = if (latestCompleted.conclusion == "success") "构建成功" else "构建状态: ${latestCompleted.conclusion ?: "完成"}"
                            postNotification(
                                id = 3102,
                                title = "${topRepo.name} Actions $statusText",
                                body = "#${latestCompleted.runNumber} ${latestCompleted.title}",
                                targetUrl = "https://github.com/${topRepo.fullName}/actions/runs/${latestCompleted.id}"
                            )
                        }
                    }
                    val badge = when (latestCompleted.conclusion) {
                        "success" -> "✅"
                        "failure" -> "❌"
                        else -> "⚠️"
                    }
                    val runSummary = "$badge ${topRepo.name} #${latestCompleted.runNumber} · ${latestCompleted.title}"
                    prefs.edit()
                        .putString(KEY_LAST_RUN_KEY, lastRunKey)
                        .putString(KEY_LATEST_ACTION_STATUS, runSummary)
                        .apply()
                }
            }
        }

        // 3. Aggregate 16-week contribution heatmap from top active repositories
        if (!repos.isNullOrEmpty()) {
            val daily = IntArray(16 * 7)
            repos.take(3).forEach { r ->
                val weeks = repo.getRepoCommitActivity(r.ownerLogin, r.name).getOrNull().orEmpty().takeLast(16)
                val offsetWeeks = (16 - weeks.size).coerceAtLeast(0)
                weeks.forEachIndexed { wIdx, weekStat ->
                    val weekTotal = weekStat.total.coerceAtLeast(0)
                    if (weekTotal > 0) {
                        val base = (offsetWeeks + wIdx) * 7
                        val perDay = (weekTotal / 7)
                        val rem = weekTotal % 7
                        for (d in 0 until 7) {
                            daily[base + d] += perDay + if (d < rem) 1 else 0
                        }
                    }
                }
            }
            if (daily.any { it > 0 }) {
                prefs.edit().putString(KEY_CONTRIBUTION_CSV, daily.joinToString(",")).apply()
            }
        }

        GitDeskWidgetProvider.refreshAllWidgets(appContext)
        ContributionWidgetProvider.refreshAllWidgets(appContext)
        return Result.success()
    }

    private fun postNotification(id: Int, title: String, body: String, targetUrl: String? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "GitHub 动态与构建提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)
        }
        val tapIntent = if (!targetUrl.isNullOrBlank()) {
            Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl), appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        } else {
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            id,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        nm.notify(id, notif)
    }

    companion object {
        const val PREFS_NAME = "gitdesk_bg_monitor"
        const val KEY_UNREAD_COUNT = "unread_count"
        const val KEY_LATEST_ACTION_STATUS = "latest_action_status"
        const val KEY_CONTRIBUTION_CSV = "contribution_16w_csv"
        private const val KEY_LAST_NOTIF_ID = "last_notif_id"
        private const val KEY_LAST_RUN_KEY = "last_run_key"
        private const val CHANNEL_ID = "gitdesk_bg_monitor"
    }
}

object BackgroundMonitorScheduler {
    private const val WORK_NAME = "gitdesk_periodic_monitor"

    fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<BackgroundMonitorWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun runOnceNow(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<BackgroundMonitorWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }
}
