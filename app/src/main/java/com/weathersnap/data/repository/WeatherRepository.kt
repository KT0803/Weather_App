package com.weathersnap.data.repository

import com.weathersnap.data.api.GeocodingApi
import com.weathersnap.data.api.WeatherApi
import com.weathersnap.data.model.CityResult
import com.weathersnap.data.model.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val geocodingApi: GeocodingApi,
    private val weatherApi: WeatherApi
) {
    suspend fun searchCities(query: String): Result<List<CityResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = geocodingApi.searchCities(query)
                response.results?.map { result ->
                    CityResult(
                        name = result.name,
                        latitude = result.latitude,
                        longitude = result.longitude,
                        country = result.country,
                        admin1 = result.admin1
                    )
                } ?: emptyList()
            }
        }

    suspend fun getWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            val response = weatherApi.getWeather(
                latitude = latitude,
                longitude = longitude,
                currentWeather = true,
                hourly = "relativehumidity_2m,surface_pressure,windspeed_10m"
            )

            val current = response.currentWeather
                ?: throw IllegalStateException("No current weather data")

            // Take the first hourly entry as a representative value
            val humidity = response.hourly?.humidity?.firstOrNull() ?: 0
            val pressure = response.hourly?.pressure?.firstOrNull() ?: 0.0

            WeatherData(
                cityName = cityName,
                temperature = current.temperature,
                condition = weatherCodeToCondition(current.weathercode),
                humidity = humidity,
                windSpeed = current.windspeed,
                pressure = pressure,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    private fun weatherCodeToCondition(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2, 3 -> "Partly Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rainy"
        71, 73, 75 -> "Snow"
        77 -> "Snow Grains"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with Hail"
        else -> "Unknown"
    }
}
