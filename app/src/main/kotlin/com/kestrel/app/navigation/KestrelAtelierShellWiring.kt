// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.AtelierConfigurableNavBar
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.AtelierDockTabId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.feature.settings.atelier.KestrelAtelierHubScreen

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Synchronizes Android system status & navigation bar visibility whenever
 * Canvas & Dock Workbench -> Immersive Mode is toggled.
 */
@Composable
fun AtelierImmersiveModeEffect() {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val immersive = atelier.canvasDock.immersiveMode
    val view = LocalView.current

    DisposableEffect(view, immersive) {
        val window = view.context.findHostActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            if (immersive) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (immersive) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

/**
 * Drop-in Kestrel Root Shell wrapper that connects:
 * 1. KestrelAtelierStore initialization & NetShield OkHttp sync
 * 2. Provided Sky Backdrop Wallpaper (R.drawable.kestrel_sky_backdrop) + Liquid Glass + Grain + OLED
 * 3. Dynamic Navigation Dock with optional Extensions, IPTV, and Music tabs (ALL THREE HIDDEN BY DEFAULT)
 * 4. Direct mounting of Kestrel's EXISTING Profile IPTV screen, EXISTING Profile Music screen
 *    (AuraMusicScreen), and EXISTING Extensions Hub (AuraSettingsRoute.EXTENSIONS_HUB) — zero duplicates
 * 5. KestrelAtelierHubScreen receiving live active provider catalogRows for Poster Showcase Tuner
 */
@Composable
fun KestrelAtelierShellHost(
    settings: AnisuUiRedesignSettings,
    activeProviderCatalogRows: List<CatalogRow>,
    downloadManager: HighSpeedDownloadManager?,
    profileDisplayName: String,
    profileAvatarUrl: String?,
    animeCount: Int,
    mangaCount: Int,
    novelCount: Int,
    hideBottomNavBar: Boolean = false,
    homeTabContent: @Composable () -> Unit,
    searchTabContent: @Composable () -> Unit,
    readerTabContent: @Composable () -> Unit,
    scheduleTabContent: @Composable () -> Unit,
    profileTabContent: @Composable (onOpenAtelierSettings: () -> Unit) -> Unit,
    /** Pass Kestrel's existing Extensions Hub composable (e.g. AnisuSettingsHubScreen(initialRoute = EXTENSIONS_HUB)) */
    existingExtensionsTabContent: @Composable () -> Unit,
    /** Pass Kestrel's existing Profile IPTV screen (IptvScreen) directly — no duplicate IPTV stack */
    existingProfileIptvTabContent: @Composable () -> Unit,
    /** Pass Kestrel's existing Profile Music screen (AuraMusicScreen) directly — no duplicate Music stack */
    existingProfileMusicTabContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        KestrelAtelierStore.initialize(context)
    }

    AtelierImmersiveModeEffect()

    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val visibleTabs = atelier.canvasDock.visibleTabs

    var selectedTab by rememberSaveable { mutableStateOf(AtelierDockTabId.HOME) }
    var showingAtelierSettings by rememberSaveable { mutableStateOf(false) }

    // If the user disables the currently active optional tab (Extensions, IPTV, or Music),
    // smoothly fall back to Home so the shell never lands on an orphaned route.
    LaunchedEffect(visibleTabs, selectedTab) {
        if (selectedTab !in visibleTabs) {
            selectedTab = AtelierDockTabId.HOME
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Full-screen Sky Backdrop + Retain Original Wallpaper Color + Liquid Glass + Grain + OLED
        AtelierBackdropLayer(
            settings = settings,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: Active Tab or Full-Screen Kestrel Atelier Settings Hub
        if (showingAtelierSettings) {
            KestrelAtelierHubScreen(
                settings = settings,
                catalogRows = activeProviderCatalogRows,
                downloadManager = downloadManager,
                profileDisplayName = profileDisplayName,
                profileAvatarUrl = profileAvatarUrl,
                animeCount = animeCount,
                mangaCount = mangaCount,
                novelCount = novelCount,
                onOpenExtensionsHub = {
                    showingAtelierSettings = false
                    if (AtelierDockTabId.EXTENSIONS in visibleTabs) {
                        selectedTab = AtelierDockTabId.EXTENSIONS
                    } else {
                        KestrelAtelierStore.setTabEnabled(AtelierDockTabId.EXTENSIONS, true)
                        selectedTab = AtelierDockTabId.EXTENSIONS
                    }
                },
                onBack = { showingAtelierSettings = false },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    AtelierDockTabId.HOME -> homeTabContent()
                    AtelierDockTabId.SEARCH -> searchTabContent()
                    AtelierDockTabId.READER -> readerTabContent()
                    AtelierDockTabId.SCHEDULE -> scheduleTabContent()
                    AtelierDockTabId.PROFILE -> profileTabContent { showingAtelierSettings = true }
                    // Optional tabs — hidden by default until enabled in Canvas & Dock Workbench
                    AtelierDockTabId.EXTENSIONS -> existingExtensionsTabContent()
                    AtelierDockTabId.IPTV -> existingProfileIptvTabContent()
                    AtelierDockTabId.MUSIC -> existingProfileMusicTabContent()
                }
            }

            // Layer 3: Configurable Floating Glass / Dynamic Pill Navigation Dock
            AtelierConfigurableNavBar(
                selectedTab = selectedTab,
                onSelectTab = { nextTab -> selectedTab = nextTab },
                settings = settings,
                hidden = hideBottomNavBar,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
