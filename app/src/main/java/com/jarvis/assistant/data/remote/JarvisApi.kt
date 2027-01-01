package com.jarvis.assistant.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface JarvisApi {
    @GET("/api/health")
    suspend fun health(): HealthDto

    @POST("/api/chat")
    suspend fun chat(@Body request: ChatRequestDto): ChatResponseDto
}
