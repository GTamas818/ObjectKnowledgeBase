package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.dto.request.CreateMlModelRequest
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.ModelInUseException
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@SpringBootTest(
    properties = [
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
    ]
)
@Sql(statements = ["DELETE FROM document", "DELETE FROM knowledge_object", "DELETE FROM ml_model"])
@Testcontainers
class MlModelAndKnowledgeObjectIntegrationTest @Autowired constructor(
    private val documentRepository: DocumentRepository,
    private val knowledgeObjectRepository: KnowledgeObjectRepository,
    private val mlModelRepository: MlModelRepository,
    private val mlModelService: MlModelService,
    private val knowledgeObjectService: KnowledgeObjectService,
    private val jdbcTemplate: JdbcTemplate,
    private val entityManager: EntityManager
) {

    companion object {
        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer<Nothing>("postgres:18-alpine")

        @JvmStatic
        @DynamicPropertySource
        fun configureDataSource(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }

    @Test
    fun `deleting knowledge object cascades to its documents`() {
        val model = mlModelRepository.saveAndFlush(MlModel(name = "cascade-detector", version = "1.0"))
        val knowledgeObject = knowledgeObjectRepository.saveAndFlush(
            knowledgeObject(model, "car")
        )
        val documents = documentRepository.saveAllAndFlush(
            listOf(
                document(knowledgeObject, "car-front.pdf"),
                document(knowledgeObject, "car-side.pdf")
            )
        )
        entityManager.clear()

        knowledgeObjectService.delete(knowledgeObject.id)
        documentRepository.flush()

        assertTrue(knowledgeObjectRepository.findById(knowledgeObject.id).isEmpty)
        assertEquals(0, documentRepository.count())
        assertEquals(
            0,
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM document WHERE id IN (?, ?)",
                Int::class.java,
                documents[0].id,
                documents[1].id
            )
        )
    }

    @Test
    fun `database rejects duplicate model name and version`() {
        mlModelRepository.saveAndFlush(MlModel(name = "unique-detector", version = "1.0"))

        assertThrows(DataIntegrityViolationException::class.java) {
            mlModelRepository.saveAndFlush(MlModel(name = "unique-detector", version = "1.0"))
        }
    }

    @Test
    fun `model service creates model persisted in PostgreSQL`() {
        val request = CreateMlModelRequest(
            name = "service-created-detector",
            version = "1.0",
            description = "Created through the service"
        )

        val created = mlModelService.create(request)
        entityManager.clear()

        val persisted = mlModelRepository.findById(created.id).orElseThrow()
        assertEquals(request.name, persisted.name)
        assertEquals(request.version, persisted.version)
        assertEquals(request.description, persisted.description)
    }

    @Test
    fun `model service rejects deleting a referenced model and leaves it persisted`() {
        val model = mlModelRepository.saveAndFlush(MlModel(name = "service-referenced-detector", version = "1.0"))
        val linkedKnowledgeObject = knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "car"))
        entityManager.clear()

        assertThrows(ModelInUseException::class.java) {
            mlModelService.delete(model.id)
        }
        entityManager.clear()

        assertTrue(mlModelRepository.findById(model.id).isPresent)
        assertTrue(knowledgeObjectRepository.findById(linkedKnowledgeObject.id).isPresent)
    }

    @Test
    fun `database rejects duplicate knowledge object label on the same model`() {
        val model = mlModelRepository.saveAndFlush(MlModel(name = "label-detector", version = "1.0"))
        knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "car"))

        assertThrows(DataIntegrityViolationException::class.java) {
            knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "car"))
        }
    }

    @Test
    fun `database allows the same knowledge object label on different models`() {
        val firstModel = mlModelRepository.saveAndFlush(MlModel(name = "first-detector", version = "1.0"))
        val secondModel = mlModelRepository.saveAndFlush(MlModel(name = "second-detector", version = "1.0"))

        knowledgeObjectRepository.saveAndFlush(knowledgeObject(firstModel, "car"))
        knowledgeObjectRepository.saveAndFlush(knowledgeObject(secondModel, "car"))

        assertEquals(2, knowledgeObjectRepository.count())
    }

    @Test
    fun `database prevents deleting a model that has knowledge objects`() {
        val model = mlModelRepository.saveAndFlush(MlModel(name = "referenced-detector", version = "1.0"))
        knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "car"))
        entityManager.clear()

        assertThrows(DataIntegrityViolationException::class.java) {
            mlModelRepository.delete(model)
            mlModelRepository.flush()
        }
    }

    @Test
    fun `reassign persists knowledge object under the target model`() {
        val sourceModel = mlModelRepository.saveAndFlush(MlModel(name = "source-detector", version = "1.0"))
        val targetModel = mlModelRepository.saveAndFlush(MlModel(name = "target-detector", version = "1.0"))
        val objectToMove = knowledgeObjectRepository.saveAndFlush(knowledgeObject(sourceModel, "car"))

        knowledgeObjectService.reassign(listOf(objectToMove.id), targetModel.id)
        entityManager.clear()

        assertTrue(knowledgeObjectRepository.findByMlModel(sourceModel).isEmpty())
        assertEquals(
            listOf(objectToMove.id),
            knowledgeObjectRepository.findByMlModel(targetModel).map { it.id }
        )
    }

    @Test
    fun `reassign conflict leaves knowledge objects unchanged in database`() {
        val sourceModel = mlModelRepository.saveAndFlush(MlModel(name = "conflict-source", version = "1.0"))
        val targetModel = mlModelRepository.saveAndFlush(MlModel(name = "conflict-target", version = "1.0"))
        val objectToMove = knowledgeObjectRepository.saveAndFlush(knowledgeObject(sourceModel, "car"))
        knowledgeObjectRepository.saveAndFlush(knowledgeObject(targetModel, "car"))

        assertThrows(DuplicateResourceException::class.java) {
            knowledgeObjectService.reassign(listOf(objectToMove.id), targetModel.id)
        }
        entityManager.clear()

        assertEquals(
            listOf(objectToMove.id),
            knowledgeObjectRepository.findByMlModel(sourceModel).map { it.id }
        )
        assertEquals(
            listOf("car"),
            knowledgeObjectRepository.findByMlModel(targetModel).map { it.mlLabel }
        )
    }

    @Test
    fun `bulk delete rolls back earlier deletions when a requested object is missing`() {
        val model = mlModelRepository.saveAndFlush(MlModel(name = "bulk-delete-detector", version = "1.0"))
        val first = knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "car"))
        val second = knowledgeObjectRepository.saveAndFlush(knowledgeObject(model, "person"))
        entityManager.clear()

        assertThrows(KnowledgeObjectNotFoundException::class.java) {
            knowledgeObjectService.bulkDelete(listOf(first.id, 999_999L))
        }
        entityManager.clear()

        assertTrue(knowledgeObjectRepository.findById(first.id).isPresent)
        assertTrue(knowledgeObjectRepository.findById(second.id).isPresent)
    }

    private fun knowledgeObject(model: MlModel, label: String) = KnowledgeObject(
        mlModel = model,
        mlLabel = label,
        displayName = label
    )

    private fun document(knowledgeObject: KnowledgeObject, fileName: String) = Document(
        knowledgeObject = knowledgeObject,
        originalFileName = fileName,
        storedFileName = "stored-$fileName",
        contentType = "application/pdf",
        fileSize = 128
    )
}
