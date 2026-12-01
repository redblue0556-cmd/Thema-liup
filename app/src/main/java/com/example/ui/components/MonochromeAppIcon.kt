package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppInfo
import com.example.domain.model.IconStyleMode
import com.example.ui.engine.LiquidGlassIconProcessor
import com.example.ui.theme.FrostedWhite
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.GlassRimShadow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders an installed application icon inside a frosted Liquid Glass squircle frame,
 * or transforms it via [LiquidGlassIconProcessor] into a 3D dark metallic glass icon
 * with glossy diagonal reflections and a clean white minimalist glyph.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MonochromeAppTile(
    app: AppInfo,
    iconStyleMode: IconStyleMode,
    accentColor: Color,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 54.dp,
    showLabel: Boolean = true,
    isPinnedBadge: Boolean = false
) {
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.componentKey,
        key2 = iconStyleMode
    ) {
        val raw = loadIcon(app.componentKey)
        value = if (raw != null && iconStyleMode == IconStyleMode.LIQUID_GLASS_3D) {
            withContext(Dispatchers.Default) {
                LiquidGlassIconProcessor.processImageBitmap(raw)
            }
        } else {
            raw
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "app_icon_press_scale"
    )

    val colorFilter = remember(iconStyleMode, accentColor) {
        buildIconColorFilter(iconStyleMode, accentColor)
    }

    val tileShape = RoundedCornerShape(18.dp)
    val rimBrush = remember(iconStyleMode, accentColor, isPinnedBadge) {
        Brush.linearGradient(
            colors = listOf(
                if (isPinnedBadge) accentColor.copy(alpha = 0.72f) else GlassRimBright.copy(alpha = 0.45f),
                GlassRimShadow
            )
        )
    }

    val containerBg = remember(iconStyleMode) {
        when (iconStyleMode) {
            IconStyleMode.LIQUID_GLASS_3D -> Color.Transparent
            IconStyleMode.MONOCHROME_FROST -> Color(0x2EFFFFFF)
            IconStyleMode.MONOCHROME_NOIR -> Color(0x90070A12)
            IconStyleMode.TINTED_GLASS -> Color(0x30141C32)
            IconStyleMode.ORIGINAL -> Color(0x26121A2E)
        }
    }

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true, color = accentColor),
                role = Role.Button,
                onClickLabel = "Launch ${app.label}",
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val frameModifier = if (iconStyleMode == IconStyleMode.LIQUID_GLASS_3D) {
            Modifier.size(iconSize + 4.dp)
        } else {
            Modifier
                .size(iconSize)
                .clip(tileShape)
                .background(containerBg)
                .border(width = 0.9.dp, brush = rimBrush, shape = tileShape)
                .padding(if (iconStyleMode == IconStyleMode.ORIGINAL) 6.dp else 10.dp)
        }

        Box(
            modifier = frameModifier,
            contentAlignment = Alignment.Center
        ) {
            val loaded = iconBitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = app.label,
                    tint = FrostedWhite.copy(alpha = 0.72f),
                    modifier = Modifier.size(iconSize * 0.45f)
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium,
                color = FrostedWhite.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun buildIconColorFilter(mode: IconStyleMode, accentColor: Color): ColorFilter? {
    return when (mode) {
        IconStyleMode.LIQUID_GLASS_3D,
        IconStyleMode.ORIGINAL -> null
        IconStyleMode.MONOCHROME_FROST -> {
            val matrix = ColorMatrix().apply {
                setToSaturation(0f)
                val contrast = 1.15f
                val brightness = 38f
                val lift = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, brightness,
                        0f, contrast, 0f, 0f, brightness,
                        0f, 0f, contrast, 0f, brightness,
                        0f, 0f, 0f, 0.94f, 0f
                    )
                )
                timesAssign(lift)
            }
            ColorFilter.colorMatrix(matrix)
        }
        IconStyleMode.MONOCHROME_NOIR -> {
            val matrix = ColorMatrix().apply {
                setToSaturation(0f)
                val dark = ColorMatrix(
                    floatArrayOf(
                        0.68f, 0f, 0f, 0f, -15f,
                        0f, 0.70f, 0f, 0f, -15f,
                        0f, 0f, 0.76f, 0f, -8f,
                        0f, 0f, 0f, 0.92f, 0f
                    )
                )
                timesAssign(dark)
            }
            ColorFilter.colorMatrix(matrix)
        }
        IconStyleMode.TINTED_GLASS -> {
            val matrix = ColorMatrix().apply {
                setToSaturation(0.15f)
                val tint = ColorMatrix(
                    floatArrayOf(
                        0.65f + accentColor.red * 0.45f, 0f, 0f, 0f, 12f,
                        0f, 0.65f + accentColor.green * 0.45f, 0f, 0f, 12f,
                        0f, 0f, 0.65f + accentColor.blue * 0.45f, 0f, 16f,
                        0f, 0f, 0f, 0.95f, 0f
                    )
                )
                timesAssign(tint)
            }
            ColorFilter.colorMatrix(matrix)
        }
    }
}
