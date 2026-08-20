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

    val knowledgeList: List<LabeledKnowledge> = emptyList(),

    val labelKnowledgeList: List<LabeledKnowledge> = emptyList(),

    val downloadedFiles: Map<Long, File> = emptyMap(),

    val error: String? = null
)

data class LabeledKnowledge(
    val label: String,
    val data: MobileKnowledgeResponse
)
