package com.objectknowledgebase.backend.dto.response

data class MobileKnowledgeResponse (
    val label: String,
    val displayName: String,
    val description: String?,
    val documents: List<MobileDocumentResponse>
)