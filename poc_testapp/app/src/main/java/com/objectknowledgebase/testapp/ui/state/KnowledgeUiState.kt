package com.objectknowledgebase.testapp.ui.state

import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeResponse

data class KnowledgeUiState(

    val isLoading: Boolean = false,

    val knowledge: MobileKnowledgeResponse? = null,

    val error: String? = null
)