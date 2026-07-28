package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.DocumentResponse
import com.objectknowledgebase.backend.entity.Document
import org.springframework.stereotype.Component

@Component
class DocumentMapper {

    fun toResponse(document: Document): DocumentResponse {
        return DocumentResponse(
            id = document.id,
            knowledgeObjectId = document.knowledgeObject.id,
            knowledgeObjectName = document.knowledgeObject.displayName,
            fileName = document.originalFileName,
            contentType = document.contentType,
            fileSize = document.fileSize,
            uploadedAt = document.uploadedAt
        )
    }

    fun toResponseList(documents: List<Document>): List<DocumentResponse> {
        return documents.map { toResponse(it) }
    }
}