/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    val markerSize: StateFlow<Float> = settingsRepository.markerSize.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f
    )

    val markerColor: StateFlow<Int> = settingsRepository.markerColor.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), Color.BLUE
    )

    val labelSize: StateFlow<Float> = settingsRepository.labelSize.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 14f
    )

    val labelColor: StateFlow<Int> = settingsRepository.labelColor.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), Color.WHITE
    )

    val arrowSize: StateFlow<Float> = settingsRepository.arrowSize.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f
    )

    val aiMode: StateFlow<String> = settingsRepository.aiMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "AUTO"
    )

    fun updateMarkerSize(size: Float) {
        viewModelScope.launch { settingsRepository.updateMarkerSize(size) }
    }

    fun updateMarkerColor(color: Int) {
        viewModelScope.launch { settingsRepository.updateMarkerColor(color) }
    }

    fun updateLabelSize(size: Float) {
        viewModelScope.launch { settingsRepository.updateLabelSize(size) }
    }

    fun updateLabelColor(color: Int) {
        viewModelScope.launch { settingsRepository.updateLabelColor(color) }
    }

    fun updateArrowSize(size: Float) {
        viewModelScope.launch { settingsRepository.updateArrowSize(size) }
    }

    fun updateAiMode(mode: String) {
        viewModelScope.launch { settingsRepository.updateAiMode(mode) }
    }
}

class SettingsViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(SettingsRepository(context)) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
