package starx.app.gitdesk

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp
import starx.app.gitdesk.data.local.DownloadHistoryStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.service.BackgroundMonitorScheduler
import java.io.File
import javax.inject.Inject

@HiltAndroidApp
class GitDeskApplication : Application(), ImageLoaderFactory {
    @Inject
    lateinit var uiPreferencesStorage: UiPreferencesStorage

    @Inject
    lateinit var downloadHistoryStorage: DownloadHistoryStorage

    override fun onCreate() {
        super.onCreate()
        // Touch downloadHistoryStorage so DownloadHistoryBridge is attached at startup
        downloadHistoryStorage.records
        val cfg = uiPreferencesStorage.getConfigSync()
        BackgroundMonitorScheduler.syncSchedule(
            context = this,
            enabled = cfg.enableBackgroundNotifications,
            intervalMinutes = cfg.backgroundCheckIntervalMinutes
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
