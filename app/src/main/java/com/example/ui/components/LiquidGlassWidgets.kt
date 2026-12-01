package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppInfo
import com.example.domain.model.IconStyleMode
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WeatherWidgetState
import com.example.ui.engine.LiquidGlassSurface
import com.example.ui.engine.frostedPillSurface
import com.example.ui.theme.FrostedWhite
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SilverMist
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClockTelemetryHeroWidget(
    use24HourClock: Boolean,
    showTelemetryPill: Boolean,
    telemetry: SystemTelemetry,
    isRenderingActive: Boolean,
    accentColor: Color,
    refractionIntensity: Float,
    shaderTime: Float,
    onClockClick: () -> Unit,
    onOpenIconPack: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    // Pause clock tick coroutine completely when launcher is inactive (Zero Idle Drain)
    LaunchedEffect(isRenderingActive) {
        if (!isRenderingActive) return@LaunchedEffect
        while (true) {
            now = LocalDateTime.now()
            val millisUntilNextMinute = ((60 - now.second) * 1000L).coerceIn(1000L, 60_000L)
            delay(millisUntilNextMinute)
        }
    }

    val timePattern = if (use24HourClock) "HH:mm" else "h:mm"
    val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
    val amPmText = if (use24HourClock) "" else now.format(DateTimeFormatter.ofPattern("a", Locale.getDefault()))
    val dateText = now.format(DateTimeFormatter.ofPattern("EEEE · MMM dd", Locale.getDefault())).uppercase(Locale.getDefault())

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("clock_hero_widget"),
        shape = RoundedCornerShape(28.dp),
        accentColor = accentColor,
        tintColor = Color(0x3210182C),
        refractionIntensity = refractionIntensity,
        shaderTime = shaderTime
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMist.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .frostedPillSurface(
                                shape = RoundedCornerShape(50),
                                fillColor = Color(0x28FFFFFF),
                                rimColor = accentColor.copy(alpha = 0.45f)
                            )
                            .clickable(onClick = onOpenIconPack)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("icon_pack_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Open Icon Pack Studio",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ICON PACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostedWhite
                        )
                    }

                    IconButton(
                        onClick = onOpenStudio,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .frostedPillSurface(shape = CircleShape, fillColor = Color(0x28FFFFFF))
                            .testTag("studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.open_theme_studio_cd),
                            tint = FrostedWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClockClick)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = FrostedWhite
                )
                if (amPmText.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = amPmText,
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
            }

            if (showTelemetryPill) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryMiniBadge(
                        icon = if (telemetry.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                        text = "${telemetry.batteryPercent}%",
                        tint = if (telemetry.isCharging) accentColor else SilverMist
                    )
                    TelemetryMiniBadge(
                        icon = Icons.Outlined.Wifi,
                        text = telemetry.networkLabel,
                        tint = SilverMist
                    )
                    Box(
                        modifier = Modifier
                            .frostedPillSurface(
                                shape = RoundedCornerShape(50),
                                fillColor = accentColor.copy(alpha = 0.14f),
                                rimColor = accentColor.copy(alpha = 0.45f)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isRenderingActive) {
                                stringResource(R.string.lifecycle_active)
                            } else {
                                stringResource(R.string.lifecycle_paused)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniBadge(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .frostedPillSurface(
                shape = RoundedCornerShape(50),
                fillColor = Color(0x28FFFFFF),
                rimColor = Color(0x30FFFFFF)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = FrostedWhite.copy(alpha = 0.90f)
        )
    }
}

@Composable
fun WeatherGlassWidget(
    weatherState: WeatherWidgetState,
    accentColor: Color,
    refractionIntensity: Float,
    shaderTime: Float,
    onRefreshClick: () -> Unit,
    onOpenCityPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenCityPicker)
            .testTag("weather_glass_widget"),
        shape = RoundedCornerShape(22.dp),
        accentColor = accentColor,
        tintColor = Color(0x2E111A30),
        refractionIntensity = refractionIntensity,
        shaderTime = shaderTime
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (weatherState) {
                is WeatherWidgetState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Cloud,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Syncing atmospheric data…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }
                }

                is WeatherWidgetState.Ready -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = weatherCodeToIcon(weatherState.weatherCode, weatherState.isDaytime),
                            contentDescription = weatherState.conditionLabel,
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${weatherState.temperatureCelsius}°C",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = FrostedWhite
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = weatherState.conditionLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${weatherState.cityName} · Wind ${weatherState.windSpeedKmh} km/h · ${weatherState.updatedTimeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is WeatherWidgetState.Unavailable -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cloud,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${weatherState.cityName} · Weather Offline",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostedWhite
                            )
                            Text(
                                text = "Tap to change city or refresh",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("weather_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.weather_refresh_cd),
                    tint = SilverMist,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun GlassSearchTriggerBar(
    accentColor: Color,
    refractionIntensity: Float,
    shaderTime: Float,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .clickable(onClick = onSearchClick)
            .testTag("home_search_bar"),
        shape = RoundedCornerShape(27.dp),
        accentColor = accentColor,
        tintColor = Color(0x32141E36),
        refractionIntensity = refractionIntensity,
        shaderTime = shaderTime
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.search_apps_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = SilverMist.copy(alpha = 0.85f),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "SWIPE ↑",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
        }
    }
}

@Composable
fun FloatingGlassDock(
    pinnedApps: List<AppInfo>,
    iconStyleMode: IconStyleMode,
    accentColor: Color,
    refractionIntensity: Float,
    shaderTime: Float,
    loadIcon: suspend (String) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenDrawerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("floating_glass_dock"),
        shape = RoundedCornerShape(30.dp),
        accentColor = accentColor,
        tintColor = Color(0x3D11192E),
        refractionIntensity = refractionIntensity,
        shaderTime = shaderTime
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pinnedApps.take(4).forEach { app ->
                MonochromeAppTile(
                    app = app,
                    iconStyleMode = iconStyleMode,
                    accentColor = accentColor,
                    loadIcon = loadIcon,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) },
                    iconSize = 50.dp,
                    showLabel = false,
                    modifier = Modifier.weight(1f)
                )
            }

            // Dedicated App Drawer Glass Pill Button
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenDrawerClick)
                    .padding(vertical = 6.dp)
                    .testTag("open_drawer_button"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .frostedPillSurface(
                            shape = RoundedCornerShape(18.dp),
                            fillColor = accentColor.copy(alpha = 0.22f),
                            rimColor = accentColor.copy(alpha = 0.65f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = stringResource(R.string.open_drawer_cd),
                        tint = FrostedWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun weatherCodeToIcon(code: Int, isDaytime: Boolean): ImageVector = when (code) {
    0, 1 -> if (isDaytime) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
    2, 3, 45, 48 -> Icons.Outlined.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Outlined.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Outlined.AcUnit
    95, 96, 99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}
