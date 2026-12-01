package com.example.domain.repository

import androidx.compose.ui.graphics.ImageBitmap
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.CitySearchResult
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WeatherWidgetState
import kotlinx.coroutines.flow.Flow

interface LauncherRepository {
    val installedApps: Flow<List<AppInfo>>
    val preferences: Flow<LauncherPreferences>

    suspend fun refreshInstalledApps()
    suspend fun loadAppIcon(componentKey: String): ImageBitmap?
    fun launchApp(app: AppInfo): Boolean
    fun openAppInfo(packageName: String)
    fun requestUninstall(packageName: String)
    fun openSystemClock()
    fun openDefaultLauncherSettings()

    suspend fun togglePinApp(componentKey: String)
    suspend fun updateBackdropScene(scene: AnimeBackdropScene)
    suspend fun updateIconStyleMode(mode: IconStyleMode)
    suspend fun updateGlassBlur(blurDp: Float)
    suspend fun updateRefraction(intensity: Float)
    suspend fun updateUse24HourClock(use24Hour: Boolean)
    suspend fun updateShowWeatherWidget(show: Boolean)
    suspend fun updateShowTelemetryPill(show: Boolean)
    suspend fun updateAnimateShaders(animate: Boolean)
    suspend fun updateWeatherLocation(cityName: String, latitude: Double, longitude: Double)

    suspend fun fetchWeather(cityName: String, latitude: Double, longitude: Double): WeatherWidgetState
    suspend fun searchCities(query: String): List<CitySearchResult>
    fun readSystemTelemetry(): SystemTelemetry
}
