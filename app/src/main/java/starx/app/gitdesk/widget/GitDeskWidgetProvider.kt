package starx.app.gitdesk.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import starx.app.gitdesk.MainActivity
import starx.app.gitdesk.R
import starx.app.gitdesk.data.local.IncomingIntentBus
import starx.app.gitdesk.data.local.OfflineCacheStorage
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.domain.model.BottomTabId
import starx.app.gitdesk.service.BackgroundMonitorScheduler
import starx.app.gitdesk.service.BackgroundMonitorWorker

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun tokenStorage(): TokenStorage
    fun offlineCacheStorage(): OfflineCacheStorage
}

class GitDeskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            updateAppWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            BackgroundMonitorScheduler.runOnceNow(context)
            refreshAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "starx.app.gitdesk.ACTION_REFRESH_WIDGET"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, GitDeskWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { id -> updateAppWidget(context, manager, id) }
        }

        private fun updateAppWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_gitdesk)

            val entry = runCatching {
                EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            }.getOrNull()
            val account = entry?.tokenStorage()?.getActiveAccountSync()
            val cachedReposCount = account?.let { entry?.offlineCacheStorage()?.loadRepos("my_${it.id}")?.size } ?: 0
            val prefs = context.getSharedPreferences(BackgroundMonitorWorker.PREFS_NAME, Context.MODE_PRIVATE)
            val unreadCount = prefs.getInt(BackgroundMonitorWorker.KEY_UNREAD_COUNT, 0)
            val latestActionStatus = prefs.getString(BackgroundMonitorWorker.KEY_LATEST_ACTION_STATUS, null)

            views.setTextViewText(
                R.id.widget_title,
                account?.let { "GitDesk • @${it.login}" } ?: "GitDesk • 访客模式"
            )
            views.setTextViewText(
                R.id.widget_stats,
                "缓存仓库 $cachedReposCount 个 • 未读通知 $unreadCount 条"
            )
            views.setTextViewText(
                R.id.widget_actions_status,
                latestActionStatus?.let { "Actions: $it" } ?: "Actions: 点击刷新同步最近构建状态"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                1001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val exploreIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(IncomingIntentBus.EXTRA_OPEN_TAB, BottomTabId.EXPLORE.name)
            }
            val explorePending = PendingIntent.getActivity(
                context,
                1004,
                exploreIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_explore_btn, explorePending)

            val pushIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(IncomingIntentBus.EXTRA_OPEN_TAB, BottomTabId.PUSH.name)
            }
            val pushPending = PendingIntent.getActivity(
                context,
                1003,
                pushIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_push_btn, pushPending)

            val refreshIntent = Intent(context, GitDeskWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
