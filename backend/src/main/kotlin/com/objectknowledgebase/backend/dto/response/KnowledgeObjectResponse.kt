package com.objectknowledgebase.backend.dto.response

data class KnowledgeObjectResponse(
    val id: Long,
    val mlModelId: Long,
    val modelName: String,
    val modelVersion: String,
    val mlLabel: String,
    val displayName: String,
    val description: String?
)