package com.jarvis.assistant.data.remote

data class ChatMessageDto(
    val role: String,
    val content: String
)

data class ChatRequestDto(
    val message: String,
    val history: List<ChatMessageDto> = emptyList()
)

data class ChatResponseDto(
    val reply: String,
    val tool_used: String? = null
)

data class HealthDto(
    val status: String,
    val service: String,
    val version: String
)
