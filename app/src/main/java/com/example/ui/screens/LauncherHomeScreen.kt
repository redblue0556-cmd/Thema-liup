package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimeBackdropCanvas
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.ClockTelemetryHeroWidget
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.GlassSearchTriggerBar
import com.example.ui.components.IconPackStudioSheet
import com.example.ui.components.ThemeStudioSheet
import com.example.ui.components.WeatherGlassWidget
import com.example.ui.engine.LiquidGlassRenderer
import com.example.ui.viewmodel.LauncherViewModel

@Composable
fun LauncherHomeScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences
    val accentColor = prefs.backdropScene.accentHex

    val shaderTime by LiquidGlassRenderer.rememberLifecycleAwareShaderTime(
        isRenderingActive = uiState.isRenderingActive,
        animateShaders = prefs.animateShaders
    )

    // A Home Launcher must gracefully absorb system Back presses on the home workspace.
    BackHandler(enabled = true) {
        when {
            uiState.isIconPackStudioOpen -> viewModel.closeIconPackStudio()
            uiState.isStudioOpen -> viewModel.closeThemeStudio()
            uiState.isDrawerOpen -> viewModel.closeDrawer()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uiState.isDrawerOpen, uiState.isStudioOpen, uiState.isIconPackStudioOpen) {
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (!uiState.isDrawerOpen && !uiState.isStudioOpen && !uiState.isIconPackStudioOpen && accumulatedDrag < -72f) {
                            viewModel.openDrawer(focusSearch = false)
                            accumulatedDrag = 0f
                        }
                    }
                )
            }
            .testTag("launcher_root")
    ) {
        // Layer 0: Programmatic Zero-Asset AGSL Anime Sky & Sakura Backdrop
        AnimeBackdropCanvas(
            scene = prefs.backdropScene,
            shaderTime = shaderTime,
            blurStrengthDp = prefs.glassBlurDp,
            isDrawerOpen = uiState.isDrawerOpen
        )

        // Layer 1: Minimalist Home Workspace (Widgets + Breathing Room + Floating Glass Dock)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClockTelemetryHeroWidget(
                        use24HourClock = prefs.use24HourClock,
                        showTelemetryPill = prefs.showTelemetryPill,
                        telemetry = uiState.telemetry,
                        isRenderingActive = uiState.isRenderingActive,
                        accentColor = accentColor,
                        refractionIntensity = prefs.refractionIntensity,
                        shaderTime = shaderTime,
                        onClockClick = viewModel::openSystemClock,
                        onOpenIconPack = viewModel::openIconPackStudio,
                        onOpenStudio = viewModel::openThemeStudio
                    )

                    if (prefs.showWeatherWidget) {
                        WeatherGlassWidget(
                            weatherState = uiState.weatherState,
                            accentColor = accentColor,
                            refractionIntensity = prefs.refractionIntensity,
                            shaderTime = shaderTime,
                            onRefreshClick = viewModel::refreshWeather,
                            onOpenCityPicker = viewModel::openThemeStudio
                        )
                    }

                    GlassSearchTriggerBar(
                        accentColor = accentColor,
                        refractionIntensity = prefs.refractionIntensity,
                        shaderTime = shaderTime,
                        onSearchClick = { viewModel.openDrawer(focusSearch = true) }
                    )
                }

                // Bottom breathing space showcases the anime sky/torii/sakura shader art
                Spacer(modifier = Modifier.weight(1f))

                FloatingGlassDock(
                    pinnedApps = uiState.pinnedDockApps,
                    iconStyleMode = prefs.iconStyleMode,
                    accentColor = accentColor,
                    refractionIntensity = prefs.refractionIntensity,
                    shaderTime = shaderTime,
                    loadIcon = viewModel::loadAppIcon,
                    onAppClick = viewModel::launchApp,
                    onAppLongClick = { viewModel.openThemeStudio() },
                    onOpenDrawerClick = { viewModel.openDrawer(focusSearch = false) }
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // Layer 2: Smooth Spring-Animated App Drawer Overlay
        AnimatedVisibility(
            visible = uiState.isDrawerOpen,
            enter = fadeIn(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + slideInVertically(
                initialOffsetY = { it / 4 },
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + slideOutVertically(
                targetOffsetY = { it / 4 },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            )
        ) {
            AppDrawerOverlay(
                apps = uiState.filteredDrawerApps,
                pinnedKeys = prefs.pinnedComponentKeys.toSet(),
                searchQuery = uiState.searchQuery,
                activeFilter = uiState.activeFilter,
                iconStyleMode = prefs.iconStyleMode,
                accentColor = accentColor,
                refractionIntensity = prefs.refractionIntensity,
                shaderTime = shaderTime,
                autoFocusSearch = uiState.autoFocusSearch,
                loadIcon = viewModel::loadAppIcon,
                onSearchQueryChange = viewModel::onSearchQueryChanged,
                onFilterChange = viewModel::onFilterChanged,
                onAppClick = viewModel::launchApp,
                onTogglePin = viewModel::togglePinApp,
                onOpenAppInfo = viewModel::openAppInfo,
                onUninstallApp = viewModel::requestUninstall,
                onDismiss = viewModel::closeDrawer
            )
        }

        // Layer 3: Liquid Glass Theme & Shader Studio Sheet
        if (uiState.isStudioOpen) {
            ThemeStudioSheet(
                preferences = prefs,
                cityResults = uiState.citySearchResults,
                isSearchingCity = uiState.isSearchingCity,
                onSelectScene = viewModel::selectBackdropScene,
                onSelectIconStyle = viewModel::selectIconStyleMode,
                onBlurChange = viewModel::updateGlassBlur,
                onRefractionChange = viewModel::updateRefraction,
                onToggle24HourClock = viewModel::toggle24HourClock,
                onToggleWeatherWidget = viewModel::toggleWeatherWidget,
                onToggleTelemetryPill = viewModel::toggleTelemetryPill,
                onToggleAnimateShaders = viewModel::toggleAnimateShaders,
                onSearchCities = viewModel::searchCities,
                onSelectCity = viewModel::selectCity,
                onSetDefaultHome = viewModel::openDefaultLauncherSettings,
                onDismiss = viewModel::closeThemeStudio
            )
        }

        // Layer 4: Liquid Glass Icon Pack Companion & Live Masking Lab
        if (uiState.isIconPackStudioOpen) {
            IconPackStudioSheet(
                sampleInstalledApps = uiState.allApps,
                accentColor = accentColor,
                loadIcon = viewModel::loadAppIcon,
                onDismiss = viewModel::closeIconPackStudio
            )
        }
    }
}
