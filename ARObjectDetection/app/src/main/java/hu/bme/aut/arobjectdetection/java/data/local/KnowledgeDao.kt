/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.local

import androidx.room.*

@Dao
interface KnowledgeDao {

    @Transaction
    @Query("SELECT * FROM knowledge_objects WHERE label = :label")
    suspend fun getKnowledgeByLabel(label: String): KnowledgeWithDocuments?

    @Transaction
    @Query("SELECT * FROM knowledge_objects")
    suspend fun getAllKnowledge(): List<KnowledgeWithDocuments>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledge(knowledge: KnowledgeObjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<DocumentEntity>)

    @Query("DELETE FROM knowledge_objects")
    suspend fun clearAllKnowledge()

    @Query("DELETE FROM documents")
    suspend fun clearAllDocuments()

    @Query("SELECT * FROM sync_metadata WHERE id = 1")
    suspend fun getSyncMetadata(): SyncMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateSyncMetadata(metadata: SyncMetadataEntity)

    @Transaction
    suspend fun replaceAll(modelName: String, modelVersion: String, timestamp: Long, items: List<KnowledgeWithDocuments>) {
        clearAllKnowledge()
        clearAllDocuments()
        items.forEach { item ->
            upsertKnowledge(item.knowledgeObject)
            insertDocuments(item.documents)
        }
        updateSyncMetadata(SyncMetadataEntity(id = 1, modelName = modelName, modelVersion = modelVersion, lastSyncTimestamp = timestamp))
    }

    @Transaction
    suspend fun upsertOne(modelName: String, modelVersion: String, timestamp: Long, item: KnowledgeWithDocuments) {
        upsertKnowledge(item.knowledgeObject)
        insertDocuments(item.documents)
        updateSyncMetadata(SyncMetadataEntity(id = 1, modelName = modelName, modelVersion = modelVersion, lastSyncTimestamp = timestamp))
    }
}
