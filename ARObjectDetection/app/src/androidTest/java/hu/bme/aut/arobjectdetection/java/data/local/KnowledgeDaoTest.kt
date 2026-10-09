/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KnowledgeDaoTest {

    private lateinit var database: KnowledgeDatabase
    private lateinit var dao: KnowledgeDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, KnowledgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.knowledgeDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testUpsertAndGetKnowledge() = runBlocking {
        val obj = KnowledgeObjectEntity(label = "chair", displayName = "Chair", description = "A comfortable chair.")
        val doc = DocumentEntity(id = 1L, objectLabel = "chair", fileName = "chair.pdf", downloadUrl = "https://example.com/chair.pdf")
        val item = KnowledgeWithDocuments(knowledgeObject = obj, documents = listOf(doc))

        dao.upsertOne("YOLOv8", "8.1", System.currentTimeMillis(), item)

        val retrieved = dao.getKnowledgeByLabel("chair")
        assertNotNull(retrieved)
        assertEquals("Chair", retrieved?.knowledgeObject?.displayName)
        assertEquals(1, retrieved?.documents?.size)
        assertEquals("chair.pdf", retrieved?.documents?.get(0)?.fileName)
    }
}
