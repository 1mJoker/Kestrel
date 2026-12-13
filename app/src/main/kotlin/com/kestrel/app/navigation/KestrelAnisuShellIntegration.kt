// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.kestrel.core.designsystem.AnisuFloatingGlassNavBar
import com.kestrel.core.designsystem.DefaultAnisuNavTabs
import com.kestrel.core.designsystem.rememberAnisuNavScrollState
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.ScheduleAiringItem
import com.kestrel.domain.model.SearchContentCategory
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.feature.home.AnisuHomeScreen
import com.kestrel.feature.schedule.AnisuScheduleScreen
import com.kestrel.feature.search.AnisuSearchScreen
import com.kestrel.feature.search.SearchUiState
import com.kestrel.feature.settings.AnisuSettingsHubScreen

/**
 * Drop-in Shell Host activated when `customize.uiLayoutMode == UiLayoutMode.ANISU_GLASS`.
 *
 * Key integration contract with existing Kestrel codebase:
 * 1. Add `ANISU_GLASS("Anisu Glass", "Floating glass sliding nav bar, Schedule tab & White-Yellow Streaming details")`
 *    to `enum class UiLayoutMode` in `AppCustomizeModels.kt`.
 * 2. Add `val anisuRedesign: AnisuUiRedesignSettings = AnisuUiRedesignSettings()`
 *    to `data class AppCustomizeSettings` in `AppCustomizeModels.kt`.
 * 3. Add `ANISU_STREAMING("Streaming White & Yellow", "Anisu streaming hero, yellow Play CTA, tags, ratings, cast & staff")`
 *    to `enum class DetailPageStyle` in `AppCustomizeModels.kt`.
 * 4. Keep `AppThemeMode` default untouched so Kestrel's default theme remains active while
 *    Anisu Glass UI is selectable alongside `MODERN_HUB`, `SPOTLIGHT_SIMPLE`, and `CLASSIC_KESTREL`
 *    in Settings -> App Layout -> UI Style.
 * 5. Library tab is removed from the bottom nav bar and replaced with Schedule; Profile tab
 *    now surfaces Watching / Favourites / Planning / Completed / Dropped lists + Connect -> IntegrationsAndAuthPage.
 */
@Composable
fun KestrelAnisuShellHost(
    settings: AnisuUiRedesignSettings,
    currentUiLayoutMode: UiLayoutMode,
    heroItems: List<MediaSummary>,
    catalogRows: List<CatalogRow>,
    searchUiState: SearchUiState,
    scheduleItems: List<ScheduleAiringItem>,
    profileName: String,
    connectedProviderLabel: String?,
    favorites: List<LibraryEntry>,
    watching: List<LibraryEntry>,
    planning: List<LibraryEntry>,
    completed: List<LibraryEntry>,
    dropped: List<LibraryEntry>,
    appVersionName: String,
    onUpdateSettings: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchCategory: (SearchContentCategory) -> Unit,
    onSearchSubmit: () -> Unit,
    onToggleScheduleNotify: (String) -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearDetailsCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Search, 2=Schedule, 3=Profile
    var showingSettings by remember { mutableStateOf(false) }
    val scrollState = rememberAnisuNavScrollState()

    LaunchedEffect(selectedTab, showingSettings) {
        scrollState.show()
    }

    val favoriteIds = remember(favorites) { favorites.map { it.mediaId }.toSet() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollState.nestedScrollConnection)
    ) {
        if (showingSettings) {
            AnisuSettingsHubScreen(
                settings = settings,
                currentUiLayoutMode = currentUiLayoutMode,
                connectedAccountSummary = connectedProviderLabel,
                appVersionName = appVersionName,
                onUpdateSettings = onUpdateSettings,
                onSelectUiLayoutMode = onSelectUiLayoutMode,
                onOpenIntegrations = onOpenIntegrations,
                onOpenExtensions = onOpenExtensions,
                onCheckForUpdates = onCheckForUpdates,
                onCreateBackup = onCreateBackup,
                onRestoreBackup = onRestoreBackup,
                onClearDetailsCache = onClearDetailsCache,
                onBack = { showingSettings = false }
            )
        } else {
            when (selectedTab) {
                0 -> AnisuHomeScreen(
                    heroItems = heroItems,
                    catalogRows = catalogRows,
                    favoriteIds = favoriteIds,
                    settings = settings,
                    onOpenDetails = onOpenDetails,
                    onToggleFavorite = onToggleFavorite,
                    onOpenNotifications = onOpenNotifications
                )
                1 -> AnisuSearchScreen(
                    uiState = searchUiState,
                    settings = settings,
                    onQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectSearchCategory,
                    onSearchSubmit = onSearchSubmit,
                    onOpenDetails = onOpenDetails
                )
                2 -> AnisuScheduleScreen(
                    scheduleItems = scheduleItems,
                    settings = settings,
                    onToggleNotify = onToggleScheduleNotify,
                    onOpenItem = { sched ->
                        onOpenDetails(
                            MediaSummary(
                                id = sched.id,
                                providerId = sched.providerId,
                                providerName = "TMDB",
                                title = sched.title,
                                url = sched.url,
                                posterUrl = sched.posterUrl,
                                backdropUrl = sched.backdropUrl,
                                rating = sched.rating
                            )
                        )
                    }
                )
                3 -> AnisuProfileScreen(
                    profileName = profileName,
                    connectedProviderLabel = connectedProviderLabel,
                    favorites = favorites,
                    watching = watching,
                    planning = planning,
                    completed = completed,
                    dropped = dropped,
                    settings = settings,
                    onOpenIntegrationsConnect = onOpenIntegrations,
                    onOpenSettings = { showingSettings = true },
                    onOpenDownloads = onOpenDownloads,
                    onOpenEntry = { entry ->
                        onOpenDetails(
                            MediaSummary(
                                id = entry.mediaId,
                                providerId = entry.providerId,
                                providerName = entry.providerName,
                                title = entry.title,
                                url = entry.url,
                                type = entry.type,
                                posterUrl = entry.posterUrl
                            )
                        )
                    }
                )
            }

            // Smooth Glass Sliding Bottom Navigation Bar (Auto-hides on downward scroll)
            AnisuFloatingGlassNavBar(
                tabs = DefaultAnisuNavTabs,
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                navSettings = settings.navBar,
                blurSettings = settings.frostedBlur,
                colorSwatch = settings.colorSwatch,
                hidden = scrollState.isNavHidden,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
