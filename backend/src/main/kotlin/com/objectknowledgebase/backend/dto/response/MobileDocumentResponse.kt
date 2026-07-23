package com.objectknowledgebase.backend.dto.response

data class MobileDocumentResponse (
    val id: Long,
    val fileName: String,
    val downloadUrl: String
)