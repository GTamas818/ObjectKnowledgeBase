/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import hu.bme.aut.arobjectdetection.java.ui.state.KnowledgeUiState
import hu.bme.aut.arobjectdetection.java.ui.state.LabeledKnowledge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KnowledgeViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(KnowledgeUiState())
    val uiState: StateFlow<KnowledgeUiState> = _uiState.asStateFlow()

    fun loadKnowledge(
        name: String,
        version: String,
        label: String
    ) {
        if (_uiState.value.isLoadingModel) return

        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoadingModel = true,
                    knowledgeList = emptyList(),
                    downloadedFiles = emptyMap(),
                    error = null
                )
            }

            Log.d("KnowledgeViewModel", "Loading: $name $version label: $label")

            try {

                val responseList = if (label.isBlank()) {
                    repository.getAllKnowledge(name, version).knowledgeObjects.map { 
                        LabeledKnowledge(it.displayName, it) // Fallback label to display name for bulk search
                    }
                } else {
                    listOf(LabeledKnowledge(label, repository.getKnowledge(name, version, label)))
                }

                _uiState.update {
                    it.copy(
                        isLoadingModel = false,
                        knowledgeList = responseList
                    )
                }

                Log.d("KnowledgeViewModel", "Loaded ${responseList.size} objects")

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        isLoadingModel = false,
                        error = e.message ?: "Unknown error"
                    )
                }

                Log.e("KnowledgeViewModel", "Error", e)

            }

        }

    }

    fun loadKnowledgeForLabels(
        name: String,
        version: String,
        labels: List<String>
    ) {
        if (_uiState.value.isLoadingLabels) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLabels = true,
                    labelKnowledgeList = emptyList(),
                    error = null
                )
            }

            try {
                val results = mutableListOf<LabeledKnowledge>()
                labels.forEach { label ->
                    try {
                        val response = repository.getKnowledge(name, version, label)
                        results.add(LabeledKnowledge(label, response))
                    } catch (e: Exception) {
                        // Skip if 404 or other error for a specific label
                        Log.w("KnowledgeViewModel", "Failed to fetch for label: $label", e)
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoadingLabels = false,
                        labelKnowledgeList = results
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingLabels = false,
                        error = e.message ?: "Unknown error"
                    )
                }
            }
        }
    }

    fun downloadDocument(
        context: Context,
        id: Long,
        fileName: String
    ) {
        viewModelScope.launch {

            _uiState.update { it.copy(isDownloading = true, error = null) }

            try {

                val storage = DocumentStorage(context)

                val file = repository.downloadDocument(
                    id,
                    fileName,
                    storage
                )

                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadedFiles = it.downloadedFiles + (id to file)
                    )
                }

            } catch (e: Exception) {

                Log.e("KnowledgeViewModel", "Download error", e)

                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        error = "Download error: ${e.message}"
                    )
                }
            }
        }
    }
}