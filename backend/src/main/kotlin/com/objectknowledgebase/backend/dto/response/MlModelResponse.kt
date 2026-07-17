package com.objectknowledgebase.backend.dto.response

data class MlModelResponse(
    val id: Long,
    val name: String,
    val version: String,
    val description: String?
)