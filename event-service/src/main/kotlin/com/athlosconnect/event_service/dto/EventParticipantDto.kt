package com.athlosconnect.event_service.dto

import com.athlosconnect.event_service.model.ParticipationStatus
import java.time.LocalDateTime

data class EventParticipantDto(
    val id: Long? = null,
    val eventId: Long,
    val userId: Long,
    val status: ParticipationStatus,
    val registeredAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)