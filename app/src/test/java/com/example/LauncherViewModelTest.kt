package com.example

import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.weather.OpenMeteoWeatherClient
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.CitySearchResult
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WeatherWidgetState
import com.example.domain.repository.LauncherRepository
import com.example.ui.components.DrawerFilterTab
import com.example.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `search query and filter tab filter installed apps accurately`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.filteredDrawerApps.size)

        viewModel.onSearchQueryChanged("calc")
        advanceUntilIdle()
        assertEquals(listOf("Calculator"), viewModel.uiState.value.filteredDrawerApps.map { it.label })

        viewModel.onSearchQueryChanged("")
        viewModel.onFilterChanged(DrawerFilterTab.USER_ONLY)
        advanceUntilIdle()
        assertEquals(listOf("Notes"), viewModel.uiState.value.filteredDrawerApps.map { it.label })

        collectJob.cancel()
    }

    @Test
    fun `lifecycle pause switches rendering state to zero-drain inactive`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isRenderingActive)

        viewModel.onLifecycleStateChanged(isActive = false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isRenderingActive)

        viewModel.onLifecycleStateChanged(isActive = true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isRenderingActive)

        collectJob.cancel()
    }

    @Test
    fun `toggling pin updates dock apps`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.pinnedDockApps.isEmpty())

        val notes = repo.sampleApps.first { it.label == "Notes" }
        viewModel.togglePinApp(notes)
        advanceUntilIdle()
        assertEquals(listOf("Notes"), viewModel.uiState.value.pinnedDockApps.map { it.label })

        collectJob.cancel()
    }

    @Test
    fun `icon pack studio opens cleanly and defaults to 3D liquid glass style`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertEquals(IconStyleMode.LIQUID_GLASS_3D, viewModel.uiState.value.preferences.iconStyleMode)
        assertFalse(viewModel.uiState.value.isIconPackStudioOpen)

        viewModel.openIconPackStudio()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isIconPackStudioOpen)

        viewModel.closeIconPackStudio()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isIconPackStudioOpen)

        collectJob.cancel()
    }

    @Test
    fun `weather WMO code mapping covers key conditions`() {
        assertEquals("Clear Sky", OpenMeteoWeatherClient.mapWmoCodeToLabel(0))
        assertEquals("Rain", OpenMeteoWeatherClient.mapWmoCodeToLabel(61))
        assertEquals("Thunderstorm", OpenMeteoWeatherClient.mapWmoCodeToLabel(95))
    }

    private class FakeLauncherRepository : LauncherRepository {
        val sampleApps = listOf(
            AppInfo("com.android.calculator2", "CalculatorActivity", "Calculator", isSystemApp = true),
            AppInfo("com.android.camera", "CameraActivity", "Camera", isSystemApp = true),
            AppInfo("dev.obsidian.notes", "MainActivity", "Notes", isSystemApp = false)
        )

        private val appsFlow = MutableStateFlow(sampleApps)
        private val prefsFlow = MutableStateFlow(LauncherPreferences())

        override val installedApps: Flow<List<AppInfo>> = appsFlow
        override val preferences: Flow<LauncherPreferences> = prefsFlow

        override suspend fun refreshInstalledApps() = Unit
        override suspend fun loadAppIcon(componentKey: String): ImageBitmap? = null
        override fun launchApp(app: AppInfo): Boolean = true
        override fun openAppInfo(packageName: String) = Unit
        override fun requestUninstall(packageName: String) = Unit
        override fun openSystemClock() = Unit
        override fun openDefaultLauncherSettings() = Unit

        override suspend fun togglePinApp(componentKey: String) {
            val current = prefsFlow.value.pinnedComponentKeys.toMutableList()
            if (current.contains(componentKey)) current.remove(componentKey) else current.add(componentKey)
            prefsFlow.value = prefsFlow.value.copy(pinnedComponentKeys = current)
        }

        override suspend fun updateBackdropScene(scene: AnimeBackdropScene) {
            prefsFlow.value = prefsFlow.value.copy(backdropScene = scene)
        }

        override suspend fun updateIconStyleMode(mode: IconStyleMode) {
            prefsFlow.value = prefsFlow.value.copy(iconStyleMode = mode)
        }

        override suspend fun updateGlassBlur(blurDp: Float) {
            prefsFlow.value = prefsFlow.value.copy(glassBlurDp = blurDp)
        }

        override suspend fun updateRefraction(intensity: Float) {
            prefsFlow.value = prefsFlow.value.copy(refractionIntensity = intensity)
        }

        override suspend fun updateUse24HourClock(use24Hour: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(use24HourClock = use24Hour)
        }

        override suspend fun updateShowWeatherWidget(show: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(showWeatherWidget = show)
        }

        override suspend fun updateShowTelemetryPill(show: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(showTelemetryPill = show)
        }

        override suspend fun updateAnimateShaders(animate: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(animateShaders = animate)
        }

        override suspend fun updateWeatherLocation(cityName: String, latitude: Double, longitude: Double) {
            prefsFlow.value = prefsFlow.value.copy(
                weatherCityName = cityName,
                weatherLatitude = latitude,
                weatherLongitude = longitude
            )
        }

        override suspend fun fetchWeather(cityName: String, latitude: Double, longitude: Double): WeatherWidgetState {
            return WeatherWidgetState.Ready(
                cityName = cityName,
                temperatureCelsius = 19,
                conditionLabel = "Clear Sky",
                weatherCode = 0,
                windSpeedKmh = 8,
                isDaytime = true,
                updatedTimeLabel = "12:00"
            )
        }

        override suspend fun searchCities(query: String): List<CitySearchResult> = emptyList()
        override fun readSystemTelemetry(): SystemTelemetry = SystemTelemetry(88, false, "Wi-Fi")
    }
}
