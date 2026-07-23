package com.objectknowledgebase.backend.controller.mobile

import com.objectknowledgebase.backend.service.DocumentService
import org.springframework.core.io.Resource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/mobile/documents")
class MobileDocumentController(
    private val service: DocumentService
) {
    @GetMapping("/{id}/download")
    fun download(@PathVariable id: Long): ResponseEntity<Resource> {
        val resource = service.download(id)
        val document = service.findById(id)

        return ResponseEntity.ok()
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"${document.originalFileName}\""
            )
            //.contentLength(resource.contentLength())
            .contentLength(document.fileSize)
            .contentType(MediaType.parseMediaType(document.contentType))
            .body(resource)
    }
}