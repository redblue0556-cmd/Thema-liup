package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WallpaperTarget
import com.example.domain.repository.LauncherRepository
import com.example.ui.components.DrawerFilterTab
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val filteredDrawerApps: List<AppInfo> = emptyList(),
    val pinnedDockApps: List<AppInfo> = emptyList(),
    val placedHomeApps: List<AppInfo> = emptyList(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val searchQuery: String = "",
    val activeFilter: DrawerFilterTab = DrawerFilterTab.ALL,
    val isDrawerOpen: Boolean = false,
    val autoFocusSearch: Boolean = false,
    val isStudioOpen: Boolean = false,
    val isIconPackStudioOpen: Boolean = false,
    val isRenderingActive: Boolean = true,
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val themeStatusMessage: String? = null
)

class LauncherViewModel(
    private val repository: LauncherRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val activeFilterFlow = MutableStateFlow(DrawerFilterTab.ALL)
    private val isDrawerOpenFlow = MutableStateFlow(false)
    private val autoFocusSearchFlow = MutableStateFlow(false)
    private val isStudioOpenFlow = MutableStateFlow(false)
    private val isIconPackStudioOpenFlow = MutableStateFlow(false)
    private val isRenderingActiveFlow = MutableStateFlow(true)
    private val telemetryFlow = MutableStateFlow(repository.readSystemTelemetry())
    private val themeStatusMessageFlow = MutableStateFlow<String?>(null)

    private val filteredAppsFlow = combine(
        repository.installedApps,
        repository.preferences,
        searchQueryFlow,
        activeFilterFlow
    ) { apps, prefs, query, filter ->
        val pinnedSet = prefs.pinnedComponentKeys.toSet()
        val trimmedQuery = query.trim()

        val filtered = apps.asSequence()
            .filter { app ->
                when (filter) {
                    DrawerFilterTab.ALL -> true
                    DrawerFilterTab.PINNED -> pinnedSet.contains(app.componentKey)
                    DrawerFilterTab.USER_ONLY -> !app.isSystemApp
                }
            }
            .filter { app ->
                if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    app.label.contains(trimmedQuery, ignoreCase = true) ||
                        app.packageName.contains(trimmedQuery, ignoreCase = true)
                }
            }
            .toList()

        val appLookup = apps.associateBy { it.componentKey }
        val dockApps = prefs.pinnedComponentKeys.mapNotNull { appLookup[it] }
        val placedApps = prefs.placedHomeKeys.mapNotNull { appLookup[it] }
        ComputedAppsTuple(apps, filtered, dockApps, placedApps)
    }.flowOn(computeDispatcher)

    private val drawerInteractionFlow = combine(
        searchQueryFlow,
        activeFilterFlow,
        isDrawerOpenFlow,
        autoFocusSearchFlow,
        isStudioOpenFlow
    ) { query, filter, drawerOpen, autoFocus, studioOpen ->
        DrawerInteractionState(query, filter, drawerOpen, autoFocus, studioOpen)
    }.combine(isIconPackStudioOpenFlow) { state, iconPackOpen ->
        state.copy(isIconPackStudioOpen = iconPackOpen)
    }

    private val runtimeMetaFlow = combine(
        isRenderingActiveFlow,
        telemetryFlow,
        themeStatusMessageFlow
    ) { renderingActive, telemetry, statusMessage ->
        Triple(renderingActive, telemetry, statusMessage)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        filteredAppsFlow,
        repository.preferences,
        drawerInteractionFlow,
        runtimeMetaFlow
    ) { computed, prefs, drawerState, (renderingActive, telemetry, statusMessage) ->
        LauncherUiState(
            allApps = computed.allApps,
            filteredDrawerApps = computed.filteredDrawer,
            pinnedDockApps = computed.dockApps,
            placedHomeApps = computed.placedApps,
            preferences = prefs,
            searchQuery = drawerState.query,
            activeFilter = drawerState.filter,
            isDrawerOpen = drawerState.isDrawerOpen,
            autoFocusSearch = drawerState.autoFocusSearch,
            isStudioOpen = drawerState.isStudioOpen,
            isIconPackStudioOpen = drawerState.isIconPackStudioOpen,
            isRenderingActive = renderingActive,
            telemetry = telemetry,
            themeStatusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    fun onLifecycleStateChanged(isActive: Boolean) {
        isRenderingActiveFlow.value = isActive
        if (isActive) {
            telemetryFlow.value = repository.readSystemTelemetry()
        }
    }

    fun refreshTelemetry() {
        telemetryFlow.value = repository.readSystemTelemetry()
    }

    suspend fun loadAppIcon(componentKey: String): ImageBitmap? =
        repository.loadAppIcon(componentKey)

    fun launchApp(app: AppInfo) {
        val launched = repository.launchApp(app)
        if (launched) {
            isDrawerOpenFlow.value = false
            searchQueryFlow.value = ""
        }
    }

    fun openDrawer(focusSearch: Boolean = false) {
        autoFocusSearchFlow.value = focusSearch
        isDrawerOpenFlow.value = true
    }

    fun closeDrawer() {
        isDrawerOpenFlow.value = false
        autoFocusSearchFlow.value = false
        searchQueryFlow.value = ""
    }

    fun openThemeStudio() {
        themeStatusMessageFlow.value = null
        isIconPackStudioOpenFlow.value = false
        isStudioOpenFlow.value = true
    }

    fun closeThemeStudio() {
        isStudioOpenFlow.value = false
    }

    fun openIconPackStudio() {
        themeStatusMessageFlow.value = null
        isStudioOpenFlow.value = false
        isIconPackStudioOpenFlow.value = true
    }

    fun closeIconPackStudio() {
        isIconPackStudioOpenFlow.value = false
    }

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
    }

    fun onFilterChanged(tab: DrawerFilterTab) {
        activeFilterFlow.value = tab
    }

    fun togglePinApp(app: AppInfo) {
        viewModelScope.launch {
            repository.togglePinApp(app.componentKey)
        }
    }

    fun togglePlaceHomeApp(app: AppInfo) {
        viewModelScope.launch {
            repository.togglePlaceHomeApp(app.componentKey)
        }
    }

    fun toggleLayoutLocked(locked: Boolean) {
        viewModelScope.launch {
            repository.updateLayoutLocked(locked)
        }
    }

    fun applyWallpaperOnly(target: WallpaperTarget) {
        viewModelScope.launch {
            val currentScene = uiState.value.preferences.backdropScene
            val applied = repository.applyWallpaperOnly(currentScene, target)
            themeStatusMessageFlow.value = if (applied) {
                "Wallpaper ${currentScene.displayName} applied to ${target.displayName} — your placed app layout stays untouched."
            } else {
                "Could not set system wallpaper directly on this device."
            }
        }
    }

    fun clearThemeStatusMessage() {
        themeStatusMessageFlow.value = null
    }

    fun openAppInfo(app: AppInfo) {
        repository.openAppInfo(app.packageName)
    }

    fun requestUninstall(app: AppInfo) {
        repository.requestUninstall(app.packageName)
    }

    fun openSystemClock() {
        repository.openSystemClock()
    }

    fun openDefaultLauncherSettings() {
        repository.openDefaultLauncherSettings()
    }

    fun selectBackdropScene(scene: AnimeBackdropScene) {
        viewModelScope.launch { repository.updateBackdropScene(scene) }
    }

    fun selectIconStyleMode(mode: IconStyleMode) {
        viewModelScope.launch { repository.updateIconStyleMode(mode) }
    }

    fun updateGlassBlur(blurDp: Float) {
        viewModelScope.launch { repository.updateGlassBlur(blurDp) }
    }

    fun updateRefraction(intensity: Float) {
        viewModelScope.launch { repository.updateRefraction(intensity) }
    }

    fun toggle24HourClock(enabled: Boolean) {
        viewModelScope.launch { repository.updateUse24HourClock(enabled) }
    }

    fun toggleAmbientCard(enabled: Boolean) {
        viewModelScope.launch { repository.updateShowAmbientCard(enabled) }
    }

    fun toggleTelemetryPill(enabled: Boolean) {
        viewModelScope.launch { repository.updateShowTelemetryPill(enabled) }
    }

    fun toggleAnimateShaders(enabled: Boolean) {
        viewModelScope.launch { repository.updateAnimateShaders(enabled) }
    }

    private data class ComputedAppsTuple(
        val allApps: List<AppInfo>,
        val filteredDrawer: List<AppInfo>,
        val dockApps: List<AppInfo>,
        val placedApps: List<AppInfo>
    )

    private data class DrawerInteractionState(
        val query: String,
        val filter: DrawerFilterTab,
        val isDrawerOpen: Boolean,
        val autoFocusSearch: Boolean,
        val isStudioOpen: Boolean,
        val isIconPackStudioOpen: Boolean = false
    )
}

class LauncherViewModelFactory(
    private val repository: LauncherRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
