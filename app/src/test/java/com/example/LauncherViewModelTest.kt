package com.example

import androidx.compose.ui.graphics.ImageBitmap
import com.example.domain.model.AnimeBackdropScene
import com.example.domain.model.AppInfo
import com.example.domain.model.IconStyleMode
import com.example.domain.model.LauncherPreferences
import com.example.domain.model.SystemTelemetry
import com.example.domain.model.WallpaperTarget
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
import org.junit.Assert.assertNotNull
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
    fun `changing liquid glass appearance and applying wallpaper preserves placed app layout`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        val notes = repo.sampleApps.first { it.label == "Notes" }
        val camera = repo.sampleApps.first { it.label == "Camera" }
        val calc = repo.sampleApps.first { it.label == "Calculator" }

        viewModel.togglePlaceHomeApp(notes)
        viewModel.togglePlaceHomeApp(camera)
        viewModel.togglePinApp(calc)
        advanceUntilIdle()

        assertEquals(listOf("Notes", "Camera"), viewModel.uiState.value.placedHomeApps.map { it.label })
        assertEquals(listOf("Calculator"), viewModel.uiState.value.pinnedDockApps.map { it.label })
        assertTrue(viewModel.uiState.value.preferences.layoutLocked)

        // Change Liquid Glass appearance + apply wallpaper only
        viewModel.selectIconStyleMode(IconStyleMode.MONOCHROME_FROST)
        viewModel.updateRefraction(0.62f)
        viewModel.updateGlassBlur(18f)
        viewModel.selectBackdropScene(AnimeBackdropScene.MOONLIT_SAKURA)
        viewModel.applyWallpaperOnly(WallpaperTarget.HOME_ONLY)
        advanceUntilIdle()

        // Placed home apps & dock remain in exact order
        assertEquals(listOf("Notes", "Camera"), viewModel.uiState.value.placedHomeApps.map { it.label })
        assertEquals(listOf("Calculator"), viewModel.uiState.value.pinnedDockApps.map { it.label })
        assertEquals(WallpaperTarget.HOME_ONLY, repo.lastWallpaperTarget)
        assertNotNull(viewModel.uiState.value.themeStatusMessage)

        collectJob.cancel()
    }

    @Test
    fun `defaults to anime sky wallpaper, 3d clear glass, and zero idle shader animation`() = runTest(testDispatcher) {
        val repo = FakeLauncherRepository()
        val viewModel = LauncherViewModel(repo, testDispatcher)
        val collectJob = launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        val prefs = viewModel.uiState.value.preferences
        assertEquals(AnimeBackdropScene.ANIME_WALLPAPER, prefs.backdropScene)
        assertEquals(IconStyleMode.LIQUID_GLASS_3D, prefs.iconStyleMode)
        assertFalse(prefs.animateShaders)

        viewModel.openIconPackStudio()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isIconPackStudioOpen)

        viewModel.closeIconPackStudio()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isIconPackStudioOpen)

        collectJob.cancel()
    }

    private class FakeLauncherRepository : LauncherRepository {
        val sampleApps = listOf(
            AppInfo("com.android.calculator2", "CalculatorActivity", "Calculator", isSystemApp = true),
            AppInfo("com.android.camera", "CameraActivity", "Camera", isSystemApp = true),
            AppInfo("dev.obsidian.notes", "MainActivity", "Notes", isSystemApp = false)
        )

        private val appsFlow = MutableStateFlow(sampleApps)
        private val prefsFlow = MutableStateFlow(LauncherPreferences())
        var lastWallpaperTarget: WallpaperTarget? = null

        override val installedApps: Flow<List<AppInfo>> = appsFlow
        override val preferences: Flow<LauncherPreferences> = prefsFlow

        override suspend fun refreshInstalledApps() = Unit
        override suspend fun loadAppIcon(componentKey: String): ImageBitmap? = null
        override fun launchApp(app: AppInfo): Boolean = true
        override fun openAppInfo(packageName: String) = Unit
        override fun requestUninstall(packageName: String) = Unit
        override fun openSystemClock() = Unit
        override fun openDefaultLauncherSettings() = Unit

        override suspend fun applyWallpaperOnly(scene: AnimeBackdropScene, target: WallpaperTarget): Boolean {
            lastWallpaperTarget = target
            return true
        }

        override suspend fun togglePinApp(componentKey: String) {
            val current = prefsFlow.value.pinnedComponentKeys.toMutableList()
            if (current.contains(componentKey)) current.remove(componentKey) else current.add(componentKey)
            prefsFlow.value = prefsFlow.value.copy(pinnedComponentKeys = current)
        }

        override suspend fun togglePlaceHomeApp(componentKey: String) {
            val current = prefsFlow.value.placedHomeKeys.toMutableList()
            if (current.contains(componentKey)) current.remove(componentKey) else current.add(componentKey)
            prefsFlow.value = prefsFlow.value.copy(placedHomeKeys = current)
        }

        override suspend fun updateLayoutLocked(locked: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(layoutLocked = locked)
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

        override suspend fun updateShowAmbientCard(show: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(showAmbientCard = show)
        }

        override suspend fun updateShowTelemetryPill(show: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(showTelemetryPill = show)
        }

        override suspend fun updateAnimateShaders(animate: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(animateShaders = animate)
        }

        override fun readSystemTelemetry(): SystemTelemetry =
            SystemTelemetry(88, false, 31.5f, "4.2 GB", "Offline · 0B")
    }
}
