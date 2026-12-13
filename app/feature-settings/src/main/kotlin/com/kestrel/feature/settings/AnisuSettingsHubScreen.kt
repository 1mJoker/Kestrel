// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.accentBrush
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.domain.model.AnisuAppIconOption
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuDetailsLayoutMode
import com.kestrel.domain.model.AnisuNavBarSettings
import com.kestrel.domain.model.AnisuSubtitleAppearance
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.BackgroundAnimationStyle
import com.kestrel.domain.model.DefaultAnisuHomeRows
import com.kestrel.domain.model.FrostedBlurSettings
import com.kestrel.domain.model.NavBarShapePreset
import com.kestrel.domain.model.PlayerOrientationMode
import com.kestrel.domain.model.PlayerSeekBarStyle
import com.kestrel.domain.model.TitleLanguagePreference
import com.kestrel.domain.model.UiLayoutMode

enum class AnisuSettingsPage {
    ROOT,
    APPEARANCE,
    THEME,
    NAV_BAR,
    FROSTED_BLUR,
    LAYOUT,
    APP_ICON,
    SUBTITLES,
    PLAYER_LOOK,
    LANGUAGE,
    HOME_LAYOUT,
    PLAYBACK,
    UPDATES,
    SYSTEM,
    BACKUP,
    LICENSE,
    ABOUT
}

/**
 * Complete Anisu Settings Hub implementing every single screen and control shown in the
 * reference video while keeping Kestrel's existing UI styles selectable inside Layout -> UI Style.
 */
