package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.CitySearchResult
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.ui.theme.FrostedWhite
import com.example.ui.theme.GlassSurfaceBase
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStudioSheet(
    preferences: LauncherPreferences,
    cityResults: List<CitySearchResult>,
    isSearchingCity: Boolean,
    onSelectScene: (AnimeBackdropScene) -> Unit,
    onSelectIconStyle: (IconStyleMode) -> Unit,
    onBlurChange: (Float) -> Unit,
    onRefractionChange: (Float) -> Unit,
    onToggle24HourClock: (Boolean) -> Unit,
    onToggleWeatherWidget: (Boolean) -> Unit,
    onToggleTelemetryPill: (Boolean) -> Unit,
    onToggleAnimateShaders: (Boolean) -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onSetDefaultHome: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cityQuery by remember { mutableStateOf("") }
    val accentColor = preferences.backdropScene.accentHex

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
                .testTag("theme_studio_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.theme_studio_title),
                style = MaterialTheme.typography.headlineMedium,
                color = FrostedWhite
            )

            // 1. Anime Backdrop Scenes
            StudioSectionHeader("Anime Atmosphere Shader")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimeBackdropScene.entries.chunked(2).forEach { rowScenes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowScenes.forEach { scene ->
                            val selected = scene == preferences.backdropScene
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(scene.primaryHex, scene.horizonHex)
                                        )
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 0.8.dp,
                                        color = if (selected) scene.accentHex else Color(0x30FFFFFF),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectScene(scene) }
                                    .padding(12.dp)
                                    .testTag("scene_option_${scene.name}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(scene.accentHex)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = scene.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FrostedWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = scene.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMist.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Icon Style Modes
            StudioSectionHeader("Icon Pack Aesthetic")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStyleMode.entries.forEach { mode ->
                    val selected = mode == preferences.iconStyleMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accentColor.copy(alpha = 0.14f) else GlassSurfaceBase)
                            .border(
                                width = if (selected) 1.2.dp else 0.7.dp,
                                color = if (selected) accentColor else Color(0x26FFFFFF),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectIconStyle(mode) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("icon_style_${mode.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = FrostedWhite
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist
                            )
                        }
                    }
                }
            }

            // 3. Liquid Glass Engine Tuning
            StudioSectionHeader("Liquid Glass Refraction & Blur")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassSurfaceBase)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Specular Refraction", style = MaterialTheme.typography.bodyMedium, color = FrostedWhite)
                    Text("${(preferences.refractionIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = accentColor)
                }
                Slider(
                    value = preferences.refractionIntensity,
                    onValueChange = onRefractionChange,
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Drawer Backdrop Blur", style = MaterialTheme.typography.bodyMedium, color = FrostedWhite)
                    Text("${preferences.glassBlurDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = accentColor)
                }
                Slider(
                    value = preferences.glassBlurDp,
                    onValueChange = onBlurChange,
                    valueRange = 0f..24f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor
                    )
                )
            }

            // 4. Weather City Selector
            StudioSectionHeader("Weather Location (${preferences.weatherCityName})")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassSurfaceBase)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it },
                    placeholder = { Text("Search city (e.g., Kyoto, Seoul, London)") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onSearchCities(cityQuery) }) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search city",
                                tint = accentColor
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color(0x36FFFFFF),
                        focusedTextColor = FrostedWhite,
                        unfocusedTextColor = FrostedWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isSearchingCity) {
                    Text(
                        text = "Searching cities…",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist
                    )
                }

                cityResults.forEach { result ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectCity(result)
                                cityQuery = ""
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = result.formattedName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostedWhite
                        )
                    }
                }
            }

            // 5. Widget & Power Toggles
            StudioSectionHeader("Widgets & Zero-Drain Engine")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassSurfaceBase)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                StudioSwitchRow("24-Hour Clock", preferences.use24HourClock, accentColor, onToggle24HourClock)
                StudioSwitchRow("Live Weather Capsule", preferences.showWeatherWidget, accentColor, onToggleWeatherWidget)
                StudioSwitchRow("Battery & Network Telemetry", preferences.showTelemetryPill, accentColor, onToggleTelemetryPill)
                StudioSwitchRow("Animate AGSL Shaders", preferences.animateShaders, accentColor, onToggleAnimateShaders)
            }

            // 6. Default Launcher Action
            Button(
                onClick = onSetDefaultHome,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("set_default_launcher_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Home,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.set_default_launcher),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun StudioSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MutedSlate
    )
}

@Composable
private fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = FrostedWhite
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accentColor
            )
        )
    }
}
