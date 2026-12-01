package com.example.domain.model

import androidx.compose.runtime.Immutable

sealed interface WeatherWidgetState {
    data object Loading : WeatherWidgetState

    @Immutable
    data class Ready(
        val cityName: String,
        val temperatureCelsius: Int,
        val conditionLabel: String,
        val weatherCode: Int,
        val windSpeedKmh: Int,
        val isDaytime: Boolean,
        val updatedTimeLabel: String
    ) : WeatherWidgetState

    @Immutable
    data class Unavailable(
        val cityName: String,
        val reason: String
    ) : WeatherWidgetState
}

@Immutable
data class CitySearchResult(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val formattedName: String
        get() = if (country.isNotBlank()) "$name, $country" else name
}

@Immutable
data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkLabel: String = "Offline"
)