@Composable
fun AnisuSettingsHubScreen(
    settings: AnisuUiRedesignSettings,
    currentUiLayoutMode: UiLayoutMode,
    connectedAccountSummary: String?,
    appVersionName: String,
    onUpdateSettings: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenExtensions: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearDetailsCache: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableStateOf(AnisuSettingsPage.ROOT) }
    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    fun navigateUp() {
        page = when (page) {
            AnisuSettingsPage.ROOT -> {
                onBack()
                AnisuSettingsPage.ROOT
            }
            AnisuSettingsPage.THEME,
            AnisuSettingsPage.NAV_BAR,
            AnisuSettingsPage.FROSTED_BLUR,
            AnisuSettingsPage.LAYOUT,
            AnisuSettingsPage.APP_ICON,
            AnisuSettingsPage.SUBTITLES,
            AnisuSettingsPage.PLAYER_LOOK,
            AnisuSettingsPage.LANGUAGE -> AnisuSettingsPage.APPEARANCE
            else -> AnisuSettingsPage.ROOT
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnisuAmbientCirclesBackground(settings = settings)

        when (page) {
            AnisuSettingsPage.ROOT -> SettingsRootContent(
                settings = settings,
                connectedAccountSummary = connectedAccountSummary,
                accent = accent,
                onAccent = onAccent,
                onBack = onBack,
                onOpenIntegrations = onOpenIntegrations,
                onOpenExtensions = onOpenExtensions,
                onNavigate = { page = it }
            )
            AnisuSettingsPage.APPEARANCE -> AppearanceMenuContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onNavigate = { page = it },
                onResetAll = {
                    onUpdateSettings {
                        it.copy(
                            colorSwatch = AnisuColorSwatch.WHITE,
                            amoledBlack = false,
                            backgroundAnimation = BackgroundAnimationStyle.CIRCLES,
                            navBar = AnisuNavBarSettings(),
                            frostedBlur = FrostedBlurSettings.PixelOsDefault,
                            subtitles = AnisuSubtitleAppearance()
                        )
                    }
                }
            )
            AnisuSettingsPage.THEME -> ThemeSettingsContent(
                settings = settings,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.NAV_BAR -> NavBarSettingsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.FROSTED_BLUR -> FrostedBlurSettingsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.LAYOUT -> LayoutSettingsContent(
                settings = settings,
                currentUiLayoutMode = currentUiLayoutMode,
                accent = accent,
                onAccent = onAccent,
                onBack = ::navigateUp,
                onSelectUiLayoutMode = onSelectUiLayoutMode,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.APP_ICON -> AppIconSettingsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.SUBTITLES -> SubtitlesSettingsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.PLAYER_LOOK -> PlayerAppearanceContent(
                settings = settings,
                accent = accent,
                onAccent = onAccent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.LANGUAGE -> LanguageSettingsContent(
                settings = settings,
                accent = accent,
                onAccent = onAccent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.HOME_LAYOUT -> HomeLayoutSettingsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.PLAYBACK -> PlaybackSettingsContent(
                settings = settings,
                accent = accent,
                onAccent = onAccent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.UPDATES -> UpdatesSettingsContent(
                settings = settings,
                appVersionName = appVersionName,
                accent = accent,
                onBack = ::navigateUp,
                onCheckNow = onCheckForUpdates,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.SYSTEM -> SystemDiagnosticsContent(
                settings = settings,
                accent = accent,
                onBack = ::navigateUp,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.BACKUP -> BackupSettingsContent(
                settings = settings,
                accent = accent,
                onAccent = onAccent,
                onBack = ::navigateUp,
                onCreateBackup = onCreateBackup,
                onRestoreBackup = onRestoreBackup,
                onClearCache = onClearDetailsCache,
                onUpdate = onUpdateSettings
            )
            AnisuSettingsPage.LICENSE, AnisuSettingsPage.ABOUT -> SimpleInfoPage(
                title = if (page == AnisuSettingsPage.ABOUT) "About" else "License and attribution",
                body = if (page == AnisuSettingsPage.ABOUT) {
                    "Kestrel $appVersionName\nOpen-source streaming hub with TMDB, AniList, Trakt & modular provider support."
                } else {
                    "Metadata provided by TMDB & AniList APIs. UI architecture inspired by modern frosted-glass design principles."
                },
                settings = settings,
                onBack = ::navigateUp
            )
        }
    }
}

@Composable
private fun SettingsRootContent(
    settings: AnisuUiRedesignSettings,
    connectedAccountSummary: String?,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenExtensions: () -> Unit,
    onNavigate: (AnisuSettingsPage) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("ACCOUNT")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = connectedAccountSummary ?: "Not connected",
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Connect to sync progress & API keys",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 12.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent)
                            .clickable(onClick = onOpenIntegrations)
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Connect",
                            color = onAccent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("PERSONALIZATION")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance",
                        subtitle = "Theme, navigation bar, layout, app icon, subtitles, player and language",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.APPEARANCE) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Home,
                        title = "Home layout",
                        subtitle = "Order and visibility of home rows",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.HOME_LAYOUT) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("PLAYER")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    icon = Icons.Rounded.PlayCircle,
                    title = "Playback",
                    subtitle = "Starting playback, sources, gestures, PiP, downloads and privacy",
                    accent = accent,
                    onClick = { onNavigate(AnisuSettingsPage.PLAYBACK) }
                )
            }
        }

        item {
            SettingsSectionLabel("CONTENT & SOURCES")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    icon = Icons.Rounded.Extension,
                    title = "Extensions",
                    subtitle = "Manage streaming & metadata sources",
                    accent = accent,
                    onClick = onOpenExtensions
                )
            }
        }

        item {
            SettingsSectionLabel("APP")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Updates",
                        subtitle = "Channel and automatic checks",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.UPDATES) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(
                        icon = Icons.Rounded.BugReport,
                        title = "System",
                        subtitle = "Logs and diagnostics",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.SYSTEM) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Backup",
                        subtitle = "Save or restore your data",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.BACKUP) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("INFO")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Rounded.Description,
                        title = "License and attribution",
                        subtitle = "Services and projects Kestrel uses",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.LICENSE) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Info,
                        title = "About",
                        subtitle = "Version and links",
                        accent = accent,
                        onClick = { onNavigate(AnisuSettingsPage.ABOUT) }
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Settings", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun AppearanceMenuContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onNavigate: (AnisuSettingsPage) -> Unit,
    onResetAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LOOK")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(Icons.Rounded.Palette, "Theme", "Colours, AMOLED black, background animation and fonts", accent) { onNavigate(AnisuSettingsPage.THEME) }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(Icons.Rounded.LinearScale, "Navigation bar", "Roundness, opacity and blur of the bottom bar", accent) { onNavigate(AnisuSettingsPage.NAV_BAR) }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(Icons.Rounded.BlurOn, "Frosted blur", "Fine tune the glass used across the app", accent) { onNavigate(AnisuSettingsPage.FROSTED_BLUR) }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(Icons.Rounded.Dashboard, "Layout", "UI style, tablet mode and the details page", accent) { onNavigate(AnisuSettingsPage.LAYOUT) }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(Icons.Rounded.Apps, "App icon", "Pick the icon on your home screen", accent) { onNavigate(AnisuSettingsPage.APP_ICON) }
                }
            }
        }

        item {
            SettingsSectionLabel("WATCHING")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(Icons.Rounded.Subtitles, "Subtitles", "Font, colours, size and position", accent) { onNavigate(AnisuSettingsPage.SUBTITLES) }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsNavRow(Icons.Rounded.PlayCircle, "Player", "Seek bar, controls and how the player opens", accent) { onNavigate(AnisuSettingsPage.PLAYER_LOOK) }
                }
            }
        }

        item {
            SettingsSectionLabel("TEXT")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(Icons.Rounded.Language, "Language", "App language and title language", accent) { onNavigate(AnisuSettingsPage.LANGUAGE) }
            }
        }

        item {
            SettingsSectionLabel("RESET")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onResetAll).padding(18.dp)
                ) {
                    Text("Reset appearance", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    Text("Theme, navigation bar, frosted blur and subtitle look back to default", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Appearance", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun ThemeSettingsContent(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LIVE PREVIEW")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Preview", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Shows the colour, background and animation as you change them", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (settings.amoledBlack) Color.Black else Color(0xFF0E1318))
                            .padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(settings.colorSwatch.accentBrush())
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 18.dp)
                                .clip(CircleShape)
                                .background(settings.colorSwatch.accentBrush())
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Play Ep. 1", color = onAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(settings.colorSwatch.accentBrush())
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("UI COLOUR")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Solid", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("One colour for buttons, chips, switches and the progress bar. White is default", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnisuColorSwatch.entries.filter { !it.isMultiColour }.forEach { swatch ->
                            SwatchCircle(
                                swatch = swatch,
                                selected = settings.colorSwatch == swatch,
                                onClick = { onUpdate { it.copy(colorSwatch = swatch) } }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Multi-colour", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Two colours blended. Progress bars, the player seek bar and selected pills fade from one to the other", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnisuColorSwatch.entries.filter { it.isMultiColour }.forEach { swatch ->
                            SwatchCircle(
                                swatch = swatch,
                                selected = settings.colorSwatch == swatch,
                                onClick = { onUpdate { it.copy(colorSwatch = swatch) } }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("BACKGROUND")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow(
                        title = "AMOLED black",
                        subtitle = "Pure black background instead of the default near-black",
                        checked = settings.amoledBlack,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(amoledBlack = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextIdx = (settings.backgroundAnimation.ordinal + 1) % BackgroundAnimationStyle.entries.size
                                onUpdate { it.copy(backgroundAnimation = BackgroundAnimationStyle.entries[nextIdx]) }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background animation", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                            Text("Shapes that float behind the screens. Posters and cards stay solid", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                        }
                        Text(settings.backgroundAnimation.displayName, color = accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Theme", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun NavBarSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LIVE PREVIEW")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Preview", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Shows each change as you make it", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFEF4444),
                                        Color(0xFFF59E0B),
                                        Color(0xFF10B981),
                                        Color(0xFF3B82F6),
                                        Color(0xFF8B5CF6)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val radiusDp = (settings.navBar.roundnessPercent / 100f * 28f).dp
                        val bgAlpha = settings.navBar.opacityPercent / 100f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(radiusDp))
                                .background(Color(0xFF12151C).copy(alpha = bgAlpha))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(radiusDp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Glass Dock · ${settings.navBar.roundnessPercent}%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("SHAPE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Style presets", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NavBarShapePreset.entries.forEach { preset ->
                            val active = settings.navBar.preset == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape((preset.roundnessPercent / 100f * 17f).dp))
                                    .background(if (active) Color.White else Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        onUpdate {
                                            it.copy(
                                                navBar = it.navBar.copy(
                                                    preset = preset,
                                                    roundnessPercent = preset.roundnessPercent
                                                )
                                            )
                                        }
                                    }
                            )
                        }
                    }
                    LabeledSliderRow(
                        title = "Roundness",
                        subtitle = "Square corners to a full pill",
                        valueLabel = "${settings.navBar.roundnessPercent}%",
                        value = settings.navBar.roundnessPercent.toFloat(),
                        valueRange = 0f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(roundnessPercent = v.toInt())) } }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("GLASS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledSliderRow(
                        title = "Opacity",
                        subtitle = "0% is clear, 100% is solid",
                        valueLabel = "${settings.navBar.opacityPercent}%",
                        value = settings.navBar.opacityPercent.toFloat(),
                        valueRange = 10f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(opacityPercent = v.toInt())) } }
                    )
                    SettingsToggleRow(
                        title = "Blur",
                        subtitle = "Blurs content behind the bar",
                        checked = settings.navBar.blurEnabled,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(blurEnabled = v)) } }
                    )
                    SettingsToggleRow(
                        title = "Hide on scroll down",
                        subtitle = "Smoothly slide the glass bar away while scrolling down",
                        checked = settings.navBar.hideOnScrollDown,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(hideOnScrollDown = v)) } }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("RESET")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdate { it.copy(navBar = AnisuNavBarSettings()) } }
                        .padding(16.dp)
                ) {
                    Text("Reset navigation bar", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    Text("Shape, opacity and blur back to default", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Navigation bar", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun FrostedBlurSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val blur = settings.frostedBlur
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("FROSTED GLASS")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0A0C12)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-28).dp)) {
                    Box(Modifier.size(110.dp).clip(CircleShape).background(Color(0xFFEC4899)))
                    Box(Modifier.size(110.dp).clip(CircleShape).background(Color(0xFF22D3EE)))
                    Box(Modifier.size(110.dp).clip(CircleShape).background(Color(0xFF3B82F6)))
                }
                AnisuFrostedCard(
                    blurSettings = blur,
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Pixel OS Frosted Glass Live Preview", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Blur: ${blur.backdropBlurRadiusDp}dp · Card: ${blur.cardFrostedOpacityPercent}% · Menu: ${blur.menuSheetOpacityPercent}%",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        item {
            AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fine-Tune Frosted Blur", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Reset to Pixel OS",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onUpdate { it.copy(frostedBlur = FrostedBlurSettings.PixelOsDefault) } }
                        )
                    }
                    LabeledSliderRow("Backdrop Blur Radius", null, "${blur.backdropBlurRadiusDp} dp", blur.backdropBlurRadiusDp.toFloat(), 0f..64f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(backdropBlurRadiusDp = v.toInt())) }
                    }
                    LabeledSliderRow("Card Frosted Opacity", null, "${blur.cardFrostedOpacityPercent}%", blur.cardFrostedOpacityPercent.toFloat(), 20f..100f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(cardFrostedOpacityPercent = v.toInt())) }
                    }
                    LabeledSliderRow("Menu & Sheet Opacity", null, "${blur.menuSheetOpacityPercent}%", blur.menuSheetOpacityPercent.toFloat(), 20f..100f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(menuSheetOpacityPercent = v.toInt())) }
                    }
                    LabeledSliderRow("Window Blur Behind Popups", null, "${blur.windowBlurBehindPopupsDp} dp", blur.windowBlurBehindPopupsDp.toFloat(), 0f..80f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(windowBlurBehindPopupsDp = v.toInt())) }
                    }
                    LabeledSliderRow("Top Specular Sheen", null, "${blur.topSpecularSheenPercent}%", blur.topSpecularSheenPercent.toFloat(), 0f..30f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(topSpecularSheenPercent = v.toInt())) }
                    }
                    LabeledSliderRow("Border Rim Opacity", null, "${blur.borderRimOpacityPercent}%", blur.borderRimOpacityPercent.toFloat(), 0f..45f, accent) { v ->
                        onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(borderRimOpacityPercent = v.toInt())) }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Frosted blur", onBack = onBack, blurSettings = blur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutSettingsContent(
    settings: AnisuUiRedesignSettings,
    currentUiLayoutMode: UiLayoutMode,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("APP UI STYLE (PRESERVES EXISTING UIS)")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("UI Style", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Switch freely between the new Anisu Glass UI and Kestrel's existing UI styles", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLayoutMode.entries.forEach { mode ->
                            val active = mode == currentUiLayoutMode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                    .clickable { onSelectUiLayoutMode(mode) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = mode.displayName,
                                    color = if (active) onAccent else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("DETAILS PAGE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Details layout", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Classic is the original page. Streaming has a logo hero, quick actions and tabs", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnisuDetailsLayoutMode.entries.forEach { mode ->
                            val active = settings.detailsLayoutMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                    .clickable { onUpdate { it.copy(detailsLayoutMode = mode) } }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(mode.displayName, color = if (active) onAccent else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    SettingsToggleRow(
                        title = "White & Yellow Streaming Details Theme",
                        subtitle = "Crisp white details surface with yellow Play CTA button",
                        checked = settings.whiteYellowDetailsTheme,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(whiteYellowDetailsTheme = v) } }
                    )
                    SettingsToggleRow(
                        title = "Vertical hero banner",
                        subtitle = "Open the details page with the tall cover instead of the wide banner",
                        checked = settings.verticalHeroBanner,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(verticalHeroBanner = v) } }
                    )
                    SettingsToggleRow(
                        title = "Comments under the player",
                        subtitle = "Show the episode's community discussion below its description in portrait",
                        checked = settings.commentsUnderPlayer,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(commentsUnderPlayer = v) } }
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Layout", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppIconSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("CHOOSE AN ICON")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Home screen icon", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Changes the icon on your launcher.", color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp)
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnisuAppIconOption.entries.forEach { option ->
                            val selected = option == settings.selectedAppIcon
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onUpdate { it.copy(selectedAppIcon = option) } }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(option.bgStartHex), Color(option.bgEndHex))
                                            )
                                        )
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(18.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("K", color = Color(option.fgHex), fontSize = 28.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(option.displayName, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "App icon", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SubtitlesSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val sub = settings.subtitles
    val textSwatches = listOf(0xFFFFFFFFL, 0xFFFEF08AL, 0xFF7DD3FCL, 0xFF4ADE80L, 0xFFF9A8D4L, 0xFFFB923CL)
    val bgSwatches = listOf(0xFF000000L, 0xFF1E293BL, 0xFF312E81L, 0xFF4C1D95L, 0xFFFFFFFFL)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LIVE PREVIEW")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Preview", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = (sub.verticalPositionPercent * 1.4f).dp)
                                .clip(RoundedCornerShape(if (sub.roundedBackground) 8.dp else 0.dp))
                                .background(Color(sub.backgroundColorHex).copy(alpha = sub.backgroundOpacityPercent / 100f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "This is how your subtitles will look",
                                color = Color(sub.textColorHex),
                                fontSize = sub.textSizeSp.coerceIn(12, 24).sp
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("TEXT & BACKGROUND")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Text colour", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        textSwatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sub.textColorHex == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable { onUpdate { it.copy(subtitles = it.subtitles.copy(textColorHex = hex)) } }
                            )
                        }
                    }
                    LabeledSliderRow("Text size", "Subtitle text size", "${sub.textSizeSp} sp", sub.textSizeSp.toFloat(), 12f..28f, accent) { v ->
                        onUpdate { it.copy(subtitles = it.subtitles.copy(textSizeSp = v.toInt())) }
                    }
                    LabeledSliderRow("Vertical position", "Distance from bottom of video", "${sub.verticalPositionPercent}%", sub.verticalPositionPercent.toFloat(), 2f..30f, accent) { v ->
                        onUpdate { it.copy(subtitles = it.subtitles.copy(verticalPositionPercent = v.toInt())) }
                    }
                    Text("Background colour", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        bgSwatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sub.backgroundColorHex == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable { onUpdate { it.copy(subtitles = it.subtitles.copy(backgroundColorHex = hex)) } }
                            )
                        }
                    }
                    LabeledSliderRow("Background opacity", "0% is clear, 100% is solid", "${sub.backgroundOpacityPercent}%", sub.backgroundOpacityPercent.toFloat(), 0f..100f, accent) { v ->
                        onUpdate { it.copy(subtitles = it.subtitles.copy(backgroundOpacityPercent = v.toInt())) }
                    }
                    SettingsToggleRow("Rounded background", "Soft bars behind each line", sub.roundedBackground, accent) { v ->
                        onUpdate { it.copy(subtitles = it.subtitles.copy(roundedBackground = v)) }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Subtitles", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun PlayerAppearanceContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val p = settings.playerAppearance
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LIVE PREVIEW")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF1D4ED8).copy(alpha = 0.45f), Color(0xFF0F172A)))),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!p.hideNextAndPrevious) Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        if (!p.hideNextAndPrevious) Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Text("${p.skipDurationSeconds}s", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
                }
            }
        }

        item {
            SettingsSectionLabel("SEEK BAR & CONTROLS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = PlayerSeekBarStyle.entries[(p.seekBarStyle.ordinal + 1) % PlayerSeekBarStyle.entries.size]
                                onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(seekBarStyle = next)) }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Seek bar style", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(p.seekBarStyle.displayName, color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Skip duration", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { sec ->
                            val active = p.skipDurationSeconds == sec
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                    .clickable { onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(skipDurationSeconds = sec)) } }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("${sec}s", color = if (active) onAccent else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    SettingsToggleRow("Hide next and previous", "Remove next/previous episode buttons from player controls", p.hideNextAndPrevious, accent) { v ->
                        onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(hideNextAndPrevious = v)) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = PlayerOrientationMode.entries[(p.orientationLock.ordinal + 1) % PlayerOrientationMode.entries.size]
                                onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(orientationLock = next)) }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Orientation lock", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(p.orientationLock.name.lowercase().replaceFirstChar { it.uppercase() }, color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Player", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun LanguageSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp)
    ) {
        item {
            SettingsSectionLabel("TITLE LANGUAGE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TitleLanguagePreference.entries.forEach { pref ->
                        val active = settings.titleLanguage == pref
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                .clickable { onUpdate { it.copy(titleLanguage = pref) } }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(pref.displayName, color = if (active) onAccent else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Language", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun HomeLayoutSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp)
    ) {
        item {
            Text(
                text = "Choose which rows appear on Home. Reorder to customize your feed.",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        itemsIndexed(settings.homeRows, key = { _, item -> item.id }) { idx, row ->
            AnisuFrostedCard(
                blurSettings = settings.frostedBlur,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp, modifier = Modifier.width(24.dp))
                    Text(row.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            onUpdate { s ->
                                val list = s.homeRows.toMutableList()
                                val tmp = list[idx - 1]
                                list[idx - 1] = list[idx]
                                list[idx] = tmp
                                s.copy(homeRows = list)
                            }
                        }
                    ) { Icon(Icons.Rounded.ArrowUpward, "Move up", tint = Color.White.copy(alpha = if (idx > 0) 0.8f else 0.25f)) }
                    IconButton(
                        enabled = idx < settings.homeRows.lastIndex,
                        onClick = {
                            onUpdate { s ->
                                val list = s.homeRows.toMutableList()
                                val tmp = list[idx + 1]
                                list[idx + 1] = list[idx]
                                list[idx] = tmp
                                s.copy(homeRows = list)
                            }
                        }
                    ) { Icon(Icons.Rounded.ArrowDownward, "Move down", tint = Color.White.copy(alpha = if (idx < settings.homeRows.lastIndex) 0.8f else 0.25f)) }
                    Switch(
                        checked = row.enabled,
                        onCheckedChange = { checked ->
                            onUpdate { s ->
                                s.copy(homeRows = s.homeRows.mapIndexed { i, r -> if (i == idx) r.copy(enabled = checked) else r })
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(
        title = "Home layout",
        onBack = onBack,
        blurSettings = settings.frostedBlur,
        trailing = {
            Text(
                text = "Reset",
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { onUpdate { it.copy(homeRows = DefaultAnisuHomeRows) } }
                    .padding(horizontal = 10.dp)
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val pb = settings.playback
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("STARTING PLAYBACK")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Auto source", "Skip the source list and start playing using quality & language priority", pb.autoSource, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(autoSource = v)) }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    SettingsToggleRow("Faster start", "Open best sources in parallel and play whichever answers first", pb.fasterStart, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(fasterStart = v)) }
                    }
                }
            }
        }
        item {
            SettingsSectionLabel("PREFERRED STREAM")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Preferred quality", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Any", "1080p", "720p", "480p", "360p").forEach { q ->
                            val active = pb.preferredQuality == q
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                    .clickable { onUpdate { it.copy(playback = it.playback.copy(preferredQuality = q)) } }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) { Text(q, color = if (active) onAccent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Text("Preferred language", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sub", "Dub").forEach { lang ->
                            val active = pb.preferredLanguage == lang
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                    .clickable { onUpdate { it.copy(playback = it.playback.copy(preferredLanguage = lang)) } }
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            ) { Text(lang, color = if (active) onAccent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
        item {
            SettingsSectionLabel("GESTURES, DOWNLOADS & PRIVACY")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Swipe to seek", "Swipe across video to scrub forward or back", pb.swipeToSeek, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(swipeToSeek = v)) }
                    }
                    SettingsToggleRow("Swipe controls", "Left half for brightness, right half for volume", pb.swipeControls, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(swipeControls = v)) }
                    }
                    SettingsToggleRow("Wi-Fi only downloads", "Wait for Wi-Fi and never use mobile data", pb.downloadsWifiOnly, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(downloadsWifiOnly = v)) }
                    }
                    SettingsToggleRow("Incognito mode", "What you watch is not saved or synced", pb.incognitoMode, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(incognitoMode = v)) }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Playback", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun UpdatesSettingsContent(
    settings: AnisuUiRedesignSettings,
    appVersionName: String,
    accent: Color,
    onBack: () -> Unit,
    onCheckNow: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val sys = settings.systemAndBackup
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onCheckNow).padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("System update", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                        Text("Check now", color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("App version", color = Color.White, fontSize = 15.5.sp)
                        Text(appVersionName, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                    }
                }
            }
        }
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Automatic update check", "Automatically check for updates", sys.automaticUpdateCheck, accent) { v ->
                        onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(automaticUpdateCheck = v)) }
                    }
                    SettingsToggleRow("Nightly updates", "Receive early nightly builds", sys.nightlyUpdates, accent) { v ->
                        onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(nightlyUpdates = v)) }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Updates", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SystemDiagnosticsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Private by design", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Kestrel keeps a local diagnostic log on this device only. Nothing is uploaded automatically; logs older than 7 days are pruned.",
                        color = Color.White.copy(alpha = 0.64f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow("Keep logs", "Entries older than 7 days are deleted", settings.systemAndBackup.keepLocalLogs, accent) { v ->
                    onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(keepLocalLogs = v)) }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "System", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun BackupSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCache: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow("Auto Backup", "Daily copy, last 3 kept locally", settings.systemAndBackup.autoBackupEnabled, accent) { v ->
                    onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(autoBackupEnabled = v)) }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(onClick = onCreateBackup),
                    contentAlignment = Alignment.Center
                ) { Text("Create backup", color = onAccent, fontWeight = FontWeight.SemiBold) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(onClick = onRestoreBackup),
                    contentAlignment = Alignment.Center
                ) { Text("Restore backup", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onClearCache).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clear metadata & details cache", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Backup", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SimpleInfoPage(
    title: String,
    body: String,
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(top = 100.dp, start = 16.dp, end = 16.dp)) {
        AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
            Text(body, color = Color.White.copy(alpha = 0.85f), fontSize = 14.5.sp, lineHeight = 22.sp, modifier = Modifier.padding(18.dp))
        }
    }
    AnisuFrostedTopBar(title = title, onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.52f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.54f), fontSize = 12.5.sp, lineHeight = 16.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.4f))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
        )
    }
}

@Composable
private fun LabeledSliderRow(
    title: String,
    subtitle: String?,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.52f), fontSize = 12.sp)
                }
            }
            Text(valueLabel, color = Color.White.copy(alpha = 0.78f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent)
        )
    }
}

@Composable
private fun SwatchCircle(
    swatch: AnisuColorSwatch,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(swatch.accentBrush())
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, null, tint = swatch.onPrimaryColor(), modifier = Modifier.size(18.dp))
        }
    }
}
