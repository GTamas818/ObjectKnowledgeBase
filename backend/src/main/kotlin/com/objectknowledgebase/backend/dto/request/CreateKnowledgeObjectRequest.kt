package com.objectknowledgebase.backend.dto.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class CreateKnowledgeObjectRequest(
    @field:NotNull
    val mlModelId: Long,

    @field:NotBlank
    val mlLabel: String,

    @field:NotBlank
    val displayName: String,

    val description: String?
)