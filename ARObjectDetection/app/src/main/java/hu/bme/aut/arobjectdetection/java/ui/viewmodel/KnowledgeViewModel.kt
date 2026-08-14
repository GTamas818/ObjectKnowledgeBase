package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import hu.bme.aut.arobjectdetection.java.ui.state.KnowledgeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
        if (_uiState.value.isLoading) return

        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoading = true,
                    knowledgeList = emptyList(),
                    downloadedFiles = emptyMap(),
                    error = null
                )
            }

            Log.d("KnowledgeViewModel", "Loading: $model $version label: $label")

            try {

                val responseList = if (label.isBlank()) {
                    repository.getAllKnowledge(model, version).knowledgeObjects
                } else {
                    listOf(repository.getKnowledge(model, version, label))
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        knowledgeList = responseList
                    )
                }

                Log.d("KnowledgeViewModel", "Loaded ${responseList.size} objects")

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Unknown error"
                    )
                }

                Log.e("KnowledgeViewModel", "Error", e)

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