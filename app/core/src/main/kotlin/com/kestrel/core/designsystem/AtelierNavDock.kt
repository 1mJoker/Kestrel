// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.AtelierDockLayout
import com.kestrel.core.preferences.AtelierDockTabId
import com.kestrel.core.preferences.AtelierNavIndicatorStyle
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings

fun AtelierDockTabId.iconVector(): ImageVector = when (this) {
    AtelierDockTabId.HOME -> Icons.Rounded.Home
    AtelierDockTabId.SEARCH -> Icons.Rounded.Search
    AtelierDockTabId.READER -> Icons.Rounded.AutoStories
    AtelierDockTabId.SCHEDULE -> Icons.Rounded.CalendarMonth
    AtelierDockTabId.PROFILE -> Icons.Rounded.Person
    AtelierDockTabId.EXTENSIONS -> Icons.Rounded.Extension
    AtelierDockTabId.IPTV -> Icons.Rounded.LiveTv
    AtelierDockTabId.MUSIC -> Icons.Rounded.MusicNote
}

fun AtelierDockTabId.toAnisuNavTab(): AnisuNavTab = AnisuNavTab(
    route = routeKey,
    label = label,
    icon = iconVector()
)

/**
 * Renders the user-configured Kestrel navigation dock:
 * - Honors visibleTabs ordering and optional Extensions / IPTV / Music visibility (hidden by default)
 * - Supports Dynamic Pill (selected tab expands with label) or Kestrel's native AnisuFloatingGlassNavBar
 * - Honors Translucent Nav, Bottom Horizontal Margin, and Radius Multiplier
 */
@Composable
fun AtelierConfigurableNavBar(
    selectedTab: AtelierDockTabId,
    onSelectTab: (AtelierDockTabId) -> Unit,
    settings: AnisuUiRedesignSettings,
    hidden: Boolean,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val visibleTabs = dock.visibleTabs
    if (visibleTabs.isEmpty()) return

    val selectedIndex = visibleTabs.indexOf(selectedTab).coerceAtLeast(0)
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    // When Classic Dock is chosen, delegate directly to Kestrel's elastic AnisuFloatingGlassNavBar
    if (dock.navIndicatorStyle == AtelierNavIndicatorStyle.CLASSIC_DOCK) {
        val navTabs = remember(visibleTabs) { visibleTabs.map { it.toAnisuNavTab() } }
        AnisuFloatingGlassNavBar(
            tabs = navTabs,
            selectedIndex = selectedIndex,
            onSelectTab = { idx ->
                visibleTabs.getOrNull(idx)?.let(onSelectTab)
            },
            navSettings = settings.navBar.copy(
                opacityPercent = if (dock.translucentNav) 55 else 92
            ),
            blurSettings = settings.frostedBlur,
            colorSwatch = settings.colorSwatch,
            hidden = hidden,
            modifier = modifier.padding(horizontal = (dock.bottomNavMarginDp * 0.35f).dp)
        )
        return
    }

    // Dynamic Pill Dock: selected tab expands to reveal its label, others stay compact icons
    val haptic = LocalHapticFeedback.current
    val horizontalInset by animateDpAsState(
        targetValue = if (dock.dockLayout == AtelierDockLayout.LEGACY) {
            (dock.bottomNavMarginDp * 0.45f).coerceIn(8f, 44f).dp
        } else {
            (dock.bottomNavMarginDp * 0.65f).coerceIn(12f, 56f).dp
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "dock_inset"
    )
    val cornerDp = (28f * dock.radiusMultiplier).coerceIn(12f, 36f).dp
    val surfaceAlpha = if (dock.translucentNav) 0.70f else 0.95f

    AnimatedVisibility(visible = !hidden, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = horizontalInset, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(cornerDp))
                    .background(Color(0xFF10131A).copy(alpha = surfaceAlpha))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (dock.translucentNav) 0.16f else 0.09f),
                        shape = RoundedCornerShape(cornerDp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                visibleTabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) accent else Color.Transparent,
                        label = "pill_bg_${tab.routeKey}"
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (isSelected) onAccent else Color.White.copy(alpha = 0.68f),
                        label = "pill_tint_${tab.routeKey}"
                    )

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                            .padding(horizontal = if (isSelected) 16.dp else 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.iconVector(),
                            contentDescription = tab.label,
                            tint = contentTint,
                            modifier = Modifier.size(21.dp)
                        )
                        AnimatedVisibility(visible = isSelected) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = tab.label,
                                    color = contentTint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
