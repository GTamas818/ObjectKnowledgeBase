package com.objectknowledgebase.testapp.data.dto

data class MobileKnowledgeResponse(
    val displayName: String,
    val description: String?,
    val documents: List<MobileDocumentResponse>
)