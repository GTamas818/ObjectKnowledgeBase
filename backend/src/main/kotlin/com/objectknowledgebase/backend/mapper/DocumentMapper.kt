package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.DocumentResponse
import com.objectknowledgebase.backend.entity.Document
import org.springframework.stereotype.Component

@Component
class DocumentMapper {

    fun toResponse(document: Document): DocumentResponse {
        return DocumentResponse(
            document.id,
            document.originalFileName,
            document.contentType,
            document.fileSize
        )
    }
}