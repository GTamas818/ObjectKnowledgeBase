/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ml

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    fun fetchDisplayName(label: String, model: String, version: String) {
        if (displayNameMap.containsKey(label)) return

        viewModelScope.launch {
            try {
                val response = repository.getKnowledge(model, version, label)
                displayNameMap = displayNameMap + (label to response.displayName)
            } catch (e: Exception) {
                // Silently fail, AR will use the raw label
            }
        }
    }

    fun clearDetectedLabels() {
        detectedLabels = emptySet()
        displayNameMap = emptyMap()
    }

    fun setScanningActive(active: Boolean) {
        isScanning = active
    }

    fun setResetEnabled(enabled: Boolean) {
        canReset = enabled
    }

    fun showSnackbar(message: String) {
        snackbarMessage = message
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }
}
