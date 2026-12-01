package com.example.data.weather

import com.example.domain.model.CitySearchResult
import com.example.domain.model.WeatherWidgetState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class OpenMeteoWeatherClient {

    suspend fun fetchCurrentWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): WeatherWidgetState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val urlString =
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                    "&current=temperature_2m,weather_code,wind_speed_10m,is_day&timezone=auto"
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext WeatherWidgetState.Unavailable(
                    cityName = cityName,
                    reason = "HTTP ${connection.responseCode}"
                )
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val tempC = current.optDouble("temperature_2m", 0.0).toInt()
            val weatherCode = current.optInt("weather_code", 0)
            val windKmh = current.optDouble("wind_speed_10m", 0.0).toInt()
            val isDay = current.optInt("is_day", 1) == 1
            val updatedAt = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

            WeatherWidgetState.Ready(
                cityName = cityName,
                temperatureCelsius = tempC,
                conditionLabel = mapWmoCodeToLabel(weatherCode),
                weatherCode = weatherCode,
                windSpeedKmh = windKmh,
                isDaytime = isDay,
                updatedTimeLabel = updatedAt
            )
        } catch (e: Exception) {
            WeatherWidgetState.Unavailable(
                cityName = cityName,
                reason = e.localizedMessage ?: "Offline"
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        var connection: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val urlString =
                "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json"
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }

            if (connection.responseCode !in 200..299) return@withContext emptyList()
            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val resultsArray = json.optJSONArray("results") ?: return@withContext emptyList()

            buildList {
                for (i in 0 until resultsArray.length()) {
                    val item = resultsArray.getJSONObject(i)
                    add(
                        CitySearchResult(
                            name = item.optString("name"),
                            country = item.optString("country"),
                            latitude = item.optDouble("latitude"),
                            longitude = item.optDouble("longitude")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        fun mapWmoCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Misty Fog"
            51, 53, 55 -> "Light Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63 -> "Rain"
            65 -> "Heavy Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snowfall"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Clear"
        }
    }
}
