package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.entity.MlModel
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
                    "ML model with id $id was not found."
                )
            }
    }
}