package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.request.UploadDocumentRequest
import com.objectknowledgebase.backend.dto.response.DocumentResponse
import com.objectknowledgebase.backend.mapper.DocumentMapper
import com.objectknowledgebase.backend.service.DocumentService
import org.springframework.core.io.ByteArrayResource
import org.springframework.core.io.Resource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RestController
@RequestMapping("/api/admin/documents")
class AdminDocumentController(
    private val service: DocumentService,
    private val mapper: DocumentMapper
) {

    @PostMapping("/upload")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    fun upload(
        @RequestParam knowledgeObjectId: Long,
        @RequestParam("files") files: List<MultipartFile>
    ): ResponseEntity<List<DocumentResponse>> {
        val request = UploadDocumentRequest(knowledgeObjectId, files)
        val documents = service.upload(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponseList(documents))
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    fun findById(@PathVariable id: Long): ResponseEntity<DocumentResponse> {
        val document = service.findById(id)
        return ResponseEntity.ok(mapper.toResponse(document))
    }

    @GetMapping
    @Transactional(readOnly = true)
    fun findAll(): ResponseEntity<List<DocumentResponse>> {
        val documents = service.findAll()
        return ResponseEntity.ok(
            mapper.toResponseList(documents)
        )
    }

    @GetMapping("/{id}/download")
    fun download(@PathVariable id: Long): ResponseEntity<Resource> {
        val resource = service.download(id)
        val document = service.findById(id)

        return ResponseEntity.ok()
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"${document.originalFileName}\""
            )
            .contentLength(document.fileSize)
            .contentType(MediaType.parseMediaType(document.contentType))
            .body(resource)
    }

    @PostMapping("/download")
    @Transactional(readOnly = true)
    fun downloadMultiple(@RequestBody ids: List<Long>): ResponseEntity<ByteArrayResource> {
        val nameCounts = mutableMapOf<String, Int>()
        val outputStream = ByteArrayOutputStream()

        ZipOutputStream(outputStream).use { zos ->
            ids.forEach { id ->
                val document = service.findById(id)
                val resource = service.download(id)

                val originalName = document.originalFileName
                val count = nameCounts.getOrDefault(originalName, 0)
                val entryName = if (count == 0) {
                    originalName
                } else {
                    val dot = originalName.lastIndexOf('.')
                    if (dot != -1) {
                        val base = originalName.substring(0, dot)
                        val ext = originalName.substring(dot)
                        "${base}_$count$ext"
                    } else {
                        "${originalName}_$count"
                    }
                }
                nameCounts[originalName] = count + 1

                zos.putNextEntry(ZipEntry(entryName))
                resource.inputStream.use { input ->
                    input.copyTo(zos)
                }
                zos.closeEntry()
            }
        }

        val bytes = outputStream.toByteArray()
        val zipResource = ByteArrayResource(bytes)

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"documents.zip\"")
            .contentLength(bytes.size.toLong())
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(zipResource)
    }

    @GetMapping("/{id}/preview")
    fun preview(@PathVariable id: Long): ResponseEntity<Resource> {
        val resource = service.download(id)
        val document = service.findById(id)

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(document.contentType))
            .body(resource)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) {
        service.delete(id)
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun deleteMultiple(@RequestBody ids: List<Long>) {
        service.bulkDelete(ids)
    }

    @GetMapping("/by-knowledge-object/{knowledgeObjectId}")
    @Transactional(readOnly = true)
    fun findAllByKnowledgeObjectId(
        @PathVariable knowledgeObjectId: Long
    ): ResponseEntity<List<DocumentResponse>> {
        val documents = service.findAllByKnowledgeObjectId(knowledgeObjectId)
        return ResponseEntity.ok(mapper.toResponseList(documents))
    }
}
