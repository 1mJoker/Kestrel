// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Reorder
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.iconVector
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierCarouselStyle
import com.kestrel.core.preferences.AtelierDockLayout
import com.kestrel.core.preferences.AtelierDockTabId
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.AtelierNavIndicatorStyle
import com.kestrel.core.preferences.AtelierResumeCardStyle
import com.kestrel.core.preferences.AtelierRowTileStyle
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CanvasDockWorkbenchPage(
    settings: AnisuUiRedesignSettings,
    onOpenPosterShowcase: () -> Unit,
    onOpenTitleStage: () -> Unit,
    onBack: () -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val accent = rememberAtelierAccentColor(settings)

    var showReorderDialog by remember { mutableStateOf(false) }
    var showGalleryDialog by remember { mutableStateOf(false) }
    var showIconShapesDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interface Styling shortcuts
                item {
                    AtelierSectionHeader("Interface Styling")
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Outlined.DashboardCustomize,
                            title = "Component Gallery",
                            subtitle = "History cards, carousels, nav indicator & settings tile style",
                            accent = accent,
                            onClick = { showGalleryDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.Style,
                            title = "Tile Prefix Icon Shape",
                            subtitle = dock.tileIconShape.label,
                            accent = accent,
                            onClick = { showIconShapesDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.ViewAgenda,
                            title = "Poster Showcase Tuner",
                            subtitle = "Preview active provider's first 3 anime posters, presets & ratio",
                            accent = accent,
                            onClick = onOpenPosterShowcase
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.Tune,
                            title = "Title Stage & Detail Edit Studio",
                            subtitle = "Drag Play, Watchlist & Download anywhere + backdrop blur scope",
                            accent = accent,
                            onClick = onOpenTitleStage
                        )
                    }
                }

                // Optional Navigation Tabs (Extensions, IPTV, Music — hidden by default!)
                item {
                    AtelierSectionHeader("Optional Navigation Tabs")
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Outlined.Extension,
                            title = "Show Extensions in Nav Bar",
                            subtitle = "Hidden by default · Direct shortcut to Kestrel's Extensions Hub",
                            checked = AtelierDockTabId.EXTENSIONS in dock.visibleTabs,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.setTabEnabled(AtelierDockTabId.EXTENSIONS, enabled)
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.LiveTv,
                            title = "Show IPTV in Nav Bar",
                            subtitle = "Hidden by default · Connects directly to Profile's IPTV system",
                            checked = AtelierDockTabId.IPTV in dock.visibleTabs,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.setTabEnabled(AtelierDockTabId.IPTV, enabled)
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.MusicNote,
                            title = "Show Music in Nav Bar",
                            subtitle = "Hidden by default · Connects directly to Profile's Aura Music hub",
                            checked = AtelierDockTabId.MUSIC in dock.visibleTabs,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.setTabEnabled(AtelierDockTabId.MUSIC, enabled)
                            }
                        )
                    }
                }

                // Navigation & Home Layout
                item {
                    AtelierSectionHeader("Navigation & Home Layout")
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Dock Architecture",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Choose between floating compact dock or classic direct tab bar",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDockLayout.entries.map { it to it.label },
                                selected = dock.dockLayout,
                                accent = accent,
                                onSelect = { layout ->
                                    KestrelAtelierStore.updateCanvasDock { it.copy(dockLayout = layout) }
                                }
                            )
                        }
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.Reorder,
                            title = "Reorder & Manage Navigation Tabs",
                            subtitle = "${dock.visibleTabs.size} visible · ${dock.hiddenTabs.size} hidden",
                            accent = accent,
                            onClick = { showReorderDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.BlurOn,
                            title = "Translucent Navigation Bar",
                            subtitle = "Apply frosted translucent surface to the bottom dock",
                            checked = dock.translucentNav,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(translucentNav = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Outlined.Tune,
                            title = "Bottom Nav Bar Margin",
                            subtitle = "Adjust horizontal inset margin of the navigation dock",
                            value = dock.bottomNavMarginDp,
                            valueRange = 0f..100f,
                            displayValue = "${dock.bottomNavMarginDp.roundToInt()}",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(bottomNavMarginDp = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.ViewAgenda,
                            title = "Classic Simple Home Header",
                            subtitle = "Use compact classic header bar on home screens",
                            checked = dock.useLegacyHeader,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(useLegacyHeader = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.PlayCircleOutline,
                            title = "Continue Watching Bar on Home",
                            subtitle = "Display quick-resume bar above the bottom navigation dock",
                            checked = dock.showContinueWatchingBar,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateCanvasDock {
                                    it.copy(showContinueWatchingBar = v)
                                }
                            }
                        )
                    }
                }

                // Motion & Display
                item {
                    AtelierSectionHeader("Motion & Viewport")
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Outlined.Animation,
                            title = "Enable Carousel Motion",
                            subtitle = "Smooth physics animations across carousels and media rows",
                            checked = dock.enableCarouselAnimation,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateCanvasDock {
                                    it.copy(enableCarouselAnimation = v)
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.Fullscreen,
                            title = "Immersive Edge Mode",
                            subtitle = "Hide system status and gesture bars while browsing",
                            checked = dock.immersiveMode,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(immersiveMode = v) }
                            }
                        )
                    }
                }

                // Visual Effects & Tuning
                item {
                    AtelierSectionHeader("Visual Effects & Tuning")
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Outlined.LightMode,
                            title = "Glow Multiplier",
                            subtitle = "Adjust ambient element glow intensity",
                            value = dock.glowMultiplier,
                            valueRange = 0f..2.5f,
                            displayValue = String.format(Locale.US, "%.1f", dock.glowMultiplier),
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(glowMultiplier = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Outlined.RoundedCorner,
                            title = "Radius Multiplier",
                            subtitle = "Adjust corner curvature across cards and panels",
                            value = dock.radiusMultiplier,
                            valueRange = 0.4f..1.6f,
                            displayValue = String.format(Locale.US, "%.1f", dock.radiusMultiplier),
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(radiusMultiplier = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Outlined.BlurOn,
                            title = "Blur Multiplier",
                            subtitle = "Adjust glass backdrop diffusion radius",
                            value = dock.blurMultiplier,
                            valueRange = 0f..4.5f,
                            displayValue = String.format(Locale.US, "%.1f", dock.blurMultiplier),
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(blurMultiplier = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Outlined.RoundedCorner,
                            title = "Card Roundness",
                            subtitle = "Adjust corner roundness of all media posters",
                            value = dock.cardRoundness,
                            valueRange = 0.2f..2.0f,
                            displayValue = String.format(Locale.US, "%.1f", dock.cardRoundness),
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(cardRoundness = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Outlined.Animation,
                            title = "Card Animation Duration",
                            subtitle = "Adjust card press and entrance timing speed",
                            value = dock.cardAnimationDurationMs.toFloat(),
                            valueRange = 60f..500f,
                            displayValue = "${dock.cardAnimationDurationMs}ms",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCanvasDock {
                                    it.copy(cardAnimationDurationMs = v.roundToInt())
                                }
                            }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Canvas & Dock",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }

    // Reorder Navigation Tabs Dialog
    if (showReorderDialog) {
        AlertDialog(
            onDismissRequest = { showReorderDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Reorder Navigation Tabs", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Visible Tabs", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    dock.visibleTabs.forEachIndexed { idx, tab ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Icon(tab.iconVector(), null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(tab.label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            IconButton(
                                onClick = { KestrelAtelierStore.moveVisibleTab(idx, idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = Color.White)
                            }
                            IconButton(
                                onClick = { KestrelAtelierStore.moveVisibleTab(idx, idx + 1) },
                                enabled = idx < dock.visibleTabs.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = Color.White)
                            }
                            if (!tab.isLockedVisible) {
                                IconButton(
                                    onClick = { KestrelAtelierStore.setTabEnabled(tab, false) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.VisibilityOff, "Hide tab", tint = Color(0xFFF87171))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("Hidden Tabs", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (dock.hiddenTabs.isEmpty()) {
                        Text(
                            "All tabs are currently visible.",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp
                        )
                    } else {
                        dock.hiddenTabs.forEach { tab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.03f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(tab.iconVector(), null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(tab.label, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { KestrelAtelierStore.setTabEnabled(tab, true) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Visibility, "Show tab", tint = accent)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReorderDialog = false }) {
                    Text("Done", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Component Gallery Dialog
    if (showGalleryDialog) {
        AlertDialog(
            onDismissRequest = { showGalleryDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Component Gallery", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("History Card Style", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    AtelierSegmentedBar(
                        options = AtelierResumeCardStyle.entries.map { it to it.label },
                        selected = dock.resumeCardStyle,
                        accent = accent,
                        onSelect = { style ->
                            KestrelAtelierStore.updateCanvasDock { it.copy(resumeCardStyle = style) }
                        }
                    )

                    Text("Featured Carousel", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    AtelierSegmentedBar(
                        options = AtelierCarouselStyle.entries.map { it to it.label },
                        selected = dock.carouselStyle,
                        accent = accent,
                        onSelect = { style ->
                            KestrelAtelierStore.updateCanvasDock { it.copy(carouselStyle = style) }
                        }
                    )

                    Text("Navigation Bar Style", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    AtelierSegmentedBar(
                        options = AtelierNavIndicatorStyle.entries.map { it to it.label },
                        selected = dock.navIndicatorStyle,
                        accent = accent,
                        onSelect = { style ->
                            KestrelAtelierStore.updateCanvasDock { it.copy(navIndicatorStyle = style) }
                        }
                    )

                    Text("Settings Tile Style", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    AtelierSegmentedBar(
                        options = AtelierRowTileStyle.entries.map { it to it.label },
                        selected = dock.rowTileStyle,
                        accent = accent,
                        onSelect = { style ->
                            KestrelAtelierStore.updateCanvasDock { it.copy(rowTileStyle = style) }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGalleryDialog = false }) {
                    Text("Done", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Tile Icon Shapes Dialog (All 14 M3 Expressive Shapes)
    if (showIconShapesDialog) {
        AlertDialog(
            onDismissRequest = { showIconShapesDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Tile Prefix Icon Shapes", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AtelierIconShape.entries.forEach { shapeOpt ->
                        val active = dock.tileIconShape == shapeOpt
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                                .clickable {
                                    KestrelAtelierStore.updateCanvasDock { it.copy(tileIconShape = shapeOpt) }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AtelierPrefixIcon(
                                icon = Icons.Outlined.Style,
                                accent = accent,
                                shapeOverride = shapeOpt
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(shapeOpt.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(shapeOpt.description, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconShapesDialog = false }) {
                    Text("Done", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
