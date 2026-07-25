package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateKnowledgeObjectRequest
import com.objectknowledgebase.backend.dto.request.UpdateKnowledgeObjectRequest
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class KnowledgeObjectService(
    private val knowledgeObjectRepository: KnowledgeObjectRepository,
    private val mlModelRepository: MlModelRepository
) {

    fun findAll(): List<KnowledgeObject> = knowledgeObjectRepository.findAll()

    fun findById(id: Long): KnowledgeObject {
        return knowledgeObjectRepository
            .findById(id)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id '$id' was not found."
                )
            }
    }

    fun create(
        request: CreateKnowledgeObjectRequest
    ): KnowledgeObject {
        val mlModel = mlModelRepository.findById(request.mlModelId)
            .orElseThrow {
                ModelNotFoundException("ML model with id '${request.mlModelId}' was not found.")
            }

        if (knowledgeObjectRepository.existsByMlModelAndMlLabel(mlModel, request.mlLabel)) {
            throw DuplicateResourceException(
                "Knowledge object with ml_model_id '${request.mlModelId}' and ml_label '${request.mlLabel}' already exists."
            )
        }

        val knowledgeObject = KnowledgeObject(
            mlModel = mlModel,
            mlLabel = request.mlLabel,
            displayName = request.displayName,
            description = request.description
        )

        return knowledgeObjectRepository.save(knowledgeObject)
    }

    fun update(
        id: Long,
        request: UpdateKnowledgeObjectRequest
    ): KnowledgeObject {
        val knowledgeObject = knowledgeObjectRepository.findById(id)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id '$id' was not found."
                )
            }

        val mlModel = mlModelRepository.findById(request.mlModelId)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '${request.mlModelId}' was not found."
                )
            }

        knowledgeObject.mlModel = mlModel
        knowledgeObject.mlLabel = request.mlLabel
        knowledgeObject.displayName = request.displayName
        knowledgeObject.description = request.description

        return knowledgeObjectRepository.save(knowledgeObject)
    }

    fun delete(id: Long) {
        val entity = knowledgeObjectRepository.findById(id)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id '$id' was not found."
                )
            }

        knowledgeObjectRepository.delete(entity)
    }
}