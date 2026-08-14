package hu.bme.aut.arobjectdetection.java.ui.state

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import java.io.File

data class KnowledgeUiState(

    val isLoading: Boolean = false,

    val isDownloading: Boolean = false,

    val knowledgeList: List<MobileKnowledgeResponse> = emptyList(),

    val downloadedFiles: Map<Long, File> = emptyMap(),

    val error: String? = null
)