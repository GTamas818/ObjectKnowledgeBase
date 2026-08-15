/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.repository

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.remote.RetrofitProvider
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import java.io.File

class KnowledgeRepository {

    suspend fun getKnowledge(
        name: String,
        version: String,
        label: String
    ): MobileKnowledgeResponse {
        return RetrofitProvider.api.getKnowledge(
            name,
            version,
            label
        )
    }

    suspend fun getAllKnowledge(
        name: String,
        version: String
    ): MobileKnowledgeListResponse {
        return RetrofitProvider.api.getAllKnowledge(
            name,
            version
        )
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