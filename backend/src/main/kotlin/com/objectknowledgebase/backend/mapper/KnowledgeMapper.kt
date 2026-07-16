package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.KnowledgeResponse
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import org.springframework.stereotype.Component

@Component
class KnowledgeMapper(
    private val documentMapper: DocumentMapper
) {

    fun toResponse(
        knowledgeObject: KnowledgeObject,
        documents: List<Document>
    ): KnowledgeResponse {
        return KnowledgeResponse(
            knowledgeObject.displayName,
            knowledgeObject.description,
            documents.map { documentMapper.toResponse(it) }
        )
    }
}