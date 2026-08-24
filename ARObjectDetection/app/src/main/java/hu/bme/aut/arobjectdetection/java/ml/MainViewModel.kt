/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ml

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository.getInstance()
) : ViewModel() {

    var isScanning by mutableStateOf(false)
        private set

    var canReset by mutableStateOf(false)
        private set

    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    var detectedLabels by mutableStateOf(setOf<String>())
        private set

    var displayNameMap by mutableStateOf(mapOf<String, String>())
        private set

    var knowledgeMap by mutableStateOf(mapOf<String, MobileKnowledgeResponse>())
        private set

    var thumbnailMap by mutableStateOf(mapOf<String, Bitmap>())
        private set

    var selectedLabel by mutableStateOf<String?>(null)
        private set

    var selectedObjectScreenPosition by mutableStateOf<Offset?>(null)
        private set

    var trackingStable by mutableStateOf(false)
        private set

    private var onScanTriggered: (() -> Unit)? = null
    private var onResetTriggered: (() -> Unit)? = null

    fun setOnScanTriggered(action: () -> Unit) {
        onScanTriggered = action
    }

    fun setOnResetTriggered(action: () -> Unit) {
        onResetTriggered = action
    }

    fun triggerScan() {
        if (!isScanning) {
            onScanTriggered?.invoke()
        }
    }

    fun triggerReset() {
        onResetTriggered?.invoke()
        clearDetectedLabels()
    }

    fun addDetectedLabel(label: String) {
        detectedLabels = detectedLabels + label
    }

    fun addThumbnail(label: String, bitmap: Bitmap) {
        thumbnailMap = thumbnailMap + (label to bitmap)
    }

    fun fetchKnowledge(label: String, name: String, version: String) {
        if (knowledgeMap.containsKey(label)) return

        viewModelScope.launch {
            try {
                val result = repository.getKnowledge(name, version, label)
                val response = result.data
                displayNameMap = displayNameMap + (label to response.displayName)
                knowledgeMap = knowledgeMap + (label to response)
            } catch (e: Exception) {
                // Silently fail, AR will use the raw label
            }
        }
    }

    fun selectLabel(label: String?) {
        selectedLabel = label
        if (label == null) {
            selectedObjectScreenPosition = null
        }
    }

    fun updateSelectedObjectPosition(position: Offset?) {
        selectedObjectScreenPosition = position
    }

    fun clearDetectedLabels() {
        detectedLabels = emptySet()
        displayNameMap = emptyMap()
        knowledgeMap = emptyMap()
        thumbnailMap = emptyMap()
        selectedLabel = null
        selectedObjectScreenPosition = null
    }

    fun setScanningActive(active: Boolean) {
        isScanning = active
    }

    fun setResetEnabled(enabled: Boolean) {
        canReset = enabled
    }

    fun updateTrackingStability(stable: Boolean) {
        trackingStable = stable
    }

    fun showSnackbar(message: String) {
        snackbarMessage = message
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }
}
