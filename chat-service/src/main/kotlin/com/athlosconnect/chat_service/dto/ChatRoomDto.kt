package com.athlosconnect.chat_service.dto

import java.time.LocalDateTime

data class ChatRoomDto(
    val id: Long? = null,
    val name: String,
    val isGroupChat: Boolean,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val participantIds: List<Long>,
    val lastMessage: ChatMessageDto? = null,
    val unreadCount: Long = 0
)

data class CreateDirectChatRequest(
    val otherUserId: Long
)

data class CreateGroupChatRequest(
    val name: String,
    val participantIds: List<Long>
)

data class ChatRoomListResponse(
    val chatRooms: List<ChatRoomDto>
)

data class AddParticipantsRequest(
    val userIds: List<Long>
)