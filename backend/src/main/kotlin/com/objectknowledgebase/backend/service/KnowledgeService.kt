package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service
import java.util.Optional

@Service
class KnowledgeService(
    private val mlModelRepository : MlModelRepository,
    private val knowledgeObjectRepository : KnowledgeObjectRepository,
    private val documentRepository: DocumentRepository
) {

    fun findModel(
        name: String,
        version: String
    ): Optional<MlModel> = mlModelRepository.findByNameAndVersion(name, version)

    fun findKnowledgeObjects(
        model: MlModel,
        label: String
    ): Optional<KnowledgeObject> = knowledgeObjectRepository.findByMlModelAndMlLabel(model, label)

    fun findDocuments(
        knowledgeObject: KnowledgeObject
    ): List<Document> = documentRepository.findAllByKnowledgeObject(knowledgeObject)

}