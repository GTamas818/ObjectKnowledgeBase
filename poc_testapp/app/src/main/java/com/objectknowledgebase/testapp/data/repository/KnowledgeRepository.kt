package com.objectknowledgebase.testapp.data.repository

import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeListResponse
import com.objectknowledgebase.testapp.data.dto.MobileKnowledgeResponse
import com.objectknowledgebase.testapp.data.remote.RetrofitProvider
import okhttp3.ResponseBody
import retrofit2.Response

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
        id: Long
    ): Response<ResponseBody> {
        return RetrofitProvider.api.downloadDocument(id)
    }
}