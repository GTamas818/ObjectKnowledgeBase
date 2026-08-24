/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.repository.RepositoryResult
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import hu.bme.aut.arobjectdetection.java.ui.state.KnowledgeUiState
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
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

                val (items, serverAvailable) = if (label.isBlank()) {
                    val result = repository.getAllKnowledge(name, version)
                    result.data.knowledgeObjects to result.isServerAvailable
                } else {
                    val result = repository.getKnowledge(name, version, label)
                    listOf(result.data) to result.isServerAvailable
                }

                _uiState.update {
                    it.copy(
                        isLoadingModel = false,
                        knowledgeList = items,
                        isServerAvailable = serverAvailable
                    )
                }

                Log.d("KnowledgeViewModel", "Loaded ${items.size} objects")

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
                val results = mutableListOf<MobileKnowledgeResponse>()
                var serverAvailable = true
                labels.forEach { label ->
                    try {
                        val result = repository.getKnowledge(name, version, label)
                        results.add(result.data)
                        if (!result.isServerAvailable) serverAvailable = false
                    } catch (e: Exception) {
                        // Skip if 404 or other error for a specific label
                        Log.w("KnowledgeViewModel", "Failed to fetch for label: $label", e)
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoadingLabels = false,
                        labelKnowledgeList = results,
                        isServerAvailable = serverAvailable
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
