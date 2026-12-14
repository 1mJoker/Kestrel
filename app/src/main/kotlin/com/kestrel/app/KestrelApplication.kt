// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app

import android.content.ComponentCallbacks2
import android.os.Process
import coil3.SingletonImageLoader
import com.lagradost.cloudstream3.CloudStreamApp
import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.core.designsystem.TvDisplayPerformanceController
import com.kestrel.core.perf.BackgroundThreadPriority
import com.kestrel.domain.repository.ExtensionRepository
import com.kestrel.domain.repository.MangaRepository
import com.kestrel.domain.repository.SmartNotificationRepository
import com.kestrel.feature.manga.translate.NovelTranslateRuntime
import com.kestrel.feature.manga.translate.MangaTranslateRuntime
import com.kestrel.feature.manga.translate.MangaTranslatePrefs
import com.kestrel.feature.manga.translate.LocalGgufRuntime
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import uy.kohesive.injekt.InjektRegistry
import javax.inject.Inject

@HiltAndroidApp
class KestrelApplication : HikariApp() {

    @Inject
    lateinit var okHttpClient: Lazy<OkHttpClient>

    @Inject
    lateinit var extensionRepository: Lazy<ExtensionRepository>

    @Inject
    lateinit var mangaRepository: Lazy<MangaRepository>

    @Inject
    lateinit var smartNotificationRepository: Lazy<SmartNotificationRepository>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        HikariApp.instance = this
        CloudStreamApp.bindContextOnly(this)

        KestrelImageLoading.install(this) { okHttpClient.get() }
        BackgroundThreadPriority.install(this)

        // PERF: Keep Application.onCreate() near-zero (<12 ms) so the first frame renders at
        // 60–120+ FPS immediately, deferring disk/SQLite/runtime warmup off the main thread.
        appScope.launch {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            MangaTranslatePrefs.configure(this@KestrelApplication)
            MangaTranslateRuntime.configure(this@KestrelApplication)
            NovelTranslateRuntime.configure(this@KestrelApplication)
            LocalGgufRuntime.configure(this@KestrelApplication)

            val client = okHttpClient.get()
            CloudStreamApp.init(this@KestrelApplication)
            Http.init(this@KestrelApplication, client)
            InjektRegistry.ensureInitialized(this@KestrelApplication, client)

            // Wait for cold-start UI & first Home catalog frames to settle before background repo seeding.
            // Installed manga/novel extensions are loaded lazily on demand when the user opens Reader.
            delay(3_200L)
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_LOWEST) }
            runCatching { extensionRepository.get().ensureDefaultRepositoriesSeeded() }

            delay(1_800L)
            runCatching {
                mangaRepository.get().ensureDefaultMangaRepositoriesSeeded()
            }

            delay(3_000L)
            runCatching { smartNotificationRepository.get().scheduleDailySync() }
            delay(1_500L)
            runCatching { smartNotificationRepository.get().runAutoCheckIfDue() }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Hikari TV memory discipline: trim poster memory cache before Android TV kills the app.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW &&
            TvDisplayPerformanceController.isLowRamTv(this)
        ) {
            runCatching { SingletonImageLoader.get(this).memoryCache?.clear() }
        }
    }
}
