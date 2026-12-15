package starx.app.gitdesk.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.widget.RemoteViews
import dagger.hilt.android.EntryPointAccessors
import starx.app.gitdesk.MainActivity
import starx.app.gitdesk.R
import starx.app.gitdesk.service.BackgroundMonitorScheduler
import starx.app.gitdesk.service.BackgroundMonitorWorker

class ContributionWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            updateAppWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_CONTRIB_WIDGET) {
            BackgroundMonitorScheduler.runOnceNow(context)
            refreshAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_CONTRIB_WIDGET = "starx.app.gitdesk.ACTION_REFRESH_CONTRIB_WIDGET"
        private const val WEEKS = 16
        private const val DAYS_PER_WEEK = 7
        private const val TOTAL_DAYS = WEEKS * DAYS_PER_WEEK

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ContributionWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { id -> updateAppWidget(context, manager, id) }
        }

        private fun updateAppWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_contribution_graph)

            val entry = runCatching {
                EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            }.getOrNull()
            val account = entry?.tokenStorage()?.getActiveAccountSync()
            val prefs = context.getSharedPreferences(BackgroundMonitorWorker.PREFS_NAME, Context.MODE_PRIVATE)
            val rawCsv = prefs.getString(BackgroundMonitorWorker.KEY_CONTRIBUTION_CSV, null)
            val counts = parseContributionCounts(rawCsv)
            val totalCommits = counts.sum()

            val title = if (account != null) "@${account.login} · 贡献图" else "GitDesk 贡献热力图"
            val summary = if (account == null) {
                "请先登录"
            } else if (totalCommits > 0) {
                "近 16 周 $totalCommits 次活跃"
            } else {
                "点击刷新同步"
            }

            views.setTextViewText(R.id.contrib_widget_title, title)
            views.setTextViewText(R.id.contrib_widget_summary, summary)
            views.setImageViewBitmap(R.id.contrib_widget_heatmap, renderHeatmapBitmap(counts))

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId + 1000,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.contrib_widget_root, openPending)

            val refreshIntent = Intent(context, ContributionWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_CONTRIB_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                widgetId + 2000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.contrib_widget_refresh, refreshPending)

            manager.updateAppWidget(widgetId, views)
        }

        internal fun parseContributionCounts(csv: String?): IntArray {
            val out = IntArray(TOTAL_DAYS)
            if (csv.isNullOrBlank()) return out
            val parts = csv.split(",")
            val offset = (TOTAL_DAYS - parts.size).coerceAtLeast(0)
            parts.takeLast(TOTAL_DAYS).forEachIndexed { idx, token ->
                out[offset + idx] = token.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
            return out
        }

        private fun renderHeatmapBitmap(counts: IntArray): Bitmap {
            val cellSize = 26f
            val gap = 6f
            val pad = 4f
            val width = (pad * 2 + WEEKS * cellSize + (WEEKS - 1) * gap).toInt()
            val height = (pad * 2 + DAYS_PER_WEEK * cellSize + (DAYS_PER_WEEK - 1) * gap).toInt()
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

            val palette = intArrayOf(
                Color.parseColor("#EBEDF0"),
                Color.parseColor("#9BE9A8"),
                Color.parseColor("#40C463"),
                Color.parseColor("#30A14E"),
                Color.parseColor("#216E39")
            )
            val rect = RectF()
            for (week in 0 until WEEKS) {
                for (day in 0 until DAYS_PER_WEEK) {
                    val idx = week * DAYS_PER_WEEK + day
                    val value = counts.getOrElse(idx) { 0 }
                    val level = when {
                        value <= 0 -> 0
                        value <= 2 -> 1
                        value <= 5 -> 2
                        value <= 10 -> 3
                        else -> 4
                    }
                    paint.color = palette[level]
                    val left = pad + week * (cellSize + gap)
                    val top = pad + day * (cellSize + gap)
                    rect.set(left, top, left + cellSize, top + cellSize)
                    canvas.drawRoundRect(rect, 5f, 5f, paint)
                }
            }
            return bitmap
        }
    }
}
