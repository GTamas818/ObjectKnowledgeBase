package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.UploadDocumentRequest
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.exception.DocumentConflictException
import com.objectknowledgebase.backend.exception.DocumentNotFoundException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.StorageException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.storage.StorageErrorType
import org.springframework.core.io.Resource
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class DocumentService(
    private val storageService: StorageService,
    private val documentRepository: DocumentRepository,
    private val knowledgeObjectRepository: KnowledgeObjectRepository
) {

    @Transactional
    fun upload(request: UploadDocumentRequest): List<Document> {
        val knowledgeObject = knowledgeObjectRepository.findById(request.knowledgeObjectId)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id '${request.knowledgeObjectId}' was not found."
                )
            }

        // Normalize original file names and check for duplicates within the upload batch
        val originalNames = request.files.map { it.originalFilename ?: "unknown" }
        val duplicatesInRequest = originalNames.groupingBy { it }.eachCount().filter { it.value > 1 }
        if (duplicatesInRequest.isNotEmpty()) {
            val duplicateNames = duplicatesInRequest.keys.joinToString(", ")
            throw DocumentConflictException("Duplicate file names in upload request: $duplicateNames")
        }

        // Check DB for existing files with same original name for this knowledge object
        originalNames.forEach { name ->
            if (documentRepository.existsByKnowledgeObjectAndOriginalFileName(knowledgeObject, name)) {
                throw DocumentConflictException("A file with name '$name' already exists for this knowledge object.")
            }
        }

        val storedFileNames = mutableListOf<String>()
        return try {
            request.files.map { file ->
                if (file.contentType !in listOf(
                        "application/pdf",
                        "text/plain",
                        "image/png",
                        "image/jpeg",
                        "image/jpg",
                        "image/gif",
                        "image/webp"
                    )
                ) {
                    throw StorageException(
                        type = StorageErrorType.UNSUPPORTED_MEDIA_TYPE,
                        "File type '${file.contentType}' is not supported."
                    )
                }

                val storedFileName = storageService.store(file)
                storedFileNames.add(storedFileName)

                try {
                    val document = Document(
                        knowledgeObject = knowledgeObject,
                        originalFileName = file.originalFilename ?: "unknown",
                        storedFileName = storedFileName,
                        contentType = file.contentType ?: "application/octet-stream",
                        fileSize = file.size
                    )

                    documentRepository.save(document)

                } catch (e: Exception) {
                    throw StorageException(
                        type = StorageErrorType.INTERNAL_SERVER_ERROR,
                        message = "DB record could not be uploaded: ${e.message}.",
                        cause = e
                    )
                }
            }
        } catch (e: Exception) {
            storedFileNames.forEach { storedFileName ->
                try {
                    storageService.delete(storedFileName)
                } catch (cleanupException: Exception) {
                    e.addSuppressed(cleanupException)
                }
            }
            throw e
        }
    }

    @Transactional(readOnly = true)
    fun findById(id: Long): Document {
        return documentRepository.findById(id)
            .orElseThrow {
                DocumentNotFoundException(
                    "Document with id '$id' was not found."
                )
            }
    }

    @Transactional(readOnly = true)
    fun findAll(): List<Document> {
        return documentRepository.findAll()
    }

    @Transactional(readOnly = true)
    fun download(id: Long): Resource {
        val document = findById(id)
        return storageService.load(document.storedFileName)
    }

    @Transactional
    fun delete(id: Long) {
        val document = findById(id)
        documentRepository.deleteById(id)
        storageService.delete(document.storedFileName)
    }

    @Transactional
    fun bulkDelete(ids: List<Long>) {
        val documents = ids.map { findById(it) }
        documents.forEach { document ->
            documentRepository.deleteById(document.id)
            storageService.delete(document.storedFileName)
        }
    }

    @Transactional(readOnly = true)
    fun findAllByKnowledgeObjectId(knowledgeObjectId: Long): List<Document> {
        val knowledgeObject = knowledgeObjectRepository.findById(knowledgeObjectId)
            .orElseThrow {
                KnowledgeObjectNotFoundException(
                    "Knowledge object with id '$knowledgeObjectId' was not found."
                )
            }
        return documentRepository.findAllByKnowledgeObject(knowledgeObject)
    }
}
