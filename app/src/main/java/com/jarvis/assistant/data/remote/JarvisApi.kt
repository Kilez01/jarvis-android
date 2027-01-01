package com.jarvis.assistant.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface JarvisApi {
    @GET("/api/health")
    suspend fun health(): HealthDto

    @POST("/api/chat")
    suspend fun chat(@Body request: ChatRequestDto): ChatResponseDto

    @POST("/api/wifi/scan-result")
    suspend fun sendWifiScan(@Body report: WifiScanReportDto): WifiReplyDto

    @POST("/api/wifi/analyze")
    suspend fun analyzeWifi(@Body net: WifiAnalyzeDto): WifiReplyDto
}
