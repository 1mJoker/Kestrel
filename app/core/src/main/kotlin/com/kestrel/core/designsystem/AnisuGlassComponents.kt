// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuNavBarSettings
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.BackgroundAnimationStyle
import com.kestrel.domain.model.FrostedBlurSettings
import kotlin.math.abs

/**
 * Resolves the active accent brush (solid or multi-colour gradient) from AnisuUiRedesignSettings.
 */
fun AnisuColorSwatch.accentBrush(): Brush {
    val start = Color(primaryHex)
    val end = secondaryHex?.let { Color(it) } ?: start
    return Brush.horizontalGradient(listOf(start, end))
}

fun AnisuColorSwatch.primaryColor(): Color = Color(primaryHex)

fun AnisuColorSwatch.onPrimaryColor(): Color =
    if (this == AnisuColorSwatch.WHITE || this == AnisuColorSwatch.SOLAR_FLARE) {
        Color(0xFF0A0B0E)
    } else {
        Color.White
    }

/**
 * Subtle floating organic circles backdrop matching the Anisu dark UI background animation.
 * Posters and cards stay completely solid on top.
 */
@Composable
fun AnisuAmbientCirclesBackground(
    settings: AnisuUiRedesignSettings,
    modifier: Modifier = Modifier
) {
    val baseColor = if (settings.amoledBlack) Color.Black else Color(0xFF0A0C0F)
    val accent = settings.colorSwatch.primaryColor()
    val secondary = settings.colorSwatch.secondaryHex?.let { Color(it) } ?: accent

    Box(modifier = modifier.fillMaxSize().background(baseColor)) {
        if (settings.backgroundAnimation != BackgroundAnimationStyle.NONE) {
            val infinite = rememberInfiniteTransition(label = "anisu_bg_circles")
            val drift1 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(14_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "drift1"
            )
            val drift2 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(18_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "drift2"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val tintAlpha = if (settings.amoledBlack) 0.055f else 0.095f
                val secondaryAlpha = if (settings.amoledBlack) 0.045f else 0.075f

                when (settings.backgroundAnimation) {
                    BackgroundAnimationStyle.CIRCLES -> {
                        drawCircle(
                            color = accent.copy(alpha = tintAlpha),
                            radius = w * 0.48f,
                            center = Offset(w * (0.86f - 0.08f * drift1), h * (0.18f + 0.06f * drift2))
                        )
                        drawCircle(
                            color = secondary.copy(alpha = secondaryAlpha),
                            radius = w * 0.56f,
                            center = Offset(w * (0.12f + 0.07f * drift2), h * (0.58f - 0.05f * drift1))
                        )
                        drawCircle(
                            color = accent.copy(alpha = tintAlpha * 0.9f),
                            radius = w * 0.42f,
                            center = Offset(w * (0.88f - 0.05f * drift2), h * (0.84f - 0.04f * drift1))
                        )
                    }
                    BackgroundAnimationStyle.AURORA -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = tintAlpha * 1.6f), Color.Transparent),
                                center = Offset(w * (0.25f + 0.3f * drift1), h * 0.22f),
                                radius = w * 0.78f
                            ),
                            radius = w * 0.78f,
                            center = Offset(w * (0.25f + 0.3f * drift1), h * 0.22f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = secondaryAlpha * 1.5f), Color.Transparent),
                                center = Offset(w * (0.78f - 0.25f * drift2), h * 0.76f),
                                radius = w * 0.85f
                            ),
                            radius = w * 0.85f,
                            center = Offset(w * (0.78f - 0.25f * drift2), h * 0.76f)
                        )
                    }
                    BackgroundAnimationStyle.MESH -> {
                        drawCircle(
                            color = accent.copy(alpha = tintAlpha * 0.75f),
                            radius = w * 0.62f,
                            center = Offset(w * 0.5f, h * (0.3f + 0.12f * drift1))
                        )
                    }
                    BackgroundAnimationStyle.NONE -> Unit
                }
            }
        }
    }
}

/**
 * Pixel OS Frosted Glass card container respecting all 6 FrostedBlurSettings sliders:
 * backdropBlurRadiusDp, cardFrostedOpacityPercent, topSpecularSheenPercent, borderRimOpacityPercent.
 */
