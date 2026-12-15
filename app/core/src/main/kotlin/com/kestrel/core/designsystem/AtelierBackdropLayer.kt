// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.kestrel.core.R
import com.kestrel.core.preferences.AtelierBrightness
import com.kestrel.core.preferences.AtelierChromaOrigin
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlin.random.Random

/**
 * Resolves the active accent color from KestrelAtelierStore while preserving
 * Kestrel's native color palette when NATIVE_KESTREL is selected.
 */
@Composable
fun rememberAtelierAccentColor(settings: AnisuUiRedesignSettings): Color {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    return remember(chroma.chromaOrigin, chroma.customAccentHex, settings.colorSwatch) {
        when (chroma.chromaOrigin) {
            AtelierChromaOrigin.NATIVE_KESTREL -> settings.colorSwatch.primaryColor()
            AtelierChromaOrigin.WALLPAPER_DYNAMIC -> Color(0xFF58C4F6)
            AtelierChromaOrigin.CUSTOM_SWATCH -> parseAccentHex(
                chroma.customAccentHex,
                fallback = settings.colorSwatch.primaryColor()
            )
        }
    }
}

/**
 * Full-screen Kestrel background renderer combining:
 * 1) Existing AnisuAmbientCirclesBackground when Liquid Wallpaper is off
 * 2) The user's provided sky-ocean wallpaper (R.drawable.kestrel_sky_backdrop) or custom URI
 *    at full native quality when Liquid Glass is active
 * 3) Contrast-preserving readability scrim (lighter when Retain Original Color is enabled)
 * 4) True Pitch-Black OLED override and GPU Film Grain texture overlay
 */
@Composable
fun AtelierBackdropLayer(
    settings: AnisuUiRedesignSettings,
    dynamicTintColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val canvasDock = atelier.canvasDock
    val context = LocalContext.current
    val accent = rememberAtelierAccentColor(settings)
    val isLight = chroma.brightness == AtelierBrightness.DAYLIGHT

    Box(modifier = modifier.fillMaxSize()) {
        if (chroma.oledBlack && !chroma.liquidGlassEnabled && !isLight) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        } else if (!chroma.liquidGlassEnabled) {
            if (isLight) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF3F5F8)))
            } else {
                AnisuAmbientCirclesBackground(
                    settings = settings.copy(amoledBlack = chroma.oledBlack),
                    dynamicTintColor = dynamicTintColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Liquid Glass Background Layer: preserves crisp original quality of provided image
            val blurDp = ((canvasDock.blurMultiplier - 1.0f).coerceAtLeast(0f) * 6f).dp
            val imageModifier = Modifier
                .fillMaxSize()
                .then(if (blurDp > 0.5.dp) Modifier.blur(blurDp) else Modifier)

            if (chroma.customWallpaperUri.isNotBlank()) {
                val request = remember(chroma.customWallpaperUri) {
                    ImageRequest.Builder(context)
                        .data(Uri.parse(chroma.customWallpaperUri))
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Custom Kestrel background wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            } else if (chroma.useBundledSkyWallpaper) {
                Image(
                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                    contentDescription = "Kestrel sky observatory background",
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            } else {
                AnisuAmbientCirclesBackground(
                    settings = settings,
                    dynamicTintColor = dynamicTintColor,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Readability & contrast scrim: preserves original wallpaper vibrance when Retain Original Color is ON
            val topScrim = when {
                isLight -> Color.White.copy(alpha = if (chroma.retainOriginalWallpaperColor) 0.52f else 0.72f)
                chroma.oledBlack -> Color.Black.copy(alpha = if (chroma.retainOriginalWallpaperColor) 0.58f else 0.78f)
                chroma.retainOriginalWallpaperColor -> Color(0xFF060910).copy(alpha = 0.42f)
                else -> Color(0xFF070A12).copy(alpha = 0.66f)
            }
            val midScrim = when {
                isLight -> Color(0xFFF4F6FA).copy(alpha = if (chroma.retainOriginalWallpaperColor) 0.64f else 0.80f)
                chroma.oledBlack -> Color.Black.copy(alpha = if (chroma.retainOriginalWallpaperColor) 0.74f else 0.88f)
                chroma.retainOriginalWallpaperColor -> Color(0xFF070A11).copy(alpha = 0.54f)
                else -> Color(0xFF090C14).copy(alpha = 0.76f)
            }
            val bottomScrim = when {
                isLight -> Color(0xFFF2F4F8).copy(alpha = 0.84f)
                chroma.oledBlack -> Color.Black.copy(alpha = 0.94f)
                chroma.retainOriginalWallpaperColor -> Color(0xFF06080E).copy(alpha = 0.74f)
                else -> Color(0xFF080A10).copy(alpha = 0.88f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to topScrim,
                            0.48f to midScrim,
                            1.0f to bottomScrim
                        )
                    )
            )

            // Optional theme tint wash when Retain Original Color is OFF
            if (!chroma.retainOriginalWallpaperColor) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(accent.copy(alpha = 0.09f))
                )
            }
        }

        // Ambient Bloom radial highlight
        if (chroma.bloomEnabled && canvasDock.glowMultiplier > 0.05f) {
            val glowAlpha = (0.14f * canvasDock.glowMultiplier).coerceIn(0f, 0.30f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.14f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.82f, size.height * 0.14f)
                )
            }
        }

        // Subtle Analog Film Grain Texture Overlay
        if (chroma.grainEnabled) {
            val grainPoints = remember {
                val rng = Random(4207)
                List(900) { Offset(rng.nextFloat(), rng.nextFloat()) }
            }
            val grainAlpha = chroma.grainLevel.alpha
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotColor = if (isLight) Color.Black.copy(alpha = grainAlpha) else Color.White.copy(alpha = grainAlpha)
                val w = size.width
                val h = size.height
                grainPoints.forEach { pt ->
                    drawCircle(
                        color = dotColor,
                        radius = 1.15f,
                        center = Offset(pt.x * w, pt.y * h)
                    )
                }
            }
        }
    }
}
