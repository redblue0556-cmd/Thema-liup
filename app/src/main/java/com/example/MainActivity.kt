package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.repository.AndroidLauncherRepository
import com.example.ui.screens.LauncherHomeScreen
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.LauncherViewModelFactory

/**
 * Single-activity offline Home Launcher & Icon Pack Studio host.
 *
 * Uses [ContextCompat.RECEIVER_EXPORTED] wrapped safely in [runCatching] for system power
 * broadcasts (`ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON`) to avoid Android 14+ OEM crashes while
 * pausing rendering when backgrounded or sleeping.
 */
class MainActivity : ComponentActivity() {

    private val launcherRepository by lazy {
        AndroidLauncherRepository(applicationContext)
    }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModelFactory(launcherRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                var isScreenInteractive = true
                var isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

                fun syncRenderState() {
                    viewModel.onLifecycleStateChanged(isResumed && isScreenInteractive)
                }

                val lifecycleObserver = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            isResumed = true
                            syncRenderState()
                        }
                        Lifecycle.Event.ON_PAUSE,
                        Lifecycle.Event.ON_STOP -> {
                            isResumed = false
                            syncRenderState()
                        }
                        else -> Unit
                    }
                }

                val screenReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        when (intent?.action) {
                            Intent.ACTION_SCREEN_OFF -> {
                                isScreenInteractive = false
                                syncRenderState()
                            }
                            Intent.ACTION_SCREEN_ON,
                            Intent.ACTION_USER_PRESENT -> {
                                isScreenInteractive = true
                                syncRenderState()
                            }
                        }
                    }
                }

                val screenFilter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }

                lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
                val registered = runCatching {
                    ContextCompat.registerReceiver(
                        this@MainActivity,
                        screenReceiver,
                        screenFilter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                    true
                }.getOrDefault(false)
                syncRenderState()

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                    if (registered) {
                        runCatching { unregisterReceiver(screenReceiver) }
                    }
                }
            }

            LiquidGlassTheme {
                LauncherHomeScreen(viewModel = viewModel)
            }
        }
    }
}
