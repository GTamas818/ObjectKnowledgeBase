package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateKnowledgeObjectRequest
import com.objectknowledgebase.backend.dto.request.UpdateKnowledgeObjectRequest
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class KnowledgeObjectService(
    private val knowledgeObjectRepository: KnowledgeObjectRepository,
    private val mlModelRepository: MlModelRepository,
    private val documentRepository: DocumentRepository,
    private val storageService: StorageService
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
                ModelNotFoundException(
                    "ML model with id '${request.mlModelId}' was not found."
                )
            }

        if (knowledgeObjectRepository.existsByMlModelAndMlLabel(mlModel, request.mlLabel)) {
            throw DuplicateResourceException(
                "Knowledge object with ml_model '${mlModel.name}-${mlModel.version}' and ml_label '${request.mlLabel}' already exists."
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

        // Check for duplicate knowledge object on the selected model, excluding the current entity
        val existing = knowledgeObjectRepository.findByMlModelAndMlLabel(mlModel, request.mlLabel)
        if (existing.isPresent && existing.get().id != id) {
            throw DuplicateResourceException(
                "Knowledge object with ml_model '${mlModel.name}-${mlModel.version}' and ml_label '${request.mlLabel}' already exists."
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

        val documents = documentRepository.findAllByKnowledgeObject(entity)
        documentRepository.deleteAll(documents)
        documents.forEach { document -> storageService.delete(document.storedFileName) }
        knowledgeObjectRepository.delete(entity)
    }

    @Transactional(readOnly = true)
    fun findByModel(modelId: Long): List<KnowledgeObject> {
        val mlModel = mlModelRepository.findById(modelId)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '$modelId' was not found."
                )
            }

        return knowledgeObjectRepository.findByMlModel(mlModel)
    }

    @Transactional
    fun bulkDelete(ids: List<Long>) {
        ids.forEach { delete(it) }
    }

    @Transactional
    fun reassign(ids: List<Long>, targetModelId: Long): List<KnowledgeObject> {
        val targetModel = mlModelRepository.findById(targetModelId)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '$targetModelId' was not found."
                )
            }

        val toMove = ids.map { findById(it) }
        val moving = toMove.filter { it.mlModel.id != targetModel.id }

        if (moving.isEmpty()) return toMove

        val labels = moving.map { it.mlLabel }
        val duplicatesInBatch = labels.groupingBy { it }.eachCount().filter { it.value > 1 }
        if (duplicatesInBatch.isNotEmpty()) {
            val dupNames = duplicatesInBatch.keys.joinToString(", ")
            throw DuplicateResourceException("Duplicate ml_label values in moving set: $dupNames")
        }

        val existingLabels = knowledgeObjectRepository.findByMlModel(targetModel).map { it.mlLabel }.toSet()
        val conflicts = labels.filter { existingLabels.contains(it) }
        if (conflicts.isNotEmpty()) {
            val conflictNames = conflicts.distinct().joinToString(", ")
            throw DuplicateResourceException("Conflicting ml_label(s) on target model: $conflictNames")
        }

        moving.forEach { ko ->
            ko.mlModel = targetModel
        }

        return knowledgeObjectRepository.saveAll(toMove)
    }
}