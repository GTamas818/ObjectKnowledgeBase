package com.objectknowledgebase.testapp.data.repository

import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeListResponse
import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeResponse
import com.objectknowledgebase.testapp.data.remote.RetrofitProvider
import com.objectknowledgebase.testapp.data.storage.DocumentStorage
import okhttp3.ResponseBody
import retrofit2.Response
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