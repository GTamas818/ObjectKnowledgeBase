package com.objectknowledgebase.backend.dto.response

data class DashboardResponse(
    val mlModelCount: Long,
    val knowledgeObjectCount: Long,
    val documentCount: Long,
    val recentDocuments: List<DocumentResponse>,
    val backend: Boolean,
    val database: Boolean,
    val storage: Boolean
)