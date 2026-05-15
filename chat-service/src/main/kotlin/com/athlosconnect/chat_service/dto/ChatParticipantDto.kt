package com.athlosconnect.chat_service.dto

import java.time.LocalDateTime

data class ChatParticipantDto(
    val id: Long? = null,
    val userId: Long,
    val chatRoomId: Long,
    val joinedAt: LocalDateTime = LocalDateTime.now(),
    val isAdmin: Boolean = false,
    val userName: String? = null,
    val userFirstName: String? = null,
    val userLastName: String? = null
)

data class ParticipantListResponse(
    val participants: List<ChatParticipantDto>
)