package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateKnowledgeObjectRequest
import com.objectknowledgebase.backend.dto.request.UpdateKnowledgeObjectRequest
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.KnowledgeObjectNotFoundException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.Optional

class KnowledgeObjectServiceTest {

    private val knowledgeObjectRepository = Mockito.mock(KnowledgeObjectRepository::class.java)
    private val mlModelRepository = Mockito.mock(MlModelRepository::class.java)
    private val documentRepository = Mockito.mock(DocumentRepository::class.java)
    private val storageService = Mockito.mock(StorageService::class.java)
    private val service = KnowledgeObjectService(
        knowledgeObjectRepository,
        mlModelRepository,
        documentRepository,
        storageService
    )

    @Test
    fun `create saves a knowledge object when its label is unique for the model`() {
        val model = MlModel(id = 1, name = "detector", version = "1.0")
        val request = CreateKnowledgeObjectRequest(model.id, "car", "Car", "Vehicle")
        val saved = knowledgeObject(id = 10, model = model, label = "car")
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.existsByMlModelAndMlLabel(model, request.mlLabel)).thenReturn(false)
        `when`(knowledgeObjectRepository.save(Mockito.any(KnowledgeObject::class.java))).thenReturn(saved)

        val result = service.create(request)

        assertEquals(saved, result)
        verify(knowledgeObjectRepository).save(Mockito.argThat<KnowledgeObject> { entity ->
            entity.mlModel == model &&
                entity.mlLabel == request.mlLabel &&
                entity.displayName == request.displayName &&
                entity.description == request.description
        })
    }

    @Test
    fun `create rejects a label that already exists for the model`() {
        val model = MlModel(id = 1, name = "detector", version = "1.0")
        val request = CreateKnowledgeObjectRequest(model.id, "car", "Car", null)
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.existsByMlModelAndMlLabel(model, request.mlLabel)).thenReturn(true)

        assertThrows(DuplicateResourceException::class.java) {
            service.create(request)
        }

        verify(knowledgeObjectRepository, never()).save(Mockito.any(KnowledgeObject::class.java))
    }

    @Test
    fun `create rejects a missing model`() {
        val request = CreateKnowledgeObjectRequest(99, "car", "Car", null)
        `when`(mlModelRepository.findById(request.mlModelId)).thenReturn(Optional.empty())

        assertThrows(ModelNotFoundException::class.java) {
            service.create(request)
        }

        verify(knowledgeObjectRepository, never()).save(Mockito.any(KnowledgeObject::class.java))
    }

    @Test
    fun `update allows the current object to keep its label`() {
        val model = MlModel(id = 1, name = "detector", version = "1.0")
        val existing = knowledgeObject(id = 10, model = model, label = "car")
        val request = UpdateKnowledgeObjectRequest(model.id, "car", "Automobile", "Updated")
        `when`(knowledgeObjectRepository.findById(existing.id)).thenReturn(Optional.of(existing))
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.findByMlModelAndMlLabel(model, request.mlLabel))
            .thenReturn(Optional.of(existing))
        `when`(knowledgeObjectRepository.save(existing)).thenReturn(existing)

        val result = service.update(existing.id, request)

        assertEquals("Automobile", result.displayName)
        assertEquals("Updated", result.description)
        verify(knowledgeObjectRepository).save(existing)
    }

    @Test
    fun `update rejects a label owned by another object on the model`() {
        val model = MlModel(id = 1, name = "detector", version = "1.0")
        val existing = knowledgeObject(id = 10, model = model, label = "car")
        val other = knowledgeObject(id = 11, model = model, label = "person")
        val request = UpdateKnowledgeObjectRequest(model.id, "person", "Person", null)
        `when`(knowledgeObjectRepository.findById(existing.id)).thenReturn(Optional.of(existing))
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.findByMlModelAndMlLabel(model, request.mlLabel))
            .thenReturn(Optional.of(other))

        assertThrows(DuplicateResourceException::class.java) {
            service.update(existing.id, request)
        }

        verify(knowledgeObjectRepository, never()).save(Mockito.any(KnowledgeObject::class.java))
    }

    @Test
    fun `delete removes the knowledge object`() {
        val model = MlModel(id = 1, name = "detector", version = "1.0")
        val existing = knowledgeObject(id = 10, model = model, label = "car")
        val document = Document(
            knowledgeObject = existing,
            originalFileName = "car.txt",
            storedFileName = "stored-car.txt",
            contentType = "text/plain",
            fileSize = 4
        )
        `when`(knowledgeObjectRepository.findById(existing.id)).thenReturn(Optional.of(existing))
        `when`(documentRepository.findAllByKnowledgeObject(existing)).thenReturn(listOf(document))

        service.delete(existing.id)

        verify(documentRepository).deleteAll(listOf(document))
        verify(storageService).delete(document.storedFileName)
        verify(knowledgeObjectRepository).delete(existing)
    }

    @Test
    fun `delete rejects a knowledge object that does not exist`() {
        `when`(knowledgeObjectRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows(KnowledgeObjectNotFoundException::class.java) {
            service.delete(99L)
        }

        verify(knowledgeObjectRepository, never()).delete(Mockito.any(KnowledgeObject::class.java))
    }

    @Test
    fun `reassign moves objects to the target model`() {
        val sourceModel = MlModel(id = 1, name = "detector", version = "1.0")
        val targetModel = MlModel(id = 2, name = "detector", version = "2.0")
        val first = knowledgeObject(id = 10, model = sourceModel, label = "car")
        val second = knowledgeObject(id = 11, model = sourceModel, label = "person")
        `when`(mlModelRepository.findById(targetModel.id)).thenReturn(Optional.of(targetModel))
        `when`(knowledgeObjectRepository.findById(first.id)).thenReturn(Optional.of(first))
        `when`(knowledgeObjectRepository.findById(second.id)).thenReturn(Optional.of(second))
        `when`(knowledgeObjectRepository.findByMlModel(targetModel)).thenReturn(emptyList())
        `when`(knowledgeObjectRepository.saveAll(listOf(first, second))).thenReturn(listOf(first, second))

        val result = service.reassign(listOf(first.id, second.id), targetModel.id)

        assertEquals(listOf(first, second), result)
        assertTrue(result.all { it.mlModel == targetModel })
        verify(knowledgeObjectRepository).saveAll(listOf(first, second))
    }

    @Test
    fun `reassign rejects duplicate labels in the moving batch`() {
        val sourceModel = MlModel(id = 1, name = "detector", version = "1.0")
        val targetModel = MlModel(id = 2, name = "detector", version = "2.0")
        val first = knowledgeObject(id = 10, model = sourceModel, label = "car")
        val second = knowledgeObject(id = 11, model = sourceModel, label = "car")
        `when`(mlModelRepository.findById(targetModel.id)).thenReturn(Optional.of(targetModel))
        `when`(knowledgeObjectRepository.findById(first.id)).thenReturn(Optional.of(first))
        `when`(knowledgeObjectRepository.findById(second.id)).thenReturn(Optional.of(second))

        assertThrows(DuplicateResourceException::class.java) {
            service.reassign(listOf(first.id, second.id), targetModel.id)
        }

        verify(knowledgeObjectRepository, never()).saveAll(Mockito.anyList())
    }

    @Test
    fun `reassign rejects labels that already exist on the target model`() {
        val sourceModel = MlModel(id = 1, name = "detector", version = "1.0")
        val targetModel = MlModel(id = 2, name = "detector", version = "2.0")
        val moving = knowledgeObject(id = 10, model = sourceModel, label = "car")
        val existing = knowledgeObject(id = 12, model = targetModel, label = "car")
        `when`(mlModelRepository.findById(targetModel.id)).thenReturn(Optional.of(targetModel))
        `when`(knowledgeObjectRepository.findById(moving.id)).thenReturn(Optional.of(moving))
        `when`(knowledgeObjectRepository.findByMlModel(targetModel)).thenReturn(listOf(existing))

        assertThrows(DuplicateResourceException::class.java) {
            service.reassign(listOf(moving.id), targetModel.id)
        }

        verify(knowledgeObjectRepository, never()).saveAll(Mockito.anyList())
    }

    private fun knowledgeObject(id: Long, model: MlModel, label: String) = KnowledgeObject(
        id = id,
        mlModel = model,
        mlLabel = label,
        displayName = label
    )
}
