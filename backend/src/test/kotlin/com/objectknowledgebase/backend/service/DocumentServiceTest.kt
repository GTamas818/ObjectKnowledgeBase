package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.UploadDocumentRequest
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DocumentConflictException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.StorageException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.storage.StorageErrorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.mock.web.MockMultipartFile
import java.util.Optional

class DocumentServiceTest {

    private val storageService = Mockito.mock(StorageService::class.java)
    private val documentRepository = Mockito.mock(DocumentRepository::class.java)
    private val knowledgeObjectRepository = Mockito.mock(KnowledgeObjectRepository::class.java)
    private val service = DocumentService(storageService, documentRepository, knowledgeObjectRepository)

    @Test
    fun `upload stores supported file and saves document metadata`() {
        val knowledgeObject = knowledgeObject()
        val file = file("guide.pdf", "application/pdf")
        val savedDocument = Document(
            id = 5,
            knowledgeObject = knowledgeObject,
            originalFileName = "guide.pdf",
            storedFileName = "stored-guide.pdf",
            contentType = "application/pdf",
            fileSize = file.size
        )
        `when`(knowledgeObjectRepository.findById(knowledgeObject.id)).thenReturn(Optional.of(knowledgeObject))
        `when`(documentRepository.existsByKnowledgeObjectAndOriginalFileName(knowledgeObject, "guide.pdf"))
            .thenReturn(false)
        `when`(storageService.store(file)).thenReturn("stored-guide.pdf")
        `when`(documentRepository.save(Mockito.any(Document::class.java))).thenReturn(savedDocument)

        val result = service.upload(UploadDocumentRequest(knowledgeObject.id, listOf(file)))

        assertEquals(listOf(savedDocument), result)
        verify(storageService).store(file)
        verify(documentRepository).save(Mockito.argThat<Document> { document ->
            document.knowledgeObject == knowledgeObject &&
                document.originalFileName == "guide.pdf" &&
                document.storedFileName == "stored-guide.pdf" &&
                document.contentType == "application/pdf" &&
                document.fileSize == file.size
        })
    }

    @Test
    fun `upload rejects a missing knowledge object`() {
        val file = file("guide.pdf", "application/pdf")
        `when`(knowledgeObjectRepository.findById(42L)).thenReturn(Optional.empty())

        assertThrows(KnowledgeObjectNotFoundException::class.java) {
            service.upload(UploadDocumentRequest(42L, listOf(file)))
        }

        verify(storageService, never()).store(file)
        verify(documentRepository, never()).save(Mockito.any(Document::class.java))
    }

    @Test
    fun `upload rejects duplicate file names in the same request`() {
        val knowledgeObject = knowledgeObject()
        val first = file("guide.pdf", "application/pdf")
        val second = file("guide.pdf", "text/plain")
        `when`(knowledgeObjectRepository.findById(knowledgeObject.id)).thenReturn(Optional.of(knowledgeObject))

        assertThrows(DocumentConflictException::class.java) {
            service.upload(UploadDocumentRequest(knowledgeObject.id, listOf(first, second)))
        }

        verify(storageService, never()).store(first)
        verify(storageService, never()).store(second)
    }

    @Test
    fun `upload rejects file names already used by the knowledge object`() {
        val knowledgeObject = knowledgeObject()
        val file = file("guide.pdf", "application/pdf")
        `when`(knowledgeObjectRepository.findById(knowledgeObject.id)).thenReturn(Optional.of(knowledgeObject))
        `when`(documentRepository.existsByKnowledgeObjectAndOriginalFileName(knowledgeObject, "guide.pdf"))
            .thenReturn(true)

        assertThrows(DocumentConflictException::class.java) {
            service.upload(UploadDocumentRequest(knowledgeObject.id, listOf(file)))
        }

        verify(storageService, never()).store(file)
    }

    @Test
    fun `upload rejects unsupported content types before storing the file`() {
        val knowledgeObject = knowledgeObject()
        val file = file("script.exe", "application/octet-stream")
        `when`(knowledgeObjectRepository.findById(knowledgeObject.id)).thenReturn(Optional.of(knowledgeObject))
        `when`(documentRepository.existsByKnowledgeObjectAndOriginalFileName(knowledgeObject, "script.exe"))
            .thenReturn(false)

        val exception = assertThrows(StorageException::class.java) {
            service.upload(UploadDocumentRequest(knowledgeObject.id, listOf(file)))
        }

        assertEquals(StorageErrorType.UNSUPPORTED_MEDIA_TYPE, exception.type)
        verify(storageService, never()).store(file)
    }

    @Test
    fun `upload deletes stored file if saving document metadata fails`() {
        val knowledgeObject = knowledgeObject()
        val file = file("guide.pdf", "application/pdf")
        `when`(knowledgeObjectRepository.findById(knowledgeObject.id)).thenReturn(Optional.of(knowledgeObject))
        `when`(documentRepository.existsByKnowledgeObjectAndOriginalFileName(knowledgeObject, "guide.pdf"))
            .thenReturn(false)
        `when`(storageService.store(file)).thenReturn("stored-guide.pdf")
        `when`(documentRepository.save(Mockito.any(Document::class.java)))
            .thenThrow(IllegalStateException("database unavailable"))

        val exception = assertThrows(StorageException::class.java) {
            service.upload(UploadDocumentRequest(knowledgeObject.id, listOf(file)))
        }

        assertEquals(StorageErrorType.INTERNAL_SERVER_ERROR, exception.type)
        verify(storageService).delete("stored-guide.pdf")
    }

    @Test
    fun `delete removes document metadata and stored file`() {
        val document = document()
        `when`(documentRepository.findById(document.id)).thenReturn(Optional.of(document))

        service.delete(document.id)

        verify(documentRepository).deleteById(document.id)
        verify(storageService).delete(document.storedFileName)
    }

    private fun knowledgeObject(): KnowledgeObject {
        val model = MlModel(id = 2, name = "detector", version = "1.0")
        return KnowledgeObject(id = 3, mlModel = model, mlLabel = "car", displayName = "Car")
    }

    private fun file(name: String, contentType: String) =
        MockMultipartFile("files", name, contentType, "test content".toByteArray())

    private fun document(): Document {
        val knowledgeObject = knowledgeObject()
        return Document(
            id = 5,
            knowledgeObject = knowledgeObject,
            originalFileName = "guide.pdf",
            storedFileName = "stored-guide.pdf",
            contentType = "application/pdf",
            fileSize = 12
        )
    }
}
