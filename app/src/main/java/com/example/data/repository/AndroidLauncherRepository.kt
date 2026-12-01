package com.example.data.repository

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.weather.OpenMeteoWeatherClient
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.CitySearchResult
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WeatherWidgetState
import com.example.domain.repository.LauncherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "liquid_glass_launcher_prefs"
)

class AndroidLauncherRepository(
    private val context: Context,
    private val weatherClient: OpenMeteoWeatherClient = OpenMeteoWeatherClient()
) : LauncherRepository {

    private val packageManager: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(160)
    private val manualRefreshTrigger = MutableStateFlow(0)

    private object PrefKeys {
        val BACKDROP_SCENE = stringPreferencesKey("backdrop_scene")
        val ICON_STYLE_MODE = stringPreferencesKey("icon_style_mode")
        val GLASS_BLUR_DP = floatPreferencesKey("glass_blur_dp")
        val REFRACTION_INTENSITY = floatPreferencesKey("refraction_intensity")
        val PINNED_KEYS = stringPreferencesKey("pinned_component_keys")
        val PINNED_SEEDED = booleanPreferencesKey("pinned_seeded")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour_clock")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather_widget")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry_pill")
        val ANIMATE_SHADERS = booleanPreferencesKey("animate_shaders")
        val WEATHER_CITY = stringPreferencesKey("weather_city_name")
        val WEATHER_LAT = doublePreferencesKey("weather_latitude")
        val WEATHER_LON = doublePreferencesKey("weather_longitude")
    }

    override val preferences: Flow<LauncherPreferences> =
        context.launcherDataStore.data.map { prefs ->
            val sceneName = prefs[PrefKeys.BACKDROP_SCENE]
            val scene = AnimeBackdropScene.entries.firstOrNull { it.name == sceneName }
                ?: AnimeBackdropScene.MOONLIT_SAKURA

            val iconStyleName = prefs[PrefKeys.ICON_STYLE_MODE]
            val iconStyle = IconStyleMode.entries.firstOrNull { it.name == iconStyleName }
                ?: IconStyleMode.LIQUID_GLASS_3D

            val pinnedRaw = prefs[PrefKeys.PINNED_KEYS].orEmpty()
            val pinnedList = if (pinnedRaw.isBlank()) {
                emptyList()
            } else {
                pinnedRaw.split("|").filter { it.isNotBlank() }
            }

            LauncherPreferences(
                backdropScene = scene,
                iconStyleMode = iconStyle,
                glassBlurDp = prefs[PrefKeys.GLASS_BLUR_DP] ?: 14f,
                refractionIntensity = prefs[PrefKeys.REFRACTION_INTENSITY] ?: 0.78f,
                pinnedComponentKeys = pinnedList,
                use24HourClock = prefs[PrefKeys.USE_24_HOUR] ?: true,
                showWeatherWidget = prefs[PrefKeys.SHOW_WEATHER] ?: true,
                showTelemetryPill = prefs[PrefKeys.SHOW_TELEMETRY] ?: true,
                animateShaders = prefs[PrefKeys.ANIMATE_SHADERS] ?: true,
                weatherCityName = prefs[PrefKeys.WEATHER_CITY] ?: "Tokyo",
                weatherLatitude = prefs[PrefKeys.WEATHER_LAT] ?: 35.6762,
                weatherLongitude = prefs[PrefKeys.WEATHER_LON] ?: 139.6503
            )
        }.distinctUntilChanged()

    private val packageChangesFlow: Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) {
                    evictPackageIcons(pkg)
                }
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    override val installedApps: Flow<List<AppInfo>> =
        combine(
            packageChangesFlow.onStart { emit(Unit) },
            manualRefreshTrigger
        ) { _, _ ->
            queryLaunchableApps()
        }

    override suspend fun refreshInstalledApps() {
        manualRefreshTrigger.value += 1
    }

    private suspend fun queryLaunchableApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val selfPackage = context.packageName
        val apps = resolved
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val appInfoFlags = activityInfo.applicationInfo?.flags ?: 0
                val isSystem = (appInfoFlags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: activityInfo.packageName
                AppInfo(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = label,
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.componentKey }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .toList()

        seedInitialDockIfNeeded(apps)
        apps
    }

    private suspend fun seedInitialDockIfNeeded(apps: List<AppInfo>) {
        if (apps.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val alreadySeeded = prefs[PrefKeys.PINNED_SEEDED] ?: false
            if (!alreadySeeded) {
                val preferredKeywords = listOf("dialer", "phone", "messaging", "mms", "chrome", "browser", "camera", "settings")
                val seeded = preferredKeywords
                    .mapNotNull { keyword ->
                        apps.firstOrNull { app ->
                            app.packageName.contains(keyword, ignoreCase = true) ||
                                app.label.contains(keyword, ignoreCase = true)
                        }
                    }
                    .distinctBy { it.componentKey }
                    .take(4)
                    .ifEmpty { apps.take(4) }
                    .map { it.componentKey }

                prefs[PrefKeys.PINNED_KEYS] = seeded.joinToString("|")
                prefs[PrefKeys.PINNED_SEEDED] = true
            }
        }
    }

    override suspend fun loadAppIcon(componentKey: String): ImageBitmap? {
        iconCache.get(componentKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(componentKey)?.let { return@withContext it }
            val parts = componentKey.split("/", limit = 2)
            if (parts.size != 2) return@withContext null
            val component = ComponentName(parts[0], parts[1])
            val drawable = runCatching { packageManager.getActivityIcon(component) }.getOrNull()
                ?: runCatching { packageManager.getApplicationIcon(parts[0]) }.getOrNull()
                ?: return@withContext null

            val imageBitmap = drawableToBoundedBitmap(drawable, maxSizePx = 128).asImageBitmap()
            iconCache.put(componentKey, imageBitmap)
            imageBitmap
        }
    }

    private fun drawableToBoundedBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= maxSizePx && bmp.height <= maxSizePx) {
                return bmp
            }
            return Bitmap.createScaledBitmap(bmp, maxSizePx, maxSizePx, true)
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun evictPackageIcons(packageName: String) {
        val snapshot = iconCache.snapshot()
        snapshot.keys.forEach { key ->
            if (key.startsWith("$packageName/")) {
                iconCache.remove(key)
            }
        }
    }

    override fun launchApp(app: AppInfo): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    override fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun requestUninstall(packageName: String) {
        val started = runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        if (!started) {
            openAppInfo(packageName)
        }
    }

    override fun openSystemClock() {
        runCatching {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun openDefaultLauncherSettings() {
        val openedHome = runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        if (!openedHome) {
            runCatching {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    override suspend fun togglePinApp(componentKey: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[PrefKeys.PINNED_SEEDED] = true
            val current = prefs[PrefKeys.PINNED_KEYS].orEmpty()
                .split("|")
                .filter { it.isNotBlank() }
                .toMutableList()

            if (current.contains(componentKey)) {
                current.remove(componentKey)
            } else {
                if (current.size >= 5) {
                    current.removeAt(0)
                }
                current.add(componentKey)
            }
            prefs[PrefKeys.PINNED_KEYS] = current.joinToString("|")
        }
    }

    override suspend fun updateBackdropScene(scene: AnimeBackdropScene) {
        context.launcherDataStore.edit { it[PrefKeys.BACKDROP_SCENE] = scene.name }
    }

    override suspend fun updateIconStyleMode(mode: IconStyleMode) {
        context.launcherDataStore.edit { it[PrefKeys.ICON_STYLE_MODE] = mode.name }
    }

    override suspend fun updateGlassBlur(blurDp: Float) {
        context.launcherDataStore.edit { it[PrefKeys.GLASS_BLUR_DP] = blurDp.coerceIn(0f, 24f) }
    }

    override suspend fun updateRefraction(intensity: Float) {
        context.launcherDataStore.edit { it[PrefKeys.REFRACTION_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    override suspend fun updateUse24HourClock(use24Hour: Boolean) {
        context.launcherDataStore.edit { it[PrefKeys.USE_24_HOUR] = use24Hour }
    }

    override suspend fun updateShowWeatherWidget(show: Boolean) {
        context.launcherDataStore.edit { it[PrefKeys.SHOW_WEATHER] = show }
    }

    override suspend fun updateShowTelemetryPill(show: Boolean) {
        context.launcherDataStore.edit { it[PrefKeys.SHOW_TELEMETRY] = show }
    }

    override suspend fun updateAnimateShaders(animate: Boolean) {
        context.launcherDataStore.edit { it[PrefKeys.ANIMATE_SHADERS] = animate }
    }

    override suspend fun updateWeatherLocation(cityName: String, latitude: Double, longitude: Double) {
        context.launcherDataStore.edit { prefs ->
            prefs[PrefKeys.WEATHER_CITY] = cityName
            prefs[PrefKeys.WEATHER_LAT] = latitude
            prefs[PrefKeys.WEATHER_LON] = longitude
        }
    }

    override suspend fun fetchWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): WeatherWidgetState = weatherClient.fetchCurrentWeather(cityName, latitude, longitude)

    override suspend fun searchCities(query: String): List<CitySearchResult> =
        weatherClient.searchCities(query)

    override fun readSystemTelemetry(): SystemTelemetry {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryLevel = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 } ?: 100

        val batteryStatusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = batteryStatusIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val capabilities = connectivity?.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
        val networkLabel = when {
            capabilities == null -> "Offline"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }

        return SystemTelemetry(
            batteryPercent = batteryLevel,
            isCharging = isCharging,
            networkLabel = networkLabel
        )
    }
}
