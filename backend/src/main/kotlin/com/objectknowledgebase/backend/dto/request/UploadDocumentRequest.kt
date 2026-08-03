package com.objectknowledgebase.backend.dto.request

import jakarta.validation.constraints.NotNull
import org.springframework.web.multipart.MultipartFile

data class UploadDocumentRequest(
    @field:NotNull
    val knowledgeObjectId: Long,

    @field:NotNull
    val files: List<MultipartFile>
)