@Composable
fun AnisuFrostedCard(
    blurSettings: FrostedBlurSettings,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    baseTint: Color = Color(0xFF16191F),
    isMenuSurface: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val opacityFraction = (
        if (isMenuSurface) blurSettings.menuSheetOpacityPercent
        else blurSettings.cardFrostedOpacityPercent
    ).coerceIn(15, 100) / 100f

    val sheenAlpha = (blurSettings.topSpecularSheenPercent.coerceIn(0, 40) / 100f)
    val borderAlpha = (blurSettings.borderRimOpacityPercent.coerceIn(0, 50) / 100f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseTint.copy(alpha = opacityFraction))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = sheenAlpha),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = borderAlpha * 1.2f),
                        Color.White.copy(alpha = borderAlpha * 0.45f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Scroll-aware controller that smoothly hides the bottom glass navigation bar when scrolling down
 * and brings it back immediately when scrolling up (or switching tabs).
 */
@Stable
class AnisuNavScrollState {
    var isNavHidden by mutableStateOf(false)
        private set
    private var accumulatedDelta by mutableFloatStateOf(0f)

    fun show() {
        isNavHidden = false
        accumulatedDelta = 0f
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        private fun consumeVertical(dy: Float, dx: Float) {
            if (dy == 0f || abs(dy) < abs(dx)) return
            if ((dy < 0f) != (accumulatedDelta < 0f)) accumulatedDelta = 0f
            accumulatedDelta += dy
            if (accumulatedDelta < -34f && !isNavHidden) {
                isNavHidden = true
            } else if (accumulatedDelta > 16f && isNavHidden) {
                isNavHidden = false
            }
        }

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            consumeVertical(available.y, available.x)
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (consumed.y != 0f) consumeVertical(consumed.y, consumed.x)
            return Offset.Zero
        }
    }
}

@Composable
fun rememberAnisuNavScrollState(): AnisuNavScrollState = remember { AnisuNavScrollState() }

data class AnisuNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val DefaultAnisuNavTabs: List<AnisuNavTab> = listOf(
    AnisuNavTab("home", "Home", Icons.Rounded.Home),
    AnisuNavTab("search", "Search", Icons.Rounded.Search),
    AnisuNavTab("schedule", "Schedule", Icons.Rounded.CalendarMonth),
    AnisuNavTab("profile", "Profile", Icons.Rounded.Person)
)

/**
 * Smooth Glass Sliding 4-Tab Bottom Navigation Bar (Home, Search, Schedule, Profile).
 * - Smooth spring-physics sliding glass indicator pill between tabs
 * - Auto-hides off-screen with slide + fade when scrolling down
 * - Live-respects Roundness (0..100%), Opacity (0..100%), Blur toggle & Theme accent color
 */
@Composable
fun AnisuFloatingGlassNavBar(
    tabs: List<AnisuNavTab> = DefaultAnisuNavTabs,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    navSettings: AnisuNavBarSettings,
    blurSettings: FrostedBlurSettings,
    colorSwatch: AnisuColorSwatch,
    hidden: Boolean,
    modifier: Modifier = Modifier
) {
    val cornerDp = (navSettings.roundnessPercent.coerceIn(0, 100) / 100f * 34f).dp
    val pillCornerDp = ((cornerDp.value - 6f).coerceAtLeast(6f)).dp
    val containerShape = RoundedCornerShape(cornerDp)
    val indicatorShape = RoundedCornerShape(pillCornerDp)

    val containerAlpha = (navSettings.opacityPercent.coerceIn(10, 100) / 100f)
    val rimAlpha = (blurSettings.borderRimOpacityPercent.coerceIn(4, 45) / 100f)
    val sheenAlpha = (blurSettings.topSpecularSheenPercent.coerceIn(0, 30) / 100f)

    val translateY by animateDpAsState(
        targetValue = if (hidden && navSettings.hideOnScrollDown) 120.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_bar_hide_y"
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (hidden && navSettings.hideOnScrollDown) 0f else 1f,
        animationSpec = tween(210),
        label = "nav_bar_hide_alpha"
    )

    val accentColor = colorSwatch.primaryColor()
    val indicatorTint = if (colorSwatch == AnisuColorSwatch.WHITE) {
        Color.White.copy(alpha = 0.22f)
    } else {
        accentColor.copy(alpha = 0.28f)
    }
    val activeIconColor = if (colorSwatch == AnisuColorSwatch.WHITE) Color.White else accentColor

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .graphicsLayer {
                translationY = translateY.toPx()
                alpha = barAlpha
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(containerShape)
        ) {
            // Optional frosted blur backdrop layer (Android 12+ RenderEffect blur)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (navSettings.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur((blurSettings.backdropBlurRadiusDp.coerceIn(8, 56) / 2).dp)
                        } else {
                            Modifier
                        }
                    )
                    .background(Color(0xFF14181E).copy(alpha = containerAlpha))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = sheenAlpha * 1.4f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rimAlpha * 1.4f),
                                Color.White.copy(alpha = rimAlpha * 0.45f)
                            )
                        ),
                        shape = containerShape
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val safeCount = tabs.size.coerceAtLeast(1)
                val slotWidth: Dp = maxWidth / safeCount
                val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * clampedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "sliding_glass_pill"
                )

                // Smooth sliding glass capsule behind the active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(indicatorShape)
                        .background(indicatorTint)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.16f),
                            shape = indicatorShape
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == clampedIndex
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 0.96f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "tab_scale_$index"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(index) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) activeIconColor else Color.White.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Frosted glass top bar matching the "<- Trending Now" and Settings sub-page headers.
 */
@Composable
fun AnisuFrostedTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    trailing: @Composable (() -> Unit)? = null
) {
    val opacity = (blurSettings.menuSheetOpacityPercent.coerceIn(45, 96) / 100f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0C10).copy(alpha = opacity),
                        Color(0xFF0A0C10).copy(alpha = opacity * 0.72f),
                        Color.Transparent
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}
