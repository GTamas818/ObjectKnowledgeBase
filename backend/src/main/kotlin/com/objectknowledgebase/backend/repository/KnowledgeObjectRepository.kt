package com.objectknowledgebase.backend.repository

import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface KnowledgeObjectRepository : JpaRepository<KnowledgeObject, Long> {

    fun findByMlModelAndMlLabel(
        mlModel: MlModel,
        mlLabel: String
    ): Optional<KnowledgeObject>

    fun existsByMlModelAndMlLabel(
        mlModel: MlModel,
        mlLabel: String
    ): Boolean

    fun findByMlModel(
        mlModel: MlModel
    ): List<KnowledgeObject>
}