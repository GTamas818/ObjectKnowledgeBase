package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.request.CreateMlModelRequest
import com.objectknowledgebase.backend.dto.request.UpdateMlModelRequest
import com.objectknowledgebase.backend.dto.response.MlModelResponse
import com.objectknowledgebase.backend.mapper.MlModelMapper
import com.objectknowledgebase.backend.service.MlModelService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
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

    @GetMapping("/{id}")
    fun findById(@PathVariable id: Long): MlModelResponse {
        return mapper.toResponse(
            service.findById(id)
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid @RequestBody request: CreateMlModelRequest
    ): MlModelResponse {
        val mlModel = service.create(request)
        return mapper.toResponse(mlModel)
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateMlModelRequest
    ): MlModelResponse {
        val mlModel = service.update(id, request)

        return mapper.toResponse(mlModel)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) {
        service.delete(id)
    }
}