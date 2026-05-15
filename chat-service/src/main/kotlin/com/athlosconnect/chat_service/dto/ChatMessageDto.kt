package com.athlosconnect.chat_service.dto

import com.athlosconnect.chat_service.model.MessageType
import java.time.LocalDateTime

data class ChatMessageDto(
    val id: Long? = null,
    val chatRoomId: Long,
    val senderId: Long,
    val content: String,
    val sentAt: LocalDateTime = LocalDateTime.now(),
    val attachmentUrl: String? = null,
    val messageType: MessageType = MessageType.TEXT,
    val senderName: String? = null,
    val isRead: Boolean = false
)

data class SendMessageRequest(
    val chatRoomId: Long,
    val content: String,
    val messageType: MessageType = MessageType.TEXT,
    val attachmentUrl: String? = null
)

data class MessageListResponse(
    val messages: List<ChatMessageDto>,
    val totalPages: Int,
    val currentPage: Int,
    val totalMessages: Long
)