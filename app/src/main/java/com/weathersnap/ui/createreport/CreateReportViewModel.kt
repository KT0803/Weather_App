package com.weathersnap.ui.createreport

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weathersnap.data.db.ReportEntity
import com.weathersnap.data.model.WeatherData
import com.weathersnap.data.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class CreateReportUiState(
    val weatherData: WeatherData? = null,
    val compressedImagePath: String? = null,
    val originalSizeBytes: Long = 0L,
    val compressedSizeBytes: Long = 0L,
    val notes: String = "",
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null
)

private const val KEY_WEATHER = "draft_weather"
private const val KEY_IMAGE_PATH = "draft_image_path"
private const val KEY_ORIGINAL_SIZE = "draft_original_size"
private const val KEY_COMPRESSED_SIZE = "draft_compressed_size"
private const val KEY_NOTES = "draft_notes"

@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateReportUiState())
    val uiState: StateFlow<CreateReportUiState> = _uiState.asStateFlow()

    init {
        // Restore draft state from SavedStateHandle (survives config changes + process death)
        val restoredWeather = savedStateHandle.get<WeatherData>(KEY_WEATHER)
        val restoredImagePath = savedStateHandle.get<String>(KEY_IMAGE_PATH)
        val restoredOriginalSize = savedStateHandle.get<Long>(KEY_ORIGINAL_SIZE) ?: 0L
        val restoredCompressedSize = savedStateHandle.get<Long>(KEY_COMPRESSED_SIZE) ?: 0L
        val restoredNotes = savedStateHandle.get<String>(KEY_NOTES) ?: ""

        _uiState.update {
            it.copy(
                weatherData = restoredWeather,
                compressedImagePath = restoredImagePath,
                originalSizeBytes = restoredOriginalSize,
                compressedSizeBytes = restoredCompressedSize,
                notes = restoredNotes
            )
        }
    }

    fun initWithWeatherData(weatherData: WeatherData) {
        // Only set if not already restored from SavedStateHandle (avoid overwrite on config change)
        if (_uiState.value.weatherData == null) {
            _uiState.update { it.copy(weatherData = weatherData) }
            savedStateHandle[KEY_WEATHER] = weatherData
        }
    }

    fun onImageCaptured(
        compressedImagePath: String,
        originalSizeBytes: Long,
        compressedSizeBytes: Long
    ) {
        _uiState.update {
            it.copy(
                compressedImagePath = compressedImagePath,
                originalSizeBytes = originalSizeBytes,
                compressedSizeBytes = compressedSizeBytes
            )
        }
        savedStateHandle[KEY_IMAGE_PATH] = compressedImagePath
        savedStateHandle[KEY_ORIGINAL_SIZE] = originalSizeBytes
        savedStateHandle[KEY_COMPRESSED_SIZE] = compressedSizeBytes
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
        savedStateHandle[KEY_NOTES] = notes
    }

    fun saveReport(onSuccess: () -> Unit) {
        val state = _uiState.value
        val weather = state.weatherData ?: return
        val imagePath = state.compressedImagePath ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching {
                reportRepository.insertReport(
                    ReportEntity(
                        cityName = weather.cityName,
                        temperature = weather.temperature,
                        condition = weather.condition,
                        humidity = weather.humidity,
                        windSpeed = weather.windSpeed,
                        pressure = weather.pressure,
                        imagePath = imagePath,
                        originalSizeBytes = state.originalSizeBytes,
                        compressedSizeBytes = state.compressedSizeBytes,
                        notes = state.notes,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }.fold(
                onSuccess = {
                    // Clear draft from SavedStateHandle AFTER successful insert
                    clearDraft()
                    _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Failed to save report"
                        )
                    }
                }
            )
        }
    }

    fun discardDraft() {
        // Delete the compressed image file to avoid leaks
        _uiState.value.compressedImagePath?.let { path ->
            File(path).delete()
        }
        clearDraft()
    }

    private fun clearDraft() {
        savedStateHandle.remove<WeatherData>(KEY_WEATHER)
        savedStateHandle.remove<String>(KEY_IMAGE_PATH)
        savedStateHandle.remove<Long>(KEY_ORIGINAL_SIZE)
        savedStateHandle.remove<Long>(KEY_COMPRESSED_SIZE)
        savedStateHandle.remove<String>(KEY_NOTES)
        _uiState.update {
            it.copy(
                compressedImagePath = null,
                originalSizeBytes = 0L,
                compressedSizeBytes = 0L,
                notes = ""
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
