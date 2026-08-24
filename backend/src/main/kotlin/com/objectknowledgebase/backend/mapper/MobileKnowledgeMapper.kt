package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.MobileKnowledgeResponse
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import org.springframework.stereotype.Component

@Component
class MobileKnowledgeMapper(
    private val mobileDocumentMapper: MobileDocumentMapper
) {

    fun toResponse(
        knowledgeObject: KnowledgeObject,
        documents: List<Document>
    ): MobileKnowledgeResponse {
        return MobileKnowledgeResponse(
            knowledgeObject.mlLabel,
            knowledgeObject.displayName,
            knowledgeObject.description,
            documents.map { mobileDocumentMapper.toResponse(it) }
        )
    }
}