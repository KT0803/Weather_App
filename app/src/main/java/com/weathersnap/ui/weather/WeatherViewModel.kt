package com.weathersnap.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weathersnap.data.model.CityResult
import com.weathersnap.data.model.WeatherData
import com.weathersnap.data.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WeatherUiState(
    val searchQuery: String = "",
    val citySuggestions: List<CityResult> = emptyList(),
    val showSuggestions: Boolean = false,
    val weatherData: WeatherData? = null,
    val isLoadingSuggestions: Boolean = false,
    val isLoadingWeather: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    // In-memory cache: query -> list of city results
    private val suggestionsCache = mutableMapOf<String, List<CityResult>>()

    private var searchJob: Job? = null

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, showSuggestions = query.length > 2) }
        if (query.length > 2) {
            fetchSuggestions(query)
        } else {
            _uiState.update { it.copy(citySuggestions = emptyList(), showSuggestions = false) }
        }
    }

    private fun fetchSuggestions(query: String) {
        // Check cache first
        suggestionsCache[query]?.let { cached ->
            _uiState.update { it.copy(citySuggestions = cached, showSuggestions = true) }
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSuggestions = true) }
            weatherRepository.searchCities(query).fold(
                onSuccess = { results ->
                    suggestionsCache[query] = results
                    _uiState.update {
                        it.copy(
                            citySuggestions = results,
                            showSuggestions = results.isNotEmpty(),
                            isLoadingSuggestions = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSuggestions = false,
                            errorMessage = error.message ?: "Failed to fetch city suggestions"
                        )
                    }
                }
            )
        }
    }

    fun onCitySelected(city: CityResult) {
        _uiState.update {
            it.copy(
                searchQuery = city.displayName,
                showSuggestions = false,
                citySuggestions = emptyList()
            )
        }
        fetchWeather(city)
    }

    private fun fetchWeather(city: CityResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherData = null) }
            weatherRepository.getWeather(city.name, city.latitude, city.longitude).fold(
                onSuccess = { weather ->
                    _uiState.update { it.copy(weatherData = weather, isLoadingWeather = false) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            errorMessage = error.message ?: "Failed to fetch weather"
                        )
                    }
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
