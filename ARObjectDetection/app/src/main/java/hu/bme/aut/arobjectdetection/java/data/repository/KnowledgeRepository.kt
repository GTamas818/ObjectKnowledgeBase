/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.repository

import android.content.Context
import android.util.Log
import hu.bme.aut.arobjectdetection.java.data.dto.MobileDocumentResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.local.*
import hu.bme.aut.arobjectdetection.java.data.remote.RetrofitProvider
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import java.io.File

class KnowledgeRepository private constructor(context: Context) {

    private val dao: KnowledgeDao = KnowledgeDatabase.getDatabase(context).knowledgeDao()

    companion object {
        private const val SYNC_INTERVAL = 60 * 60 * 1000L // 1 hour

        @Volatile
        private var instance: KnowledgeRepository? = null

        fun getInstance(context: Context? = null): KnowledgeRepository {
            return instance ?: synchronized(this) {
                if (instance == null && context != null) {
                    instance = KnowledgeRepository(context)
                }
                instance ?: throw IllegalStateException("KnowledgeRepository must be initialized with context first.")
            }
        }
    }

    suspend fun getKnowledge(
        name: String,
        version: String,
        label: String
    ): RepositoryResult<MobileKnowledgeResponse> {
        val metadata = dao.getSyncMetadata()
        val isModelSame = metadata?.modelName == name && metadata.modelVersion == version
        
        return try {
            val response = RetrofitProvider.api.getKnowledge(name, version, label)
            syncOne(name, version, response)
            RepositoryResult(response, isServerAvailable = true)
        } catch (e: Exception) {
            Log.w("KnowledgeRepository", "API call failed, falling back to Room for label: $label", e)
            val localData = dao.getKnowledgeByLabel(label)
            if (localData != null && isModelSame) {
                RepositoryResult(localData.toResponse(), isServerAvailable = false)
            } else {
                throw e
            }
        }
    }

    suspend fun getAllKnowledge(
        name: String,
        version: String
    ): RepositoryResult<MobileKnowledgeListResponse> {
        val metadata = dao.getSyncMetadata()
        val currentTime = System.currentTimeMillis()
        
        val isModelSame = metadata != null && metadata.modelName == name && metadata.modelVersion == version
        val isCacheFresh = isModelSame && (currentTime - metadata!!.lastSyncTimestamp < SYNC_INTERVAL)

        if (isCacheFresh) {
            Log.d("KnowledgeRepository", "Cache is fresh for $name $version. Returning local data.")
            val localItems = dao.getAllKnowledge()
            return RepositoryResult(
                MobileKnowledgeListResponse(localItems.map { it.toResponse() }),
                isServerAvailable = true // Assume available as we skip API
            )
        }

        return try {
            val response = RetrofitProvider.api.getAllKnowledge(name, version)
            
            // Full sync with local database
            syncAll(name, version, response.knowledgeObjects)
            
            RepositoryResult(response, isServerAvailable = true)
        } catch (e: Exception) {
            Log.w("KnowledgeRepository", "API call failed, falling back to Room for all knowledge", e)
            if (isModelSame) {
                val localItems = dao.getAllKnowledge()
                RepositoryResult(
                    MobileKnowledgeListResponse(localItems.map { it.toResponse() }),
                    isServerAvailable = false
                )
            } else {
                throw e
            }
        }
    }

    private suspend fun syncOne(name: String, version: String, response: MobileKnowledgeResponse) {
        val metadata = dao.getSyncMetadata()
        val item = response.toEntity()
        
        if (metadata != null && (metadata.modelName != name || metadata.modelVersion != version)) {
            Log.d("KnowledgeRepository", "Model mismatch detected. Clearing local data before single sync.")
            // Model changed, so we must clear and reset timestamp to 0 because we don't have the full catalog yet
            dao.replaceAll(name, version, 0L, listOf(item))
        } else {
            // Keep existing timestamp if model matches. 
            // If no metadata exists yet, lastSyncTimestamp remains 0.
            val timestamp = metadata?.lastSyncTimestamp ?: 0L
            dao.upsertOne(name, version, timestamp, item)
        }
    }

    private suspend fun syncAll(name: String, version: String, items: List<MobileKnowledgeResponse>) {
        val currentTime = System.currentTimeMillis()
        val entities = items.map { it.toEntity() }
        
        // Full sync always updates the timestamp to current time
        dao.replaceAll(name, version, currentTime, entities)
    }

    suspend fun downloadDocument(
        id: Long,
        fileName: String,
        storage: DocumentStorage
    ): File {

        val response = RetrofitProvider.api.downloadDocument(id)

        if (!response.isSuccessful || response.body() == null) {
            throw Exception("Document download failed.")
        }

        return storage.saveDocument(
            fileName,
            response.body()!!
        )
    }
}

data class RepositoryResult<T>(
    val data: T,
    val isServerAvailable: Boolean
)

// Extension Mappers
fun MobileKnowledgeResponse.toEntity(): KnowledgeWithDocuments {
    return KnowledgeWithDocuments(
        knowledgeObject = KnowledgeObjectEntity(this.label, this.displayName, this.description),
        documents = this.documents.map { doc ->
            DocumentEntity(doc.id, this.label, doc.fileName, doc.downloadUrl)
        }
    )
}

fun KnowledgeWithDocuments.toResponse(): MobileKnowledgeResponse {
    return MobileKnowledgeResponse(
        label = knowledgeObject.label,
        displayName = knowledgeObject.displayName,
        description = knowledgeObject.description,
        documents = documents.map { doc ->
            MobileDocumentResponse(doc.id, doc.fileName, doc.downloadUrl)
        }
    )
}
