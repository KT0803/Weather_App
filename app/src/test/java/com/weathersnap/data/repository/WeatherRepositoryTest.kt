package com.weathersnap.data.repository

import com.weathersnap.data.api.GeocodingApi
import com.weathersnap.data.api.GeocodingResponse
import com.weathersnap.data.api.GeocodingResult
import com.weathersnap.data.api.WeatherApi
import com.weathersnap.data.api.WeatherResponse
import com.weathersnap.data.api.CurrentWeather
import com.weathersnap.data.api.HourlyData
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WeatherRepositoryTest {

    private lateinit var geocodingApi: GeocodingApi
    private lateinit var weatherApi: WeatherApi
    private lateinit var repository: WeatherRepository

    @Before
    fun setUp() {
        geocodingApi = mockk()
        weatherApi = mockk()
        repository = WeatherRepository(geocodingApi, weatherApi)
    }

    @Test
    fun `searchCities returns mapped city results on success`() = runTest {
        coEvery { geocodingApi.searchCities("London", 5) } returns GeocodingResponse(
            results = listOf(
                GeocodingResult("London", 51.5, -0.12, "United Kingdom", "England")
            )
        )

        val result = repository.searchCities("London")

        assertTrue(result.isSuccess)
        val cities = result.getOrNull()!!
        assertEquals(1, cities.size)
        assertEquals("London", cities[0].name)
        assertEquals("United Kingdom", cities[0].country)
    }

    @Test
    fun `searchCities returns empty list when API returns null results`() = runTest {
        coEvery { geocodingApi.searchCities("xyz", 5) } returns GeocodingResponse(results = null)

        val result = repository.searchCities("xyz")

        assertTrue(result.isSuccess)
        assertEquals(emptyList<Any>(), result.getOrNull())
    }

    @Test
    fun `searchCities returns failure on exception`() = runTest {
        coEvery { geocodingApi.searchCities(any(), any()) } throws RuntimeException("Network error")

        val result = repository.searchCities("London")

        assertTrue(result.isFailure)
        assertEquals("Network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getWeather returns mapped WeatherData on success`() = runTest {
        coEvery {
            weatherApi.getWeather(51.5, -0.12, true, any())
        } returns WeatherResponse(
            currentWeather = CurrentWeather(
                temperature = 15.0,
                windspeed = 12.0,
                weathercode = 1,
                time = "2024-01-01T12:00"
            ),
            hourly = HourlyData(
                time = listOf("2024-01-01T00:00"),
                humidity = listOf(72),
                pressure = listOf(1013.0),
                windspeed = listOf(12.0)
            )
        )

        val result = repository.getWeather("London", 51.5, -0.12)

        assertTrue(result.isSuccess)
        val weather = result.getOrNull()!!
        assertEquals("London", weather.cityName)
        assertEquals(15.0, weather.temperature, 0.01)
        assertEquals("Partly Cloudy", weather.condition)
        assertEquals(72, weather.humidity)
        assertEquals(12.0, weather.windSpeed, 0.01)
        assertEquals(1013.0, weather.pressure, 0.01)
    }

    @Test
    fun `getWeather returns failure when currentWeather is null`() = runTest {
        coEvery {
            weatherApi.getWeather(any(), any(), any(), any())
        } returns WeatherResponse(currentWeather = null, hourly = null)

        val result = repository.getWeather("London", 51.5, -0.12)

        assertTrue(result.isFailure)
    }

    @Test
    fun `weathercode maps correctly to condition strings`() = runTest {
        val testCases = mapOf(
            0 to "Clear Sky",
            1 to "Partly Cloudy",
            61 to "Rainy",
            95 to "Thunderstorm"
        )

        testCases.forEach { (code, expectedCondition) ->
            coEvery {
                weatherApi.getWeather(any(), any(), any(), any())
            } returns WeatherResponse(
                currentWeather = CurrentWeather(20.0, 10.0, code, "2024-01-01"),
                hourly = HourlyData(null, listOf(50), listOf(1010.0), null)
            )

            val result = repository.getWeather("City", 0.0, 0.0)
            assertEquals(expectedCondition, result.getOrNull()?.condition)
        }
    }
}
