// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow

enum class AtelierSettingsRoute {
    ROOT,
    CHROMA_BACKDROP,
    CANVAS_DOCK,
    POSTER_SHOWCASE,
    TITLE_STAGE,
    CINEMA_DECK,
    RELAY_GATEWAY,
    TRANSFER_VAULT,
    GUILD_HALL,
    SNAPSHOT_ARCHIVE
}

private data class AtelierHubEntry(
    val route: AtelierSettingsRoute,
    val group: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: String
)

/**
 * Main Kestrel Atelier Settings Hub.
 * Drop directly into Kestrel's main Settings screen or open from AnisuSettingsHubScreen.
 * Receives live catalogRows from the active Home provider so Poster Showcase Tuner
 * displays the active provider's first 3 anime posters.
 */
@Composable
fun KestrelAtelierHubScreen(
    settings: AnisuUiRedesignSettings,
    catalogRows: List<CatalogRow> = emptyList(),
    downloadManager: HighSpeedDownloadManager? = null,
    profileDisplayName: String = "Kestrel Pilot",
    profileAvatarUrl: String? = null,
    animeCount: Int = 0,
    mangaCount: Int = 0,
    novelCount: Int = 0,
    onOpenExtensionsHub: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentRoute by remember { mutableStateOf(AtelierSettingsRoute.ROOT) }
    var searchQuery by remember { mutableStateOf("") }

    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val systemDeck by KestrelSystemDeckStore.state.collectAsStateWithLifecycle()
    val accent = rememberAtelierAccentColor(settings)

    val previewArtworkUrl = remember(catalogRows) {
        catalogRows.asSequence()
            .flatMap { it.items.asSequence() }
            .firstOrNull { !it.posterUrl.isNullOrBlank() }
            ?.posterUrl
    }

    BackHandler(enabled = currentRoute != AtelierSettingsRoute.ROOT) {
        currentRoute = AtelierSettingsRoute.ROOT
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "atelier_hub_nav",
        modifier = modifier.fillMaxSize()
    ) { route ->
        when (route) {
            AtelierSettingsRoute.ROOT -> {
                val entries = remember(atelier, systemDeck) {
                    val enabledOptionalTabs = atelier.canvasDock.visibleTabs
                        .filter { it.isOptionalByDefault }
                        .joinToString(", ") { it.label }
                        .ifBlank { "None enabled" }
                    listOf(
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.CHROMA_BACKDROP,
                            group = "VISUAL STUDIO",
                            title = "Chroma & Backdrop",
                            subtitle = "${atelier.chroma.brightness.label} · ${atelier.chroma.tonalHarmony.label} · Liquid Sky",
                            icon = Icons.Rounded.Palette,
                            keywords = "theme palette swatch wallpaper sky background oled grain liquid glass"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.CANVAS_DOCK,
                            group = "VISUAL STUDIO",
                            title = "Canvas & Dock Workbench",
                            subtitle = "Nav Tabs ($enabledOptionalTabs), Icon Shapes & Tuning",
                            icon = Icons.Rounded.DashboardCustomize,
                            keywords = "navigation dock tabs extensions iptv music reorder icons glow blur radius immersive"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.POSTER_SHOWCASE,
                            group = "VISUAL STUDIO",
                            title = "Poster Showcase Tuner",
                            subtitle = "${atelier.posterShowcase.preset.label} · ${atelier.posterShowcase.cardScalePercent}% · ${atelier.posterShowcase.aspectRatio.label}",
                            icon = Icons.Rounded.ViewCarousel,
                            keywords = "cards posters anime provider preview ratio size title lines"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.TITLE_STAGE,
                            group = "VISUAL STUDIO",
                            title = "Title Stage & Detail Studio",
                            subtitle = "Drag-and-drop Detail Editor · ${atelier.titleStage.blurStyle.label} Blur",
                            icon = Icons.Rounded.Style,
                            keywords = "details page edit studio drag drop blur backdrop oled poster color"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.CINEMA_DECK,
                            group = "PLAYBACK & NETWORK",
                            title = "Cinema Deck",
                            subtitle = "${atelier.cinemaDeck.hudPreset.label} · Touch Zones & Auto-Skip",
                            icon = Icons.Rounded.PlayCircleOutline,
                            keywords = "player theme ios netflix gestures brightness volume aniskip megaskip json"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.RELAY_GATEWAY,
                            group = "PLAYBACK & NETWORK",
                            title = "Relay Gateway",
                            subtitle = if (systemDeck.netShield.tunnelEnabled) {
                                "${systemDeck.netShield.tunnelProtocol.name} Proxy Active · DoH ${if (systemDeck.netShield.encryptedDnsEnabled) "On" else "Off"}"
                            } else {
                                "User-Agent, TLS Guard, DoH & HTTP/SOCKS5 Proxy"
                            },
                            icon = Icons.Rounded.Public,
                            keywords = "network proxy socks5 http doh dns user agent tls latency"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.TRANSFER_VAULT,
                            group = "PLAYBACK & NETWORK",
                            title = "Transfer Vault",
                            subtitle = "Parallel ${systemDeck.transferVault.parallelQueueCap} · HLS ${systemDeck.transferVault.hlsStreamLanes} Lanes · ${atelier.downloadExtras.preferredQuality}",
                            icon = Icons.Rounded.CloudDownload,
                            keywords = "download parallel queue hls split folder storage wifi quality"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.GUILD_HALL,
                            group = "COMMUNITY & ARCHIVE",
                            title = "Guild Hall",
                            subtitle = "Profile Frames, Nameplates, Banners, Effects & Rankings",
                            icon = Icons.Rounded.Groups,
                            keywords = "community profile cosmetics frames banners nameplate leaderboard stats"
                        ),
                        AtelierHubEntry(
                            route = AtelierSettingsRoute.SNAPSHOT_ARCHIVE,
                            group = "COMMUNITY & ARCHIVE",
                            title = "Snapshot Archive",
                            subtitle = "Selective .kestrel Export, Multi-Format Import & GitHub Gist",
                            icon = Icons.Rounded.Backup,
                            keywords = "backup restore export import kestrel anymore tachibk gist sync"
                        )
                    )
                }

                val filtered = remember(entries, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) entries
                    else entries.filter {
                        it.title.lowercase().contains(q) ||
                            it.subtitle.lowercase().contains(q) ||
                            it.keywords.contains(q)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    AnisuFrostedTopBar(
                        title = "Kestrel Atelier",
                        subtitle = "Complete customization, network, transfer & guild suite",
                        onBack = onBack,
                        blurSettings = settings.frostedBlur
                    )

                    WithoutPlatformOverscroll {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search Atelier settings, proxy, tabs, IPTV...", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.55f))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                                        focusedContainerColor = Color.Black.copy(alpha = 0.34f),
                                        unfocusedContainerColor = Color.Black.copy(alpha = 0.28f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                            }

                            val grouped = filtered.groupBy { it.group }
                            grouped.forEach { (groupTitle, items) ->
                                item(key = "header_$groupTitle") {
                                    AtelierSectionHeader(groupTitle)
                                }
                                item(key = "group_$groupTitle") {
                                    AtelierCardGroup {
                                        items.forEachIndexed { idx, entry ->
                                            if (idx > 0) AtelierRowDivider()
                                            AtelierNavigationRow(
                                                icon = entry.icon,
                                                title = entry.title,
                                                subtitle = entry.subtitle,
                                                accent = accent,
                                                onClick = { currentRoute = entry.route }
                                            )
                                        }
                                    }
                                }
                            }

                            if (onOpenExtensionsHub != null && searchQuery.isBlank()) {
                                item {
                                    AtelierCardGroup {
                                        AtelierNavigationRow(
                                            icon = Icons.Rounded.Extension,
                                            title = "Extensions & Sources Hub",
                                            subtitle = "Manage installed Kestrel anime, manga, and novel extensions",
                                            accent = accent,
                                            onClick = onOpenExtensionsHub
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AtelierSettingsRoute.CHROMA_BACKDROP -> ChromaBackdropAtelierPage(
                settings = settings,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.CANVAS_DOCK -> CanvasDockWorkbenchPage(
                settings = settings,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.POSTER_SHOWCASE -> PosterShowcaseTunerPage(
                settings = settings,
                catalogRows = catalogRows,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.TITLE_STAGE -> TitleStageStudioPage(
                settings = settings,
                sampleBackdropUrl = previewArtworkUrl,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.CINEMA_DECK -> CinemaDeckAtelierPage(
                settings = settings,
                previewArtworkUrl = previewArtworkUrl,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.RELAY_GATEWAY -> RelayGatewayAtelierPage(
                settings = settings,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.TRANSFER_VAULT -> TransferVaultAtelierPage(
                settings = settings,
                downloadManager = downloadManager,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.GUILD_HALL -> GuildHallAtelierPage(
                settings = settings,
                profileDisplayName = profileDisplayName,
                profileAvatarUrl = profileAvatarUrl,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )

            AtelierSettingsRoute.SNAPSHOT_ARCHIVE -> SnapshotArchiveAtelierPage(
                settings = settings,
                animeCount = animeCount,
                mangaCount = mangaCount,
                novelCount = novelCount,
                onBack = { currentRoute = AtelierSettingsRoute.ROOT }
            )
        }
    }
}

/**
 * Compact highlight tile to place directly inside Kestrel's existing AnisuSettingsHubScreen ROOT list
 * so the entire Kestrel Atelier suite is one tap away from the main Settings page.
 */
@Composable
fun KestrelAtelierEntryCard(
    settings: AnisuUiRedesignSettings,
    onOpenAtelier: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = rememberAtelierAccentColor(settings)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AtelierNavigationRow(
            icon = Icons.Rounded.AutoAwesome,
            title = "Kestrel Atelier",
            subtitle = "Sky Backdrop, Optional Nav Tabs, Detail Studio, Proxy & Vault",
            accent = accent,
            onClick = onOpenAtelier
        )
    }
}
