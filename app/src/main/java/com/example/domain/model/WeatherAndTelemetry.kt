package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 32.0f,
    val availableRamGb: String = "—",
    val offlineModeLabel: String = "Offline · 0B"
)
