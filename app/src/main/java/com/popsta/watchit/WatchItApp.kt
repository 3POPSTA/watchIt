package com.popsta.watchit

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.popsta.watchit.data.cache.CacheBudget
import com.popsta.watchit.data.diagnostics.Diagnostics
import com.popsta.watchit.data.downloads.SmartDownloads
import com.popsta.watchit.data.downloads.WatchedDownloadCleaner
import com.popsta.watchit.data.notifications.EpisodeAlarm
import com.popsta.watchit.data.settings.AppDns
import com.popsta.watchit.data.settings.AppLocale
import com.popsta.watchit.data.settings.AppSettingsStore
import com.popsta.watchit.data.settings.CacheSize
import com.popsta.watchit.presentation.widget.ContinueWatchingWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import javax.inject.Inject
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath

@HiltAndroidApp
class WatchItApp : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var appDns: AppDns

    @Inject
    lateinit var appSettingsStore: AppSettingsStore

    @Inject
    lateinit var smartDownloads: SmartDownloads

    @Inject
    lateinit var watchedDownloadCleaner: WatchedDownloadCleaner

    @Inject
    lateinit var continueWatchingWidget: ContinueWatchingWidgetUpdater

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base, AppLocale.savedTag(base)))
    }

    override fun onCreate() {
        super.onCreate()
        Diagnostics.installCrashRecorder(this)
        // Daily episode check, only while the toggle is on.
        if (appSettingsStore.current.episodeNotifications &&
            !EpisodeAlarm.isScheduled(this)
        ) {
            EpisodeAlarm.schedule(this)
        }
        smartDownloads.start()
        watchedDownloadCleaner.start()
        continueWatchingWidget.start()
    }

    /**
     * Artwork goes through the app's DNS setting too, so posters load where TMDB's DNS is blocked.
     * The disk cache stays in Coil's default folder (so nothing cached earlier is lost) and is
     * sized by the Cache size setting.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val client = OkHttpClient.Builder()
            .dns(appDns)
            // All artwork is on one host, and OkHttp's default of 5 at a time filled a screen in rounds.
            .dispatcher(Dispatcher().apply { maxRequestsPerHost = 16 })
            .build()
        val directory = File(cacheDir, CacheBudget.IMAGE_DIR)
        // Hilt injects in onCreate; nothing should ask for images before that, but never crash on it.
        val wanted = (if (::appSettingsStore.isInitialized) appSettingsStore.current.cacheSize else CacheSize.STANDARD).imageBytes
        return ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(client)) }
            .diskCache {
                DiskCache.Builder()
                    .directory(directory.toOkioPath())
                    .maxSizeBytes(CacheBudget.bytesFor(directory, wanted))
                    .build()
            }
            .build()
    }
}
