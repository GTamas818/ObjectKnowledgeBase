package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service

@Service
class MobileKnowledgeService(
    private val mlModelRepository : MlModelRepository,
    private val knowledgeObjectRepository : KnowledgeObjectRepository,
    private val documentRepository: DocumentRepository
) {

    fun findModel(
        name: String,
        version: String
    ): MlModel {
        return mlModelRepository
            .findByNameAndVersion(name, version)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model '$name' version '$version' was not found."
                )
            }
    }

    fun findKnowledgeObject(
        model: MlModel,
        label: String
    ): KnowledgeObject {
        return knowledgeObjectRepository
            .findByMlModelAndMlLabel(model, label)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with model '${model.name}-${model.version}' label '$label' does not exist."
                )
            }
    }

    fun findAllKnowledgeObjects(
        model: MlModel
    ): List<KnowledgeObject> = knowledgeObjectRepository.findByMlModel(model)

    fun findDocuments(
        knowledgeObject: KnowledgeObject
    ): List<Document> = documentRepository.findAllByKnowledgeObject(knowledgeObject)

}