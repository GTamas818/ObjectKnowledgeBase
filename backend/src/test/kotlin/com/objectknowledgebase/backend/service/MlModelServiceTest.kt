package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.request.CreateMlModelRequest
import com.objectknowledgebase.backend.dto.request.UpdateMlModelRequest
import com.objectknowledgebase.backend.entity.KnowledgeObject
import com.objectknowledgebase.backend.entity.MlModel
import com.objectknowledgebase.backend.exception.DuplicateResourceException
import com.objectknowledgebase.backend.exception.ModelInUseException
import com.objectknowledgebase.backend.exception.ModelNotFoundException
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.Optional

class MlModelServiceTest {

    private val mlModelRepository = Mockito.mock(MlModelRepository::class.java)
    private val knowledgeObjectRepository = Mockito.mock(KnowledgeObjectRepository::class.java)
    private val service = MlModelService(mlModelRepository, knowledgeObjectRepository)

    @Test
    fun `create saves a model when name and version are unique`() {
        val request = CreateMlModelRequest("detector", "1.0", "Initial model")
        val savedModel = MlModel(id = 1, name = request.name, version = request.version, description = request.description)
        `when`(mlModelRepository.existsByNameAndVersion(request.name, request.version)).thenReturn(false)
        `when`(mlModelRepository.save(Mockito.any(MlModel::class.java))).thenReturn(savedModel)

        val result = service.create(request)

        assertEquals(savedModel, result)
        verify(mlModelRepository).save(Mockito.argThat<MlModel> { model ->
            model.name == request.name &&
                model.version == request.version &&
                model.description == request.description
        })
    }

    @Test
    fun `create rejects a duplicate name and version`() {
        val request = CreateMlModelRequest("detector", "1.0", null)
        `when`(mlModelRepository.existsByNameAndVersion(request.name, request.version)).thenReturn(true)

        assertThrows(DuplicateResourceException::class.java) {
            service.create(request)
        }

        verify(mlModelRepository, never()).save(Mockito.any(MlModel::class.java))
    }

    @Test
    fun `update rejects a name and version already used by another model`() {
        val current = MlModel(id = 7, name = "detector", version = "1.0")
        val other = MlModel(id = 8, name = "detector", version = "2.0")
        val request = UpdateMlModelRequest(other.name, other.version, "Updated")
        `when`(mlModelRepository.findByNameAndVersion(request.name, request.version))
            .thenReturn(Optional.of(other))

        assertThrows(DuplicateResourceException::class.java) {
            service.update(current.id, request)
        }

        verify(mlModelRepository, never()).save(Mockito.any(MlModel::class.java))
    }

    @Test
    fun `update rejects a model that does not exist`() {
        val request = UpdateMlModelRequest("detector", "1.0", null)
        `when`(mlModelRepository.findByNameAndVersion(request.name, request.version))
            .thenReturn(Optional.empty())
        `when`(mlModelRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows(ModelNotFoundException::class.java) {
            service.update(99L, request)
        }

        verify(mlModelRepository, never()).save(Mockito.any(MlModel::class.java))
    }

    @Test
    fun `delete rejects a model that is still referenced`() {
        val model = MlModel(id = 7, name = "detector", version = "1.0")
        val linkedKnowledge = KnowledgeObject(
            id = 3,
            mlModel = model,
            mlLabel = "object",
            displayName = "Object"
        )
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.findByMlModel(model)).thenReturn(listOf(linkedKnowledge))

        assertThrows(ModelInUseException::class.java) {
            service.delete(model.id)
        }

        verify(mlModelRepository, never()).delete(model)
    }

    @Test
    fun `delete removes a model without linked knowledge objects`() {
        val model = MlModel(id = 7, name = "detector", version = "1.0")
        `when`(mlModelRepository.findById(model.id)).thenReturn(Optional.of(model))
        `when`(knowledgeObjectRepository.findByMlModel(model)).thenReturn(emptyList())

        service.delete(model.id)

        verify(mlModelRepository).delete(model)
    }
}
