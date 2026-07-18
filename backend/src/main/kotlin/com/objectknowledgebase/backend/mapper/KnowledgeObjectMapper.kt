package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.KnowledgeObjectResponse
import com.objectknowledgebase.backend.entity.KnowledgeObject
import org.springframework.stereotype.Component

@Component
class KnowledgeObjectMapper {

    fun toResponse(entity: KnowledgeObject): KnowledgeObjectResponse {
        return KnowledgeObjectResponse(
            entity.id,
            entity.mlModel.id,
            entity.mlModel.name,
            entity.mlModel.version,
            entity.mlLabel,
            entity.displayName,
            entity.description
        )
    }

    fun toResponseList(
        entities: List<KnowledgeObject>
    ): List<KnowledgeObjectResponse> {
        return entities.map { toResponse(it) }
    }
}