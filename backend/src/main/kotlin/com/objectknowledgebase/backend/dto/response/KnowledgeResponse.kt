package com.objectknowledgebase.backend.dto.response

data class KnowledgeResponse (
    val displayName: String,
    val description: String?,
    val documents: List<DocumentResponse>
)