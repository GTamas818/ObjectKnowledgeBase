/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.remote

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface MobileKnowledgeApi {

    @GET("api/mobile/knowledge")
    suspend fun getKnowledge(
        @Query("name") name: String,
        @Query("version") version: String,
        @Query("label") label: String
    ): MobileKnowledgeResponse

    @GET("api/mobile/knowledge")
    suspend fun getAllKnowledge(
        @Query("name") name: String,
        @Query("version") version: String
    ): MobileKnowledgeListResponse

    @Streaming
    @GET("api/mobile/documents/{id}/download")
    suspend fun downloadDocument(
        @Path("id") id: Long
    ): Response<ResponseBody>
}