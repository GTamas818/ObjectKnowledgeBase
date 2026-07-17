package com.objectknowledgebase.backend.mapper

import com.objectknowledgebase.backend.dto.response.MlModelResponse
import com.objectknowledgebase.backend.entity.MlModel
import org.springframework.stereotype.Component

@Component
class MlModelMapper {

    fun toResponse(entity: MlModel): MlModelResponse {
        return MlModelResponse(
            entity.id,
            entity.name,
            entity.version,
            entity.description
        )
    }

    fun toResponseList(
        entities: List<MlModel>
    ): List<MlModelResponse> {
        return entities.map { toResponse(it) }
    }
}