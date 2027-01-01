package com.jarvis.assistant.domain.model

data class Message(
    val id: Long = 0,
    val conversationId: Long = 1,
    val role: String, // "user" ou "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class Conversation(
    val id: Long = 1,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)
