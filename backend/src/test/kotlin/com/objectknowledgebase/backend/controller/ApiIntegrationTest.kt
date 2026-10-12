package com.objectknowledgebase.backend.controller

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.hamcrest.Matchers.nullValue
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.mock.web.MockMultipartFile
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import tools.jackson.databind.ObjectMapper
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.nio.file.Files
import java.sql.Timestamp
import java.time.Instant
import java.util.Comparator
import java.util.zip.ZipInputStream

@SpringBootTest(
    properties = [
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
    ]
)
@AutoConfigureMockMvc
@Sql(statements = ["DELETE FROM document", "DELETE FROM knowledge_object", "DELETE FROM ml_model"])
@Testcontainers
class ApiIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val objectMapper: ObjectMapper,
    private val jdbcTemplate: JdbcTemplate
) {

    companion object {
        private val uploadDirectory = Files.createTempDirectory("api-integration-")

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
    fun `model endpoints create read update and delete persisted models`() {
        val created = mockMvc.perform(
            post("/api/admin/models")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"api-detector","version":"1.0","description":"API test"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").isNumber)
            .andExpect(jsonPath("$.name").value("api-detector"))
            .andExpect(jsonPath("$.version").value("1.0"))
            .andExpect(jsonPath("$.description").value("API test"))
            .andReturn()

        val modelId = responseId(created.response.contentAsString)

        mockMvc.perform(get("/api/admin/models"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(modelId))
            .andExpect(jsonPath("$[0].name").value("api-detector"))

        mockMvc.perform(get("/api/admin/models/{id}", modelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(modelId))

        mockMvc.perform(
            put("/api/admin/models/{id}", modelId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"api-detector-updated","version":"2.0","description":"Updated"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("api-detector-updated"))
            .andExpect(jsonPath("$.version").value("2.0"))

        mockMvc.perform(delete("/api/admin/models/{id}", modelId))
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/models/{id}", modelId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))
    }

    @Test
    fun `model endpoints return conflict for duplicate and referenced models and bad request for invalid input`() {
        val createModel = """{"name":"api-detector","version":"1.0","description":null}"""
        val modelId = createModel(createModel)

        mockMvc.perform(
            post("/api/admin/models")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createModel)
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(
            post("/api/admin/models")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"","version":"1.0","description":null}""")
        )
            .andExpect(status().isBadRequest)

        mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"car","displayName":"Car","description":null}""")
        )
            .andExpect(status().isCreated)

        mockMvc.perform(delete("/api/admin/models/{id}", modelId))
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))
    }

    @Test
    fun `model update reports missing id and conflicting name and version without changing models`() {
        val firstId = createModel("""{"name":"update-conflict-first","version":"1.0","description":"First"}""")
        val secondId = createModel("""{"name":"update-conflict-second","version":"2.0","description":"Second"}""")

        mockMvc.perform(
            put("/api/admin/models/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"missing-model-update","version":"1.0","description":null}""")
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        mockMvc.perform(
            put("/api/admin/models/{id}", firstId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"update-conflict-second","version":"2.0","description":"Should not apply"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(get("/api/admin/models/{id}", firstId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("update-conflict-first"))
            .andExpect(jsonPath("$.version").value("1.0"))
            .andExpect(jsonPath("$.description").value("First"))

        mockMvc.perform(get("/api/admin/models/{id}", secondId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("update-conflict-second"))
            .andExpect(jsonPath("$.version").value("2.0"))
            .andExpect(jsonPath("$.description").value("Second"))
    }

    @Test
    fun `knowledge object endpoints create read update filter and delete persisted objects`() {
        val modelId = createModel("""{"name":"knowledge-api-detector","version":"1.0","description":null}""")
        val created = mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"car","displayName":"Car","description":"Vehicle"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.mlModelId").value(modelId))
            .andExpect(jsonPath("$.mlLabel").value("car"))
            .andReturn()

        val knowledgeObjectId = responseId(created.response.contentAsString)

        mockMvc.perform(get("/api/admin/knowledge-objects"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].mlLabel").value("car"))

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", modelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(knowledgeObjectId))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", knowledgeObjectId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.displayName").value("Car"))

        mockMvc.perform(
            put("/api/admin/knowledge-objects/{id}", knowledgeObjectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"automobile","displayName":"Automobile","description":null}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlLabel").value("automobile"))
            .andExpect(jsonPath("$.displayName").value("Automobile"))

        mockMvc.perform(delete("/api/admin/knowledge-objects/{id}", knowledgeObjectId))
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", knowledgeObjectId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))
    }

    @Test
    fun `knowledge object endpoints report duplicate and missing resource errors`() {
        val modelId = createModel("""{"name":"knowledge-errors-detector","version":"1.0","description":null}""")
        val body = """{"mlModelId":$modelId,"mlLabel":"car","displayName":"Car","description":null}"""

        mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isCreated)

        mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":999999,"mlLabel":"car","displayName":"Car","description":null}""")
        )
            .andExpect(status().isNotFound)

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", 999999))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `knowledge object update reports missing id and conflicting label without changing objects`() {
        val modelId = createModel("""{"name":"knowledge-update-errors","version":"1.0","description":null}""")
        val carId = createKnowledgeObject(modelId, "car")
        val personId = createKnowledgeObject(modelId, "person")

        mockMvc.perform(
            put("/api/admin/knowledge-objects/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"truck","displayName":"Truck","description":null}""")
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        mockMvc.perform(
            put("/api/admin/knowledge-objects/{id}", carId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"person","displayName":"Should not apply","description":"Conflict"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", carId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlLabel").value("car"))
            .andExpect(jsonPath("$.displayName").value("Car"))
            .andExpect(jsonPath("$.description").value(nullValue()))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", personId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlLabel").value("person"))
            .andExpect(jsonPath("$.displayName").value("Person"))
    }

    @Test
    fun `deleting a knowledge object removes its documents and stored files`() {
        val knowledgeObjectId = createKnowledgeObject("delete-knowledge-with-documents")
        val firstId = uploadDocument(knowledgeObjectId, "first.txt", "first content".toByteArray())
        val secondId = uploadDocument(knowledgeObjectId, "second.txt", "second content".toByteArray())
        val storedFiles = Files.list(uploadDirectory).use { paths -> paths.toList() }
        assertEquals(2, storedFiles.size)

        mockMvc.perform(delete("/api/admin/knowledge-objects/{id}", knowledgeObjectId))
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", knowledgeObjectId))
            .andExpect(status().isNotFound)
        mockMvc.perform(get("/api/admin/documents/{id}", firstId))
            .andExpect(status().isNotFound)
        mockMvc.perform(get("/api/admin/documents/{id}", secondId))
            .andExpect(status().isNotFound)
        storedFiles.forEach { assertFalse(Files.exists(it)) }
        assertDirectoryIsEmpty()
    }

    @Test
    fun `reassign endpoint moves multiple knowledge objects to the target model`() {
        val sourceModelId = createModel("""{"name":"reassign-source","version":"1.0","description":null}""")
        val targetModelId = createModel("""{"name":"reassign-target","version":"1.0","description":null}""")
        val carId = createKnowledgeObject(sourceModelId, "car")
        val personId = createKnowledgeObject(sourceModelId, "person")

        mockMvc.perform(
            post("/api/admin/knowledge-objects/reassign")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"targetModelId":$targetModelId,"ids":[$carId,$personId]}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].mlModelId").value(targetModelId))
            .andExpect(jsonPath("$[1].mlModelId").value(targetModelId))

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", sourceModelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", targetModelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].mlLabel").value("car"))
            .andExpect(jsonPath("$[1].mlLabel").value("person"))
    }

    @Test
    fun `reassign endpoint reports conflicts and leaves objects unchanged`() {
        val sourceModelId = createModel("""{"name":"reassign-conflict-source","version":"1.0","description":null}""")
        val targetModelId = createModel("""{"name":"reassign-conflict-target","version":"1.0","description":null}""")
        val movingId = createKnowledgeObject(sourceModelId, "car")
        createKnowledgeObject(targetModelId, "car")

        mockMvc.perform(
            post("/api/admin/knowledge-objects/reassign")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"targetModelId":$targetModelId,"ids":[$movingId]}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", movingId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlModelId").value(sourceModelId))
            .andExpect(jsonPath("$.mlLabel").value("car"))

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", targetModelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
    }

    @Test
    fun `reassign endpoint rejects empty ids and missing target or knowledge object`() {
        val sourceModelId = createModel("""{"name":"reassign-invalid-source","version":"1.0","description":null}""")
        val sourceKnowledgeObjectId = createKnowledgeObject(sourceModelId, "car")

        mockMvc.perform(
            post("/api/admin/knowledge-objects/reassign")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"targetModelId":$sourceModelId,"ids":[]}""")
        )
            .andExpect(status().isBadRequest)

        mockMvc.perform(
            post("/api/admin/knowledge-objects/reassign")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"targetModelId":999999,"ids":[$sourceKnowledgeObjectId]}""")
        )
            .andExpect(status().isNotFound)

        mockMvc.perform(
            post("/api/admin/knowledge-objects/reassign")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"targetModelId":$sourceModelId,"ids":[999999]}""")
        )
            .andExpect(status().isNotFound)

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", sourceKnowledgeObjectId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlModelId").value(sourceModelId))
    }

    @Test
    fun `bulk delete endpoint removes all requested knowledge objects`() {
        val modelId = createModel("""{"name":"bulk-delete-api","version":"1.0","description":null}""")
        val carId = createKnowledgeObject(modelId, "car")
        val personId = createKnowledgeObject(modelId, "person")

        mockMvc.perform(
            delete("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""[$carId,$personId]""")
        )
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", modelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", carId))
            .andExpect(status().isNotFound)
        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", personId))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `bulk delete endpoint rolls back when any requested object is missing`() {
        val modelId = createModel("""{"name":"bulk-delete-rollback-api","version":"1.0","description":null}""")
        val firstId = createKnowledgeObject(modelId, "car")
        val secondId = createKnowledgeObject(modelId, "person")

        mockMvc.perform(
            delete("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""[$firstId,999999]""")
        )
            .andExpect(status().isNotFound)

        mockMvc.perform(get("/api/admin/knowledge-objects/by-model/{modelId}", modelId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))

        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", firstId))
            .andExpect(status().isOk)
        mockMvc.perform(get("/api/admin/knowledge-objects/{id}", secondId))
            .andExpect(status().isOk)
    }

    @Test
    fun `document endpoints upload list download preview and delete stored file`() {
        val knowledgeObjectId = createKnowledgeObject("document-api-detector")
        val documentBytes = "API integration test document".toByteArray()

        val uploaded = mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "guide.txt", "text/plain", documentBytes))
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$[0].knowledgeObjectId").value(knowledgeObjectId))
            .andExpect(jsonPath("$[0].fileName").value("guide.txt"))
            .andExpect(jsonPath("$[0].contentType").value("text/plain"))
            .andExpect(jsonPath("$[0].fileSize").value(documentBytes.size))
            .andReturn()

        val documentId = responseArrayItemId(uploaded.response.contentAsString)

        mockMvc.perform(get("/api/admin/documents"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(documentId))

        mockMvc.perform(get("/api/admin/documents/{id}", documentId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.fileName").value("guide.txt"))

        mockMvc.perform(get("/api/admin/documents/by-knowledge-object/{id}", knowledgeObjectId))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(documentId))

        mockMvc.perform(get("/api/admin/documents/{id}/download", documentId))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Disposition", """attachment; filename="guide.txt""""))
            .andExpect(content().contentType("text/plain"))
            .andExpect(content().bytes(documentBytes))

        mockMvc.perform(get("/api/admin/documents/{id}/preview", documentId))
            .andExpect(status().isOk)
            .andExpect(content().contentType("text/plain"))
            .andExpect(content().bytes(documentBytes))

        mockMvc.perform(delete("/api/admin/documents/{id}", documentId))
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/documents/{id}", documentId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        assertDirectoryIsEmpty()
    }

    @Test
    fun `document upload reports duplicate unsupported and missing resource errors`() {
        val knowledgeObjectId = createKnowledgeObject("document-errors-detector")
        val file = MockMultipartFile("files", "guide.txt", "text/plain", "first upload".toByteArray())

        mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(file)
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isCreated)

        mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "guide.txt", "text/plain", "duplicate".toByteArray()))
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.status").value(409))

        mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "script.exe", "application/octet-stream", "not allowed".toByteArray()))
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isUnsupportedMediaType)
            .andExpect(jsonPath("$.status").value(415))

        mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "orphan.txt", "text/plain", "no parent".toByteArray()))
                .param("knowledgeObjectId", "999999")
        )
            .andExpect(status().isNotFound)

        assertEquals(1, Files.list(uploadDirectory).use { it.count() })
    }

    @Test
    fun `multiple file upload removes earlier files and rolls back records when a later file is unsupported`() {
        val knowledgeObjectId = createKnowledgeObject("partial-upload-rollback")

        mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "valid.txt", "text/plain", "valid file".toByteArray()))
                .file(
                    MockMultipartFile(
                        "files",
                        "unsupported.exe",
                        "application/octet-stream",
                        "unsupported file".toByteArray()
                    )
                )
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isUnsupportedMediaType)
            .andExpect(jsonPath("$.status").value(415))

        assertEquals(
            0,
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM document", Int::class.java)
        )
        assertDirectoryIsEmpty()
    }

    @Test
    fun `document download returns not found when stored file is missing`() {
        val knowledgeObjectId = createKnowledgeObject("missing-stored-file")
        val documentId = uploadDocument(knowledgeObjectId, "missing.txt", "stored content".toByteArray())
        val storedFileName = jdbcTemplate.queryForObject(
            "SELECT stored_file_name FROM document WHERE id = ?",
            String::class.java,
            documentId
        ) ?: error("Stored document did not have a file name")
        Files.delete(uploadDirectory.resolve(storedFileName))

        mockMvc.perform(get("/api/admin/documents/{id}/download", documentId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        mockMvc.perform(get("/api/mobile/documents/{id}/download", documentId))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        mockMvc.perform(get("/api/admin/documents/{id}", documentId))
            .andExpect(status().isOk)
    }

    @Test
    fun `multiple document download returns zip with unique names and original contents`() {
        val firstKnowledgeObjectId = createKnowledgeObject("zip-first-detector")
        val secondKnowledgeObjectId = createKnowledgeObject("zip-second-detector")
        val firstBytes = "first file content".toByteArray()
        val secondBytes = "second file content".toByteArray()
        val firstId = uploadDocument(firstKnowledgeObjectId, "guide.txt", firstBytes)
        val secondId = uploadDocument(secondKnowledgeObjectId, "guide.txt", secondBytes)

        val result = mockMvc.perform(
            post("/api/admin/documents/download")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""[$firstId,$secondId]""")
        )
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Disposition", """attachment; filename="documents.zip""""))
            .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
            .andReturn()

        val entries = ZipInputStream(result.response.contentAsByteArray.inputStream()).use { zip ->
            buildMap {
                while (true) {
                    val entry = zip.nextEntry ?: break
                    put(entry.name, zip.readBytes())
                    zip.closeEntry()
                }
            }
        }

        assertEquals(setOf("guide.txt", "guide_1.txt"), entries.keys)
        assertTrue(entries.getValue("guide.txt").contentEquals(firstBytes))
        assertTrue(entries.getValue("guide_1.txt").contentEquals(secondBytes))
    }

    @Test
    fun `bulk document delete removes records and stored files`() {
        val knowledgeObjectId = createKnowledgeObject("bulk-document-delete")
        val firstId = uploadDocument(knowledgeObjectId, "first.txt", "first content".toByteArray())
        val secondId = uploadDocument(knowledgeObjectId, "second.txt", "second content".toByteArray())
        val storedFiles = Files.list(uploadDirectory).use { paths -> paths.toList() }
        assertEquals(2, storedFiles.size)

        mockMvc.perform(
            delete("/api/admin/documents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""[$firstId,$secondId]""")
        )
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/admin/documents/{id}", firstId))
            .andExpect(status().isNotFound)
        mockMvc.perform(get("/api/admin/documents/{id}", secondId))
            .andExpect(status().isNotFound)
        storedFiles.forEach { assertFalse(Files.exists(it)) }
        assertDirectoryIsEmpty()
    }

    @Test
    fun `bulk document delete with a missing id preserves records and stored files`() {
        val knowledgeObjectId = createKnowledgeObject("bulk-document-delete-rollback")
        val firstId = uploadDocument(knowledgeObjectId, "first.txt", "first content".toByteArray())
        val secondId = uploadDocument(knowledgeObjectId, "second.txt", "second content".toByteArray())
        val storedFiles = Files.list(uploadDirectory).use { paths -> paths.toList() }
        assertEquals(2, storedFiles.size)

        mockMvc.perform(
            delete("/api/admin/documents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""[$firstId,999999]""")
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        mockMvc.perform(get("/api/admin/documents/{id}", firstId))
            .andExpect(status().isOk)
        mockMvc.perform(get("/api/admin/documents/{id}", secondId))
            .andExpect(status().isOk)
        storedFiles.forEach { assertTrue(Files.exists(it)) }
        assertEquals(2, Files.list(uploadDirectory).use { it.count() })
    }

    @Test
    fun `mobile knowledge endpoints return model knowledge and document download links`() {
        val modelName = "mobile-api-detector"
        val modelId = createModel("""{"name":"$modelName","version":"1.0","description":null}""")
        val carId = createKnowledgeObject(modelId, "car")
        createKnowledgeObject(modelId, "person")
        val documentBytes = "mobile download content".toByteArray()

        val upload = mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", "car-guide.txt", "text/plain", documentBytes))
                .param("knowledgeObjectId", carId.toString())
        )
            .andExpect(status().isCreated)
            .andReturn()
        val documentId = responseArrayItemId(upload.response.contentAsString)

        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("name", modelName)
                .param("version", "1.0")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.knowledgeObjects.length()").value(2))
            .andExpect(jsonPath("$.knowledgeObjects[0].label").value("car"))
            .andExpect(jsonPath("$.knowledgeObjects[0].displayName").value("Car"))
            .andExpect(jsonPath("$.knowledgeObjects[0].documents[0].id").value(documentId))
            .andExpect(jsonPath("$.knowledgeObjects[0].documents[0].fileName").value("car-guide.txt"))
            .andExpect(jsonPath("$.knowledgeObjects[0].documents[0].downloadUrl")
                .value("/api/mobile/documents/$documentId/download"))
            .andExpect(jsonPath("$.knowledgeObjects[1].label").value("person"))
            .andExpect(jsonPath("$.knowledgeObjects[1].documents.length()").value(0))

        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("name", modelName)
                .param("version", "1.0")
                .param("label", "car")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.label").value("car"))
            .andExpect(jsonPath("$.displayName").value("Car"))
            .andExpect(jsonPath("$.documents[0].id").value(documentId))
            .andExpect(jsonPath("$.documents[0].downloadUrl")
                .value("/api/mobile/documents/$documentId/download"))

        mockMvc.perform(get("/api/mobile/documents/{id}/download", documentId))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Disposition", """attachment; filename="car-guide.txt""""))
            .andExpect(content().contentType("text/plain"))
            .andExpect(content().bytes(documentBytes))
    }

    @Test
    fun `mobile knowledge endpoints return not found for unknown model or label`() {
        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("name", "missing-mobile-model")
                .param("version", "1.0")
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))

        val modelName = "mobile-not-found-detector"
        createModel("""{"name":"$modelName","version":"1.0","description":null}""")
        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("name", modelName)
                .param("version", "1.0")
                .param("label", "missing-label")
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.status").value(404))
    }

    @Test
    fun `mobile knowledge endpoint requires model name and version parameters`() {
        mockMvc.perform(get("/api/mobile/knowledge"))
            .andExpect(status().isBadRequest)

        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("name", "detector")
        )
            .andExpect(status().isBadRequest)

        mockMvc.perform(
            get("/api/mobile/knowledge")
                .param("version", "1.0")
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `dashboard returns zero counts and healthy dependency status when empty`() {
        mockMvc.perform(get("/api/admin/dashboard"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlModelCount").value(0))
            .andExpect(jsonPath("$.knowledgeObjectCount").value(0))
            .andExpect(jsonPath("$.documentCount").value(0))
            .andExpect(jsonPath("$.recentDocuments").isEmpty)
            .andExpect(jsonPath("$.backend").value(true))
            .andExpect(jsonPath("$.database").value(true))
            .andExpect(jsonPath("$.storage").value(true))
    }

    @Test
    fun `dashboard returns resource counts and five most recent documents in descending order`() {
        val knowledgeObjectId = createKnowledgeObject("dashboard-api-detector")
        val documents = (1..6).map { index ->
            val upload = mockMvc.perform(
                multipart("/api/admin/documents/upload")
                    .file(
                        MockMultipartFile(
                            "files",
                            "dashboard-$index.txt",
                            "text/plain",
                            "dashboard document $index".toByteArray()
                        )
                    )
                    .param("knowledgeObjectId", knowledgeObjectId.toString())
            )
                .andExpect(status().isCreated)
                .andReturn()
            val id = responseArrayItemId(upload.response.contentAsString)

            jdbcTemplate.update(
                "UPDATE document SET uploaded_at = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2025-01-01T00:00:0${index}Z")),
                id
            )
            "dashboard-$index.txt"
        }

        mockMvc.perform(get("/api/admin/dashboard"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.mlModelCount").value(1))
            .andExpect(jsonPath("$.knowledgeObjectCount").value(1))
            .andExpect(jsonPath("$.documentCount").value(6))
            .andExpect(jsonPath("$.recentDocuments.length()").value(5))
            .andExpect(jsonPath("$.recentDocuments[0].fileName").value(documents[5]))
            .andExpect(jsonPath("$.recentDocuments[1].fileName").value(documents[4]))
            .andExpect(jsonPath("$.recentDocuments[2].fileName").value(documents[3]))
            .andExpect(jsonPath("$.recentDocuments[3].fileName").value(documents[2]))
            .andExpect(jsonPath("$.recentDocuments[4].fileName").value(documents[1]))
            .andExpect(jsonPath("$.backend").value(true))
            .andExpect(jsonPath("$.database").value(true))
            .andExpect(jsonPath("$.storage").value(true))
    }

    private fun createModel(body: String): Long {
        val response = mockMvc.perform(
            post("/api/admin/models")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isCreated)
            .andReturn()

        return responseId(response.response.contentAsString)
    }

    private fun createKnowledgeObject(modelName: String): Long {
        val modelId = createModel("""{"name":"$modelName","version":"1.0","description":null}""")
        return createKnowledgeObject(modelId, "document")
    }

    private fun createKnowledgeObject(modelId: Long, label: String): Long {
        val response = mockMvc.perform(
            post("/api/admin/knowledge-objects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"mlModelId":$modelId,"mlLabel":"$label","displayName":"${label.replaceFirstChar { it.uppercase() }}","description":null}""")
        )
            .andExpect(status().isCreated)
            .andReturn()
        return responseId(response.response.contentAsString)
    }

    private fun uploadDocument(knowledgeObjectId: Long, fileName: String, bytes: ByteArray): Long {
        val response = mockMvc.perform(
            multipart("/api/admin/documents/upload")
                .file(MockMultipartFile("files", fileName, "text/plain", bytes))
                .param("knowledgeObjectId", knowledgeObjectId.toString())
        )
            .andExpect(status().isCreated)
            .andReturn()
        return responseArrayItemId(response.response.contentAsString)
    }

    private fun responseArrayItemId(json: String): Long {
        val items = objectMapper.readTree(json)
        require(items.isArray && !items.isEmpty) { "Response did not contain an item" }
        val id = items[0].get("id") ?: error("Response item did not contain an id")
        require(id.isIntegralNumber) { "Response item id was not an integer" }
        return id.longValue()
    }

    private fun responseId(json: String): Long {
        val id = objectMapper.readTree(json).get("id")
            ?: error("Response did not contain an id")
        require(id.isIntegralNumber) { "Response id was not an integer" }
        return id.longValue()
    }

    private fun assertDirectoryIsEmpty() {
        assertEquals(0, Files.list(uploadDirectory).use { it.count() })
    }
}
