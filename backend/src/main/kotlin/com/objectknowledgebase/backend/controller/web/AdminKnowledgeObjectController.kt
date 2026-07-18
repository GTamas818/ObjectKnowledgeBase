package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.response.KnowledgeObjectResponse
import com.objectknowledgebase.backend.mapper.KnowledgeObjectMapper
import com.objectknowledgebase.backend.service.KnowledgeObjectService
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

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

    /*
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid @RequestBody request: CreateKnowledgeObjectRequest
    ): KnowledgeObjectResponse {
        val knowledgeObject = service.create(request)
        return mapper.toResponse(knowledgeObject)
    }
    */
}