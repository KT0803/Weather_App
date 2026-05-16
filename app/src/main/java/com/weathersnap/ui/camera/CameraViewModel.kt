package com.weathersnap.ui.camera

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import android.graphics.BitmapFactory
import javax.inject.Inject

data class CameraUiState(
    val isCapturing: Boolean = false,
    val captureError: String? = null
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun onCaptureStarted() {
        _uiState.update { it.copy(isCapturing = true, captureError = null) }
    }

    fun onCaptureError(error: String) {
        _uiState.update { it.copy(isCapturing = false, captureError = error) }
    }

    fun compressImage(
        tempFile: File,
        onResult: (compressedPath: String, originalBytes: Long, compressedBytes: Long) -> Unit
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val originalBytes = tempFile.length()
                val original = BitmapFactory.decodeFile(tempFile.absolutePath)
                val compressed = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
                FileOutputStream(compressed).use { out ->
                    original.compress(android.graphics.Bitmap.CompressFormat.JPEG, 40, out)
                }
                original.recycle()
                val compressedBytes = compressed.length()
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(compressed.absolutePath, originalBytes, compressedBytes)
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(captureError = null) }
    }
}
