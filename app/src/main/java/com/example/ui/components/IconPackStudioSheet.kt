package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.iconpack.IconPackCatalog
import com.example.data.iconpack.SupportedExternalLauncher
import com.example.domain.model.AppInfo
import com.example.domain.model.WallpaperTarget
import com.example.ui.engine.LiquidGlassIconProcessor
import com.example.ui.theme.FrostedWhite
import com.example.ui.theme.GlassSurfaceBase
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interactive Icon Pack Companion Studio displaying:
 * 1. The 3-layer Vector XML anatomy (`iconback` + white glyph + `iconupon`).
 * 2. The 12 built-in dark liquid glass vector icons (`ic_pack_*`).
 * 3. Live programmatic masking lab on real installed device apps via [LiquidGlassIconProcessor].
 * 4. One-tap Apply actions for Nova, Lawnchair, Smart, Action, and Niagara launchers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackStudioSheet(
    sampleInstalledApps: List<AppInfo>,
    accentColor: Color,
    wallpaperStatusMessage: String?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onApplyWallpaper: (WallpaperTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var cornerRatio by remember { mutableFloatStateOf(0.28f) }
    var glossIntensity by remember { mutableFloatStateOf(0.90f) }
    var metallicDepth by remember { mutableFloatStateOf(0.35f) }
    var pureWhiteGlyph by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val maskOptions = remember(cornerRatio, glossIntensity, metallicDepth, pureWhiteGlyph) {
        LiquidGlassIconProcessor.GlassMaskOptions(
            outputSizePx = 192,
            glyphScale = 0.58f,
            cornerRadiusRatio = cornerRatio,
            glossIntensity = glossIntensity,
            metallicDepth = metallicDepth,
            pureWhiteGlyph = pureWhiteGlyph
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = FrostedWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("icon_pack_studio_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Liquid Glass Icon Pack & Wallpaper",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostedWhite
                    )
                    Text(
                        text = "Only changes the crystal glass look — keeps placed app layout untouched",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist
                    )
                }
            }

            // 0. Quick Apply Wallpaper Only (Preserves existing phone layout)
            SectionLabel("Apply Anime Wallpaper Only (Layout Untouched)")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassSurfaceBase)
                    .border(0.8.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTarget.entries.forEach { target ->
                        Button(
                            onClick = { onApplyWallpaper(target) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor.copy(alpha = 0.22f),
                                contentColor = FrostedWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = target.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (wallpaperStatusMessage != null) {
                    Text(
                        text = wallpaperStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }

            // 1. 3-Layer Masking Anatomy
            SectionLabel("XML Masking Pipeline (appfilter.xml)")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassSurfaceBase)
                    .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnatomyLayerPreview(R.drawable.icon_back_liquid_glass, "Backplate")
                Text("+", color = MutedSlate, style = MaterialTheme.typography.titleMedium)
                AnatomyLayerPreview(R.drawable.ic_glass_camera, "White Glyph")
                Text("+", color = MutedSlate, style = MaterialTheme.typography.titleMedium)
                AnatomyLayerPreview(R.drawable.icon_upon_specular, "Gloss Rim")
                Text("=", color = accentColor, style = MaterialTheme.typography.titleMedium)
                AnatomyLayerPreview(R.drawable.ic_pack_camera, "3D Glass")
            }

            // 2. Built-in Minimalist White Vector Icons
            SectionLabel("Built-In Vector Glyphs (${IconPackCatalog.builtInIcons.size})")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassSurfaceBase)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconPackCatalog.builtInIcons.chunked(4).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowIcons.forEach { item ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(item.drawableRes),
                                    contentDescription = item.label,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 3. Live Dynamic Masking Lab on Device Apps
            if (sampleInstalledApps.isNotEmpty()) {
                SectionLabel("Live Programmatic Masking Lab")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassSurfaceBase)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        sampleInstalledApps.take(4).forEach { app ->
                            val maskedBitmap by produceState<ImageBitmap?>(
                                initialValue = null,
                                key1 = app.componentKey,
                                key2 = maskOptions
                            ) {
                                val raw = loadIcon(app.componentKey)
                                value = if (raw != null) {
                                    withContext(Dispatchers.Default) {
                                        LiquidGlassIconProcessor.processImageBitmap(raw, maskOptions)
                                    }
                                } else null
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (maskedBitmap != null) {
                                    Image(
                                        bitmap = maskedBitmap!!,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(56.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Box(modifier = Modifier.size(56.dp))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    LabSliderRow(
                        label = "Corner Radius",
                        valueText = "${(cornerRatio * 100).toInt()}%",
                        value = cornerRatio,
                        range = 0.12f..0.42f,
                        accentColor = accentColor,
                        onValueChange = { cornerRatio = it }
                    )
                    LabSliderRow(
                        label = "Specular Gloss",
                        valueText = "${(glossIntensity * 100).toInt()}%",
                        value = glossIntensity,
                        range = 0.1f..1.0f,
                        accentColor = accentColor,
                        onValueChange = { glossIntensity = it }
                    )
                    LabSliderRow(
                        label = "Metallic Depth",
                        valueText = "${(metallicDepth * 100).toInt()}%",
                        value = metallicDepth,
                        range = 0.2f..1.0f,
                        accentColor = accentColor,
                        onValueChange = { metallicDepth = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pure White Minimalist Glyph",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostedWhite
                        )
                        Switch(
                            checked = pureWhiteGlyph,
                            onCheckedChange = { pureWhiteGlyph = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = accentColor
                            )
                        )
                    }
                }
            }

            // 4. Apply to External Launchers
            SectionLabel("Apply to Third-Party Launchers")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SupportedExternalLauncher.entries.forEach { launcher ->
                    val installed = remember(launcher) {
                        IconPackCatalog.isLauncherInstalled(context, launcher)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassSurfaceBase)
                            .border(
                                width = 0.8.dp,
                                color = if (installed) accentColor.copy(alpha = 0.55f) else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                val applied = IconPackCatalog.applyToLauncher(context, launcher)
                                statusMessage = if (applied) {
                                    "Opened ${launcher.displayName} icon pack settings."
                                } else {
                                    "${launcher.displayName} is not installed. Select \"Liquid Glass\" inside any compatible launcher's Icon Pack settings."
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("apply_launcher_${launcher.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (installed) Icons.Outlined.CheckCircle else Icons.Outlined.Layers,
                                contentDescription = null,
                                tint = if (installed) accentColor else MutedSlate,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = launcher.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FrostedWhite
                                )
                                Text(
                                    text = if (installed) "Installed · Tap to apply" else "Not installed on device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (installed) accentColor else MutedSlate
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = SilverMist,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MutedSlate
    )
}

@Composable
private fun AnatomyLayerPreview(drawableRes: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = label,
            modifier = Modifier.size(46.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SilverMist
        )
    }
}

@Composable
private fun LabSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = FrostedWhite)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = accentColor)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            )
        )
    }
}
