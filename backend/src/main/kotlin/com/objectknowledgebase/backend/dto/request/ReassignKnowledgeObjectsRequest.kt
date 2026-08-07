package com.objectknowledgebase.backend.dto.request

import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull

data class ReassignKnowledgeObjectsRequest(
    @field:NotNull
    val targetModelId: Long,

    @field:NotEmpty
    val ids: List<Long>
)
