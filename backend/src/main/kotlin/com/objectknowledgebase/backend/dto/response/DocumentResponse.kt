package com.objectknowledgebase.backend.dto.response

import java.time.OffsetDateTime

data class DocumentResponse (
    val id: Long,
    val knowledgeObjectId: Long,
    val knowledgeObjectName: String,
    val fileName: String,
    val contentType: String,
    val fileSize: Long,
    val uploadedAt: OffsetDateTime
)