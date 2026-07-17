package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.response.MlModelResponse
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.mapper.MlModelMapper
import com.objectknowledgebase.backend.service.MlModelService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/models")
class AdminMlModelController(
    private val service: MlModelService,
    private val mapper: MlModelMapper
) {

    @GetMapping
    fun findAll(): List<MlModelResponse> {
        return mapper.toResponseList(
            service.findAll()
        )
    }
}