package com.objectknowledgebase.testapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.objectknowledgebase.testapp.data.repository.KnowledgeRepository
import com.objectknowledgebase.testapp.ui.state.KnowledgeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class KnowledgeViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(KnowledgeUiState())
    val uiState: StateFlow<KnowledgeUiState> = _uiState.asStateFlow()

    fun loadKnowledge(
        model: String,
        version: String,
        label: String
    ) {

        viewModelScope.launch {

            _uiState.value = KnowledgeUiState(
                isLoading = true
            )

            Log.d("KnowledgeViewModel", "Loading: $model $version label: $label")

            try {

                val response = repository.getKnowledge(
                    model,
                    version,
                    label
                )

                _uiState.value = KnowledgeUiState(
                    knowledge = response
                )

                Log.d("KnowledgeViewModel", "Loaded: ${response.displayName}")

            } catch (e: Exception) {

                _uiState.value = KnowledgeUiState(
                    error = e.message ?: "Unknown error"
                )

                Log.e("KnowledgeViewModel", "Error", e)

            }

        }

    }
}