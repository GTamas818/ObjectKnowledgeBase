package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateMlModelRequest
import com.objectknowledgebase.backend.dto.request.UpdateMlModelRequest
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service

@Service
class MlModelService(
    private val repository: MlModelRepository
) {

    fun findAll(): List<MlModel> = repository.findAll()

    fun findById(id: Long): MlModel {
        return repository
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
        if (repository.existsByNameAndVersion(request.name, request.version)) {
            throw DuplicateResourceException(
                "Ml model with name '${request.name}' and version '${request.version}' already exists."
            )
        }

        val mlModel = MlModel(
            name = request.name,
            version = request.version,
            description = request.description
        )

        return repository.save(mlModel)
    }

    fun update(
        id: Long,
        request: UpdateMlModelRequest
    ): MlModel {
        val model = repository.findById(id)
            .orElseThrow {
                ModelNotFoundException(
                    "Ml model with id '$id' was not found."
                )
            }

        model.name = request.name
        model.version = request.version
        model.description = request.description

        return repository.save(model)
    }

    fun delete(id: Long) {
        val entity = repository.findById(id)
            .orElseThrow {
                ModelNotFoundException(
                    "Model with id '$id' was not found."
                )
            }

        repository.delete(entity)
    }
}