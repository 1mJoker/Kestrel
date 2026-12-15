// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AuraToggleSwitch
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.AtelierRowTileStyle
import com.kestrel.core.preferences.KestrelAtelierStore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun atelierPrefixShape(
    iconShape: AtelierIconShape,
    tileStyle: AtelierRowTileStyle
): Shape {
    val resolved = if (iconShape == AtelierIconShape.DEFAULT) {
        if (tileStyle == AtelierRowTileStyle.EXPRESSIVE) AtelierIconShape.CIRCLE
        else AtelierIconShape.ROUNDED_SQUARE
    } else {
        iconShape
    }
    return when (resolved) {
        AtelierIconShape.CIRCLE -> CircleShape
        AtelierIconShape.ROUNDED_SQUARE -> RoundedCornerShape(11.dp)
        AtelierIconShape.SLANTED_SQUARE -> GenericShape { size: Size, _ ->
            moveTo(size.width * 0.16f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width * 0.84f, size.height)
            lineTo(0f, size.height)
            close()
        }
        AtelierIconShape.ARCH -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        AtelierIconShape.SEMI_CIRCLE -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        AtelierIconShape.OVAL -> GenericShape { size: Size, _ ->
            addOval(androidx.compose.ui.geometry.Rect(0f, size.height * 0.14f, size.width, size.height * 0.86f))
        }
        AtelierIconShape.TRIANGLE -> GenericShape { size: Size, _ ->
            moveTo(size.width * 0.5f, size.height * 0.06f)
            lineTo(size.width * 0.94f, size.height * 0.90f)
            lineTo(size.width * 0.06f, size.height * 0.90f)
            close()
        }
        AtelierIconShape.ARROW -> GenericShape { size: Size, _ ->
            moveTo(size.width * 0.5f, size.height * 0.04f)
            lineTo(size.width * 0.95f, size.height * 0.52f)
            lineTo(size.width * 0.72f, size.height * 0.52f)
            lineTo(size.width * 0.72f, size.height * 0.96f)
            lineTo(size.width * 0.28f, size.height * 0.96f)
            lineTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.05f, size.height * 0.52f)
            close()
        }
        AtelierIconShape.FAN -> RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
        AtelierIconShape.DIAMOND -> GenericShape { size: Size, _ ->
            moveTo(size.width * 0.5f, 0f)
            lineTo(size.width, size.height * 0.5f)
            lineTo(size.width * 0.5f, size.height)
            lineTo(0f, size.height * 0.5f)
            close()
        }
        AtelierIconShape.CLAM_SHELL -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
        AtelierIconShape.PENTAGON -> GenericShape { size: Size, _ ->
            val cx = size.width * 0.5f
            val cy = size.height * 0.52f
            val r = size.width * 0.46f
            for (i in 0 until 5) {
                val angle = -PI / 2.0 + i * (2.0 * PI / 5.0)
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        AtelierIconShape.GEM -> GenericShape { size: Size, _ ->
            moveTo(size.width * 0.24f, size.height * 0.08f)
            lineTo(size.width * 0.76f, size.height * 0.08f)
            lineTo(size.width * 0.96f, size.height * 0.40f)
            lineTo(size.width * 0.50f, size.height * 0.95f)
            lineTo(size.width * 0.04f, size.height * 0.40f)
            close()
        }
        else -> CircleShape
    }
}

@Composable
fun AtelierSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = Color.White.copy(alpha = 0.52f),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 6.dp)
    )
}

@Composable
fun AtelierCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val isExpressive = dock.rowTileStyle == AtelierRowTileStyle.EXPRESSIVE
    val corner = (22f * dock.radiusMultiplier).coerceIn(10f, 30f).dp
    val surfaceColor = when {
        atelier.chroma.oledBlack -> Color(0xFF0A0B0F).copy(alpha = if (atelier.chroma.liquidGlassEnabled) 0.72f else 0.96f)
        atelier.chroma.liquidGlassEnabled -> Color(0xFF12151E).copy(alpha = 0.64f)
        else -> Color(0xFF151821).copy(alpha = 0.92f)
    }

    if (isExpressive) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(corner))
                .background(surfaceColor)
                .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(corner)),
            content = content
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Transparent),
            content = content
        )
    }
}

@Composable
fun AtelierPrefixIcon(
    icon: ImageVector,
    accent: Color,
    shapeOverride: AtelierIconShape? = null
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val shape = atelierPrefixShape(
        iconShape = shapeOverride ?: atelier.canvasDock.tileIconShape,
        tileStyle = atelier.canvasDock.rowTileStyle
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AtelierRowDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
}

@Composable
fun AtelierNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AtelierPrefixIcon(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f)
        )
    }
}

@Composable
fun AtelierToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AtelierPrefixIcon(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        AuraToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accentColor = accent
        )
    }
}

@Composable
fun AtelierSliderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    displayValue: String,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AtelierPrefixIcon(icon = icon, accent = accent)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = displayValue,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
fun <T> AtelierSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    accent: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = computeOnAccent(accent)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) accent else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) onAccent else Color.White.copy(alpha = 0.72f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
