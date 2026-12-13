// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.domain.model.AppCustomizeSettings
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.feature.home.HomeViewModel
import com.kestrel.feature.library.LibraryViewModel
import com.kestrel.feature.search.SearchViewModel
import java.util.Locale

/**
 * Home route used when `uiLayoutMode == UiLayoutMode.ANISU_GLASS` on phones.
 * It collects the data the Anisu shell needs from the existing Home / Library / Search view models
 * and hosts [KestrelAnisuShellHost]. Opening a title still goes through the normal NavHost
 * "details" route so playback, servers & downloads keep working exactly as before.
 */
@Composable
fun AnisuGlassHomeRoute(
    customize: AppCustomizeSettings,
    profileName: String,
    appVersionName: String,
    homeViewModel: HomeViewModel,
    libraryViewModel: LibraryViewModel,
    onOpenDetails: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier = Modifier,
    anisuViewModel: AnisuShellViewModel = hiltViewModel(),
    searchViewModel: SearchViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
    val scheduleItems by anisuViewModel.scheduleItems.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        anisuViewModel.ensureScheduleLoaded()
        searchViewModel.configureScope(false, null)
    }

    val heroItems = remember(homeState.rows) {
        val richRow = homeState.rows.firstOrNull { row ->
            row.items.count { !it.posterUrl.isNullOrBlank() } >= 3
        }
        (richRow?.items ?: homeState.rows.flatMap { it.items })
            .filter { !it.posterUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(8)
    }

    val completed = remember(libraryState.history) {
        libraryState.history.filter { entry ->
            entry.durationMs > 0L && entry.lastPositionMs * 100L / entry.durationMs >= 90L
        }
    }
    val planning = remember(libraryState.favorites, libraryState.history) {
        val startedIds: Set<String> = libraryState.history.map(LibraryEntry::mediaId).toSet()
        libraryState.favorites.filter { it.mediaId !in startedIds }
    }

    KestrelAnisuShellHost(
        settings = customize.anisuRedesign,
        currentUiLayoutMode = UiLayoutMode.ANISU_GLASS,
        heroItems = heroItems,
        catalogRows = homeState.rows,
        searchUiState = searchState,
        scheduleItems = scheduleItems,
        profileName = profileName,
        connectedProviderLabel = null,
        favorites = libraryState.favorites,
        watching = libraryState.continueWatching,
        planning = planning,
        completed = completed,
        dropped = emptyList(),
        appVersionName = appVersionName,
        onUpdateSettings = anisuViewModel::updateSettings,
        onSelectUiLayoutMode = anisuViewModel::selectUiLayoutMode,
        onOpenDetails = onOpenDetails,
        onToggleFavorite = { item -> homeViewModel.toggleWatchlist(item) },
        onOpenNotifications = onOpenNotifications,
        onSearchQueryChange = searchViewModel::onPhoneQueryChanged,
        onSelectSearchCategory = searchViewModel::selectCategory,
        onSearchSubmit = { searchViewModel.submitPhoneSearch() },
        onToggleScheduleNotify = anisuViewModel::toggleScheduleNotify,
        onOpenIntegrations = onOpenIntegrations,
        onOpenExtensions = onOpenExtensions,
        onOpenDownloads = onOpenDownloads,
        onCheckForUpdates = onCheckForUpdates,
        onCreateBackup = {
            Toast.makeText(context, "Backup isn't available in this build yet", Toast.LENGTH_SHORT).show()
        },
        onRestoreBackup = {
            Toast.makeText(context, "Restore isn't available in this build yet", Toast.LENGTH_SHORT).show()
        },
        onClearDetailsCache = {
            val freed = KestrelImageLoading.clearAllCaches(context)
            val mb = freed / (1024.0 * 1024.0)
            Toast.makeText(context, String.format(Locale.US, "Cleared %.1f MB of cache", mb), Toast.LENGTH_SHORT).show()
        },
        modifier = modifier
    )
}
