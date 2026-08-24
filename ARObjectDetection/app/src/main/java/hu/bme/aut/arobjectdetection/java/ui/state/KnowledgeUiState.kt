/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.state

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import java.io.File

data class KnowledgeUiState(

    val isLoadingModel: Boolean = false,

    val isLoadingLabels: Boolean = false,

    val isDownloading: Boolean = false,

    val knowledgeList: List<MobileKnowledgeResponse> = emptyList(),

    val labelKnowledgeList: List<MobileKnowledgeResponse> = emptyList(),

    val downloadedFiles: Map<Long, File> = emptyMap(),

    val isServerAvailable: Boolean = true,

    val error: String? = null
)
