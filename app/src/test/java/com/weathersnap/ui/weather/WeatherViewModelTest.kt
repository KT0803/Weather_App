package com.weathersnap.ui.weather

import app.cash.turbine.test
import com.weathersnap.data.model.CityResult
import com.weathersnap.data.model.WeatherData
import com.weathersnap.data.repository.WeatherRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private lateinit var repository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel = WeatherViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is empty`() = runTest {
        val state = viewModel.uiState.value
        assertEquals("", state.searchQuery)
        assertTrue(state.citySuggestions.isEmpty())
        assertFalse(state.showSuggestions)
        assertNull(state.weatherData)
    }

    @Test
    fun `short query does not trigger suggestions`() = runTest {
        viewModel.onSearchQueryChanged("Lo")
        val state = viewModel.uiState.value
        assertFalse(state.showSuggestions)
        assertTrue(state.citySuggestions.isEmpty())
    }

    @Test
    fun `query longer than 2 chars triggers city suggestions`() = runTest {
        val cities = listOf(CityResult("London", 51.5, -0.12, "UK", "England"))
        coEvery { repository.searchCities("Lon") } returns Result.success(cities)

        viewModel.uiState.test {
            awaitItem() // initial state
            viewModel.onSearchQueryChanged("Lon")
            awaitItem() // loading state update
            testDispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()
            assertEquals(1, state.citySuggestions.size)
            assertEquals("London", state.citySuggestions[0].name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `same query uses cache and avoids duplicate API call`() = runTest {
        val cities = listOf(CityResult("London", 51.5, -0.12, "UK", "England"))
        coEvery { repository.searchCities("Lon") } returns Result.success(cities)

        viewModel.onSearchQueryChanged("Lon")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSearchQueryChanged("Lon") // second call
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.searchCities("Lon") }
    }

    @Test
    fun `city selection fetches weather`() = runTest {
        val city = CityResult("London", 51.5, -0.12, "UK", "England")
        val weather = WeatherData("London", 15.0, "Clear Sky", 60, 10.0, 1013.0, 51.5, -0.12)
        coEvery { repository.getWeather("London", 51.5, -0.12) } returns Result.success(weather)

        viewModel.onCitySelected(city)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.weatherData)
        assertEquals("London", state.weatherData?.cityName)
        assertFalse(state.showSuggestions)
    }

    @Test
    fun `weather fetch failure sets error message`() = runTest {
        val city = CityResult("Badcity", 0.0, 0.0, null, null)
        coEvery { repository.getWeather(any(), any(), any()) } returns Result.failure(
            RuntimeException("Network down")
        )

        viewModel.onCitySelected(city)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Network down", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `clearError clears error message`() = runTest {
        val city = CityResult("Badcity", 0.0, 0.0, null, null)
        coEvery { repository.getWeather(any(), any(), any()) } returns Result.failure(
            RuntimeException("Network down")
        )
        viewModel.onCitySelected(city)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
