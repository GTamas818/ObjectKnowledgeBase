package com.objectknowledgebase.backend.dto.response

data class MobileKnowledgeResponse (
    val displayName: String,
    val description: String?,
    val documents: List<MobileDocumentResponse>
)