package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.MobileDocumentResponse
import com.objectknowledgebase.backend.entity.Document
import org.springframework.stereotype.Component

@Component
class MobileDocumentMapper {

    fun toResponse(document: Document): MobileDocumentResponse {
        return MobileDocumentResponse(
            id = document.id,
            fileName = document.originalFileName,
            downloadUrl = "/api/mobile/documents/${document.id}/download"
        )
    }
}