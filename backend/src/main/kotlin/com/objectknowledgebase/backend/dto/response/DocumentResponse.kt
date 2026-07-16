package com.objectknowledgebase.backend.dto.response

data class DocumentResponse (
    val id: Long,
    val fileName: String,
    val contentType: String,
    val fileSize: Long,
)