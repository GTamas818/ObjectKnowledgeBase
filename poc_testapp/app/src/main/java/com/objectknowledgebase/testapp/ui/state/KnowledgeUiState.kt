package com.objectknowledgebase.testapp.ui.state

import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeResponse
import java.io.File

data class KnowledgeUiState(

    val isLoading: Boolean = false,

    val isDownloading: Boolean = false,

    val knowledgeList: List<MobileKnowledgeResponse> = emptyList(),

    val downloadedFiles: Map<Long, File> = emptyMap(),

    val error: String? = null
)