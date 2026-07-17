package com.objectknowledgebase.backend.dto.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateMlModelRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val name: String,

    @field:NotBlank
    @field:Size(max = 50)
    val version: String,

    @field:Size(max = 2000)
    val description: String?
)