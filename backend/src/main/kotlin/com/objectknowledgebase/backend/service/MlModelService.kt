package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateMlModelRequest
import com.objectknowledgebase.backend.dto.request.UpdateMlModelRequest
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.ModelInUseException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service

@Service
class MlModelService(
    private val mlModelRepository: MlModelRepository,
    private val knowledgeObjectRepository: KnowledgeObjectRepository
) {

    fun findAll(): List<MlModel> = mlModelRepository.findAll()

    fun findById(id: Long): MlModel {
        return mlModelRepository
            .findById(id)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '$id' was not found."
                )
            }
    }

    fun create(
        request: CreateMlModelRequest
    ): MlModel {
        if (mlModelRepository.existsByNameAndVersion(request.name, request.version)) {
            throw DuplicateResourceException(
                "ML model with name '${request.name}' and version '${request.version}' already exists."
            )
        }

        val mlModel = MlModel(
            name = request.name,
            version = request.version,
            description = request.description
        )

        return mlModelRepository.save(mlModel)
    }

    fun update(
        id: Long,
        request: UpdateMlModelRequest
    ): MlModel {
        // Check for duplicate ML model, excluding the current entity
        val existing = mlModelRepository.findByNameAndVersion(request.name, request.version)
        if (existing.isPresent && existing.get().id != id) {
            throw DuplicateResourceException(
                "ML model with name '${request.name}' and version '${request.version}' already exists."
            )
        }

        val model = mlModelRepository.findById(id)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '$id' was not found."
                )
            }

        model.name = request.name
        model.version = request.version
        model.description = request.description

        return mlModelRepository.save(model)
    }

    fun delete(id: Long) {
        val model = mlModelRepository.findById(id)
            .orElseThrow {
                ModelNotFoundException(
                    "ML model with id '$id' was not found."
                )
            }

        val linked = knowledgeObjectRepository.findByMlModel(model)
        if (linked.isNotEmpty()) {
            throw ModelInUseException(
                "ML model with id '$id' is referenced by existing knowledge objects and cannot be deleted."
            )
        }

        mlModelRepository.delete(model)
    }
}