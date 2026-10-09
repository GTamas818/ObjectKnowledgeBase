/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.repository

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.local.KnowledgeObjectEntity
import hu.bme.aut.arobjectdetection.java.data.local.KnowledgeWithDocuments
import org.junit.Assert.assertEquals
import org.junit.Test

class KnowledgeRepositoryTest {

    @Test
    fun testEntityToResponseMapping() {
        val entity = KnowledgeWithDocuments(
            knowledgeObject = KnowledgeObjectEntity(label = "laptop", displayName = "Laptop", description = "Work laptop"),
            documents = emptyList()
        )
        val response = entity.toResponse()
        assertEquals("laptop", response.label)
        assertEquals("Laptop", response.displayName)
        assertEquals("Work laptop", response.description)
    }

    @Test
    fun testResponseToEntityMapping() {
        val response = MobileKnowledgeResponse(
            label = "cup",
            displayName = "Coffee Cup",
            description = "Ceramic cup",
            documents = emptyList()
        )
        val entity = response.toEntity()
        assertEquals("cup", entity.knowledgeObject.label)
        assertEquals("Coffee Cup", entity.knowledgeObject.displayName)
    }
}
