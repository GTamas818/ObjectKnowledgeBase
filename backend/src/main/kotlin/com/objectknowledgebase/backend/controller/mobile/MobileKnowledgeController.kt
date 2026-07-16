package com.objectknowledgebase.backend.controller.mobile

import com.objectknowledgebase.backend.dto.response.KnowledgeResponse
import com.objectknowledgebase.backend.mapper.KnowledgeMapper
import com.objectknowledgebase.backend.service.KnowledgeService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/mobile/knowledge")
class MobileKnowledgeController(
    private val knowledgeService: KnowledgeService,
    private val knowledgeMapper: KnowledgeMapper
) {

    @GetMapping
    fun getKnowledge(
        @RequestParam model: String,
        @RequestParam version: String,
        @RequestParam label: String
    ): ResponseEntity<KnowledgeResponse> {

        val mlModel = knowledgeService
            .findModel(model, version)
            .orElse(null)
            ?: return ResponseEntity.notFound().build()

        val knowledgeObject = knowledgeService
            .findKnowledgeObjects(mlModel, label)
            .orElse(null)
            ?: return ResponseEntity.notFound().build()

        val documents = knowledgeService
            .findDocuments(knowledgeObject)

        val response = knowledgeMapper
            .toResponse(knowledgeObject, documents)

        return ResponseEntity.ok(response)
    }
}