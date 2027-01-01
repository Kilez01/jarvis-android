package com.jarvis.assistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long = 1,
    val role: String,
    val content: String,
    val timestamp: Long
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: Long = 1,
    val title: String,
    val createdAt: Long
)
