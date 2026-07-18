package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class KnowledgeObjectService(
    private val repository: KnowledgeObjectRepository
) {

    fun findAll(): List<KnowledgeObject> = repository.findAll()

    fun findById(id: Long): KnowledgeObject {
        return repository
            .findById(id)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id $id was not found."
                )
            }
    }

    /*
    fun create(
        request: CreateKnowledgeObjectRequest
    ): KnowledgeObject {
        if (repository.)
    }
    */
}