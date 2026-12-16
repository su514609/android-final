package com.cuotiben.app.ai

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface AiApi {

    @POST("api/paas/v4/chat/completions")
    suspend fun chat(
        @Header("Authorization") auth: String,
        @Body request: ChatRequest
    ): ChatResponse
}
