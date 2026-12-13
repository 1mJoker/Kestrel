// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kestrel.data.repository.TmdbExtendedDetailsClient
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.ScheduleAiringItem
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Backs the Anisu Glass shell: weekly airing schedule (TMDB), schedule "notify me" toggles and
 * persistence of [AnisuUiRedesignSettings] inside AppCustomizeSettings.
 */
@HiltViewModel
class AnisuShellViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val tmdbClient: TmdbExtendedDetailsClient
) : ViewModel() {

    private val rawSchedule = MutableStateFlow<List<ScheduleAiringItem>>(emptyList())
    private val notifiedIds = MutableStateFlow<Set<String>>(emptySet())
    private var scheduleRequested = false

    val scheduleItems: StateFlow<List<ScheduleAiringItem>> = combine(rawSchedule, notifiedIds) { items, ids ->
        items.map { it.copy(isNotified = it.id in ids) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Loads the weekly schedule once (called when the Anisu shell appears). */
    fun ensureScheduleLoaded() {
        if (scheduleRequested) return
        scheduleRequested = true
        viewModelScope.launch {
            val items = runCatching { tmdbClient.fetchWeeklySchedule() }.getOrDefault(emptyList())
            if (items.isEmpty()) {
                // Allow a retry next time the shell is opened.
                scheduleRequested = false
            } else {
                rawSchedule.value = items
            }
        }
    }

    fun toggleScheduleNotify(id: String) {
        notifiedIds.update { if (id in it) it - id else it + id }
    }

    fun updateSettings(transform: (AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) {
        viewModelScope.launch {
            settingsRepository.updateAppCustomizeSettings {
                it.copy(anisuRedesign = transform(it.anisuRedesign))
            }
        }
    }

    fun selectUiLayoutMode(mode: UiLayoutMode) {
        viewModelScope.launch {
            settingsRepository.updateAppCustomizeSettings { it.copy(uiLayoutMode = mode) }
        }
    }
}
