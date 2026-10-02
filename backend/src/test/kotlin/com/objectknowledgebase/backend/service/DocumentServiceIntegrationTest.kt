package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.UploadDocumentRequest
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DocumentConflictException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.StorageException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import com.objectknowledgebase.backend.storage.StorageErrorType
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.jdbc.Sql
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator

@SpringBootTest(
    properties = [
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
    ]
)
@Sql(statements = ["DELETE FROM document", "DELETE FROM knowledge_object", "DELETE FROM ml_model"])
@Testcontainers
class DocumentServiceIntegrationTest @Autowired constructor(
    private val documentService: DocumentService,
    private val documentRepository: DocumentRepository,
    private val knowledgeObjectRepository: KnowledgeObjectRepository,
    private val mlModelRepository: MlModelRepository,
    private val jdbcTemplate: JdbcTemplate
) {

    companion object {
        private val uploadDirectory = Files.createTempDirectory("document-service-integration-")

        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer<Nothing>("postgres:18-alpine")

        @JvmStatic
        @DynamicPropertySource
        fun configureDataSource(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
            registry.add("storage.upload-dir") { uploadDirectory.toString() }
        }

        @JvmStatic
        @AfterAll
        fun removeUploadDirectory() {
            Files.walk(uploadDirectory).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
            }
        }
    }

    @BeforeEach
    fun clearUploadDirectory() {
        Files.list(uploadDirectory).use { paths ->
            paths.forEach(Files::deleteIfExists)
        }
    }

    @Test
    fun `upload persists document metadata and stores downloadable file`() {
        val knowledgeObject = createKnowledgeObject()
        val content = "integration test document".toByteArray()
        val file = multipartFile("guide.txt", "text/plain", content)

        val uploaded = documentService.upload(UploadDocumentRequest(knowledgeObject.id, listOf(file)))

        assertEquals(1, uploaded.size)
        val document = documentRepository.findById(uploaded.single().id).orElseThrow()
        assertEquals(knowledgeObject.id, document.knowledgeObject.id)
        assertEquals("guide.txt", document.originalFileName)
        assertEquals("text/plain", document.contentType)
        assertEquals(content.size.toLong(), document.fileSize)

        val storedPath = uploadDirectory.resolve(document.storedFileName)
        assertTrue(Files.exists(storedPath))
        assertTrue(Files.readAllBytes(storedPath).contentEquals(content))
        assertTrue(documentService.download(document.id).inputStream.use { it.readBytes() }.contentEquals(content))
    }

    @Test
    fun `upload rejects duplicate original file name without creating another file or record`() {
        val knowledgeObject = createKnowledgeObject()
        val first = multipartFile("guide.txt", "text/plain", "first".toByteArray())
        documentService.upload(UploadDocumentRequest(knowledgeObject.id, listOf(first)))

        assertThrows(DocumentConflictException::class.java) {
            documentService.upload(
                UploadDocumentRequest(
                    knowledgeObject.id,
                    listOf(multipartFile("guide.txt", "text/plain", "second".toByteArray()))
                )
            )
        }

        assertEquals(1, documentRepository.count())
        assertEquals(1, Files.list(uploadDirectory).use { it.count() })
    }

    @Test
    fun `upload rejects unsupported media type without storing file`() {
        val knowledgeObject = createKnowledgeObject()

        val exception = assertThrows(StorageException::class.java) {
            documentService.upload(
                UploadDocumentRequest(
                    knowledgeObject.id,
                    listOf(multipartFile("script.exe", "application/octet-stream", "content".toByteArray()))
                )
            )
        }

        assertEquals(StorageErrorType.UNSUPPORTED_MEDIA_TYPE, exception.type)
        assertEquals(0, documentRepository.count())
        assertEquals(0, Files.list(uploadDirectory).use { it.count() })
    }

    @Test
    fun `delete removes document record and stored file`() {
        val knowledgeObject = createKnowledgeObject()
        val uploaded = documentService.upload(
            UploadDocumentRequest(
                knowledgeObject.id,
                listOf(multipartFile("guide.txt", "text/plain", "content".toByteArray()))
            )
        ).single()
        val storedPath = uploadDirectory.resolve(uploaded.storedFileName)
        assertTrue(Files.exists(storedPath))

        documentService.delete(uploaded.id)

        assertFalse(documentRepository.findById(uploaded.id).isPresent)
        assertFalse(Files.exists(storedPath))
    }

    @Test
    fun `upload rejects a missing knowledge object without storing file`() {
        assertThrows(KnowledgeObjectNotFoundException::class.java) {
            documentService.upload(
                UploadDocumentRequest(
                    999_999L,
                    listOf(multipartFile("guide.txt", "text/plain", "content".toByteArray()))
                )
            )
        }

        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM document", Int::class.java))
        assertEquals(0, Files.list(uploadDirectory).use { it.count() })
    }

    private fun createKnowledgeObject(): KnowledgeObject {
        val model = mlModelRepository.saveAndFlush(
            MlModel(name = "document-test-${System.nanoTime()}", version = "1.0")
        )
        return knowledgeObjectRepository.saveAndFlush(
            KnowledgeObject(mlModel = model, mlLabel = "object", displayName = "Object")
        )
    }

    private fun multipartFile(name: String, contentType: String, content: ByteArray) =
        MockMultipartFile("files", name, contentType, content)
}
