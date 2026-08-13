package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.request.CreateKnowledgeObjectRequest
import com.objectknowledgebase.backend.dto.request.ReassignKnowledgeObjectsRequest
import com.objectknowledgebase.backend.dto.request.UpdateKnowledgeObjectRequest
import com.objectknowledgebase.backend.dto.response.KnowledgeObjectResponse
import com.objectknowledgebase.backend.mapper.KnowledgeObjectMapper
import com.objectknowledgebase.backend.service.KnowledgeObjectService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/knowledge-objects")
class AdminKnowledgeObjectController(
    private val service: KnowledgeObjectService,
    private val mapper: KnowledgeObjectMapper,
) {

    @GetMapping
    @Transactional(readOnly = true)
    fun findAll(): List<KnowledgeObjectResponse> {
        return mapper.toResponseList(
            service.findAll()
        )
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    fun findById(@PathVariable id: Long): KnowledgeObjectResponse {
        return mapper.toResponse(
            service.findById(id)
        )
    }

    @GetMapping("/by-model/{modelId}")
    @Transactional(readOnly = true)
    fun findByModel(@PathVariable modelId: Long): List<KnowledgeObjectResponse> {
        return mapper.toResponseList(
            service.findByModel(modelId)
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    fun create(
        @Valid @RequestBody request: CreateKnowledgeObjectRequest
    ): KnowledgeObjectResponse {
        val knowledgeObject = service.create(request)
        return mapper.toResponse(knowledgeObject)
    }

    @PutMapping("/{id}")
    @Transactional
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateKnowledgeObjectRequest
    ): KnowledgeObjectResponse {
        val knowledgeObject = service.update(id, request)
        return mapper.toResponse(knowledgeObject)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun delete(@PathVariable id: Long) {
        service.delete(id)
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun bulkDelete(@RequestBody ids: List<Long>) {
        service.bulkDelete(ids)
    }

    @PostMapping("/reassign")
    @Transactional
    fun reassign(
        @Valid @RequestBody request: ReassignKnowledgeObjectsRequest
    ): List<KnowledgeObjectResponse> {
        val reassigned = service.reassign(request.ids, request.targetModelId)
        return mapper.toResponseList(reassigned)
    }
}