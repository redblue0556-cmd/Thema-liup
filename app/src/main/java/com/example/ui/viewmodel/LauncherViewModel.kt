package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.CitySearchResult
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WeatherWidgetState
import com.example.domain.repository.LauncherRepository
import com.example.ui.components.DrawerFilterTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val filteredDrawerApps: List<AppInfo> = emptyList(),
    val pinnedDockApps: List<AppInfo> = emptyList(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val searchQuery: String = "",
    val activeFilter: DrawerFilterTab = DrawerFilterTab.ALL,
    val isDrawerOpen: Boolean = false,
    val autoFocusSearch: Boolean = false,
    val isStudioOpen: Boolean = false,
    val isIconPackStudioOpen: Boolean = false,
    val isRenderingActive: Boolean = true,
    val weatherState: WeatherWidgetState = WeatherWidgetState.Loading,
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCity: Boolean = false
)

class LauncherViewModel(
    private val repository: LauncherRepository,
    computeDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val activeFilterFlow = MutableStateFlow(DrawerFilterTab.ALL)
    private val isDrawerOpenFlow = MutableStateFlow(false)
    private val autoFocusSearchFlow = MutableStateFlow(false)
    private val isStudioOpenFlow = MutableStateFlow(false)
    private val isIconPackStudioOpenFlow = MutableStateFlow(false)
    private val isRenderingActiveFlow = MutableStateFlow(true)
    private val weatherStateFlow = MutableStateFlow<WeatherWidgetState>(WeatherWidgetState.Loading)
    private val telemetryFlow = MutableStateFlow(repository.readSystemTelemetry())
    private val cityResultsFlow = MutableStateFlow<List<CitySearchResult>>(emptyList())
    private val isSearchingCityFlow = MutableStateFlow(false)

    private var lastWeatherFetchMillis: Long = 0L
    private var lastWeatherKey: String = ""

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
        Triple(apps, filtered, dockApps)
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

    private val environmentFlow = combine(
        isRenderingActiveFlow,
        weatherStateFlow,
        telemetryFlow,
        cityResultsFlow,
        isSearchingCityFlow
    ) { renderingActive, weather, telemetry, cityResults, searchingCity ->
        EnvironmentState(renderingActive, weather, telemetry, cityResults, searchingCity)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        filteredAppsFlow,
        repository.preferences,
        drawerInteractionFlow,
        environmentFlow
    ) { (allApps, filteredDrawer, dockApps), prefs, drawerState, env ->
        LauncherUiState(
            allApps = allApps,
            filteredDrawerApps = filteredDrawer,
            pinnedDockApps = dockApps,
            preferences = prefs,
            searchQuery = drawerState.query,
            activeFilter = drawerState.filter,
            isDrawerOpen = drawerState.isDrawerOpen,
            autoFocusSearch = drawerState.autoFocusSearch,
            isStudioOpen = drawerState.isStudioOpen,
            isIconPackStudioOpen = drawerState.isIconPackStudioOpen,
            isRenderingActive = env.isRenderingActive,
            weatherState = env.weatherState,
            telemetry = env.telemetry,
            citySearchResults = env.cityResults,
            isSearchingCity = env.isSearchingCity
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        refreshWeatherIfNeeded(force = true)
    }

    fun onLifecycleStateChanged(isActive: Boolean) {
        isRenderingActiveFlow.value = isActive
        if (isActive) {
            telemetryFlow.value = repository.readSystemTelemetry()
            refreshWeatherIfNeeded(force = false)
        }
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
        isStudioOpenFlow.value = true
    }

    fun closeThemeStudio() {
        isStudioOpenFlow.value = false
        cityResultsFlow.value = emptyList()
    }

    fun openIconPackStudio() {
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

    fun toggleWeatherWidget(enabled: Boolean) {
        viewModelScope.launch { repository.updateShowWeatherWidget(enabled) }
    }

    fun toggleTelemetryPill(enabled: Boolean) {
        viewModelScope.launch { repository.updateShowTelemetryPill(enabled) }
    }

    fun toggleAnimateShaders(enabled: Boolean) {
        viewModelScope.launch { repository.updateAnimateShaders(enabled) }
    }

    fun refreshWeather() {
        refreshWeatherIfNeeded(force = true)
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            isSearchingCityFlow.value = true
            cityResultsFlow.value = repository.searchCities(query)
            isSearchingCityFlow.value = false
        }
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            repository.updateWeatherLocation(city.name, city.latitude, city.longitude)
            cityResultsFlow.value = emptyList()
            refreshWeatherIfNeeded(force = true)
        }
    }

    private fun refreshWeatherIfNeeded(force: Boolean) {
        viewModelScope.launch {
            val prefs = repository.preferences.first()
            if (!prefs.showWeatherWidget) return@launch

            val locationKey = "${prefs.weatherCityName}:${prefs.weatherLatitude}:${prefs.weatherLongitude}"
            val now = System.currentTimeMillis()
            val isStale = (now - lastWeatherFetchMillis) > WEATHER_CACHE_TTL_MS || locationKey != lastWeatherKey
            if (!force && !isStale) return@launch

            weatherStateFlow.value = WeatherWidgetState.Loading
            val result = repository.fetchWeather(
                cityName = prefs.weatherCityName,
                latitude = prefs.weatherLatitude,
                longitude = prefs.weatherLongitude
            )
            weatherStateFlow.value = result
            if (result is WeatherWidgetState.Ready) {
                lastWeatherFetchMillis = now
                lastWeatherKey = locationKey
            }
        }
    }

    private data class DrawerInteractionState(
        val query: String,
        val filter: DrawerFilterTab,
        val isDrawerOpen: Boolean,
        val autoFocusSearch: Boolean,
        val isStudioOpen: Boolean,
        val isIconPackStudioOpen: Boolean = false
    )

    private data class EnvironmentState(
        val isRenderingActive: Boolean,
        val weatherState: WeatherWidgetState,
        val telemetry: SystemTelemetry,
        val cityResults: List<CitySearchResult>,
        val isSearchingCity: Boolean
    )

    companion object {
        private const val WEATHER_CACHE_TTL_MS = 15 * 60 * 1000L
    }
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
