package starx.app.gitdesk

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import starx.app.gitdesk.data.local.DownloadHistoryStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.service.BackgroundMonitorScheduler
import javax.inject.Inject

@HiltAndroidApp
class GitDeskApplication : Application() {
    @Inject
    lateinit var uiPreferencesStorage: UiPreferencesStorage

    override fun onCreate() {
        super.onCreate()
        val cfg = uiPreferencesStorage.getConfigSync()
        BackgroundMonitorScheduler.syncSchedule(
            context = this,
            enabled = cfg.enableBackgroundNotifications,
            intervalMinutes = cfg.backgroundCheckIntervalMinutes
        )
    }
}
