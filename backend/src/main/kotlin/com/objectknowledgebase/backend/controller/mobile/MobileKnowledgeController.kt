package com.objectknowledgebase.backend.controller.mobile

import com.objectknowledgebase.backend.dto.response.KnowledgeResponse
import com.objectknowledgebase.backend.mapper.KnowledgeMapper
import com.objectknowledgebase.backend.service.MobileKnowledgeService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/mobile/knowledge")
class MobileKnowledgeController(
    private val mobileKnowledgeService: MobileKnowledgeService,
    private val knowledgeMapper: KnowledgeMapper
) {

    @GetMapping
    fun getKnowledge(
        @RequestParam model: String,
        @RequestParam version: String,
        @RequestParam label: String
    ): ResponseEntity<KnowledgeResponse> {

        val mlModel = mobileKnowledgeService
            .findModel(model, version)

        val knowledgeObject = mobileKnowledgeService
            .findKnowledgeObjects(mlModel, label)

        val documents = mobileKnowledgeService
            .findDocuments(knowledgeObject)

        val response = knowledgeMapper
            .toResponse(knowledgeObject, documents)

        return ResponseEntity.ok(response)
    }
}