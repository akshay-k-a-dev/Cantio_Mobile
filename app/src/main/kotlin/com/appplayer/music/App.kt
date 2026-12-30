package com.appplayer.music

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.appplayer.music.utils.BlendInviteWorker
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class App : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()

        // Init logging (WARN/ERROR in release so playback failures are diagnosable)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(object : Timber.Tree() {
                override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
                    if (priority >= android.util.Log.WARN) {
                        android.util.Log.println(priority, tag ?: "Cantio", message)
                    }
                }
            })
        }

        // Init BotGuardTokenGenerator
        com.appplayer.music.utils.potoken.BotGuardTokenGenerator.initialize(this)

        scheduleBlendInviteWorker()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L) // 100 MB cap
                    .build()
            }
            .respectCacheHeaders(false) // Cache album art even when CDN sends short max-age
            .crossfade(true)
            .build()

    private fun scheduleBlendInviteWorker() {
        val inviteWorkRequest = PeriodicWorkRequestBuilder<BlendInviteWorker>(
            15, TimeUnit.MINUTES
        ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "BlendInviteWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            inviteWorkRequest
        )
    }
}
