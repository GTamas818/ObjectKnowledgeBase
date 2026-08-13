package com.objectknowledgebase.backend.controller.mobile

import com.objectknowledgebase.backend.dto.response.MobileKnowledgeResponse
import com.objectknowledgebase.backend.dto.response.MobileKnowledgeListResponse
import com.objectknowledgebase.backend.mapper.MobileKnowledgeMapper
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
    private val mobileKnowledgeMapper: MobileKnowledgeMapper
) {

    @GetMapping(params = ["label"])
    fun getKnowledgeByModelAndLabel(
        @RequestParam name: String,
        @RequestParam version: String,
        @RequestParam label: String
    ): ResponseEntity<MobileKnowledgeResponse> {

        val mlModel = mobileKnowledgeService
            .findModel(name, version)

        val knowledgeObject = mobileKnowledgeService
            .findKnowledgeObject(mlModel, label)

        val documents = mobileKnowledgeService
            .findDocuments(knowledgeObject)

        val response = mobileKnowledgeMapper
            .toResponse(knowledgeObject, documents)

        return ResponseEntity.ok(response)
    }

    @GetMapping
    fun getAllKnowledge(
        @RequestParam name: String,
        @RequestParam version: String
    ): ResponseEntity<MobileKnowledgeListResponse> {

        val mlModel = mobileKnowledgeService
            .findModel(name, version)

        val knowledgeObjects = mobileKnowledgeService
            .findAllKnowledgeObjects(mlModel)

        val responses = knowledgeObjects.map { knowledgeObject ->
            val documents = mobileKnowledgeService.findDocuments(knowledgeObject)
            mobileKnowledgeMapper.toResponse(knowledgeObject, documents)
        }

        return ResponseEntity.ok(MobileKnowledgeListResponse(responses))
    }
}