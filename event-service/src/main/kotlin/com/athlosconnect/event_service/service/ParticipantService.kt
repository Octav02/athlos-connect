package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventParticipantDto
import com.athlosconnect.event_service.model.EventParticipant
import com.athlosconnect.event_service.model.ParticipationStatus
import com.athlosconnect.event_service.repository.EventParticipantRepository
import com.athlosconnect.event_service.repository.EventRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ParticipantService(
    private val eventRepository: EventRepository,
    private val participantRepository: EventParticipantRepository,
    private val eventMessagePublisher: EventMessagePublisher
) {

    @Transactional
    fun registerForEvent(eventId: Long, userId: Long): EventParticipantDto {
        val event = eventRepository.findById(eventId)
            .orElseThrow { NoSuchElementException("Event not found with ID: $eventId") }

        participantRepository.findByEventIdAndUserId(eventId, userId).ifPresent {
            throw IllegalStateException("User is already registered for this event")
        }

        val registeredCount = participantRepository.countByEventIdAndStatus(eventId, ParticipationStatus.REGISTERED)

        val status = if (registeredCount < event.capacity) {
            ParticipationStatus.REGISTERED
        } else {
            ParticipationStatus.WAITLISTED
        }

        val participant = EventParticipant(
            event = event,
            userId = userId,
            status = status
        )

        val savedParticipant = participantRepository.save(participant)
        val participantDto = toParticipantDto(savedParticipant)

        eventMessagePublisher.publishParticipantAdded(participantDto)
        return participantDto
    }

    @Transactional
    fun unregisterFromEvent(eventId: Long, userId: Long) {
        val participant = participantRepository.findByEventIdAndUserId(eventId, userId)
            .orElseThrow { NoSuchElementException("Participant not found") }

        if (participant.event.startTime.isBefore(LocalDateTime.now())) {
            throw IllegalStateException("Cannot unregister from an event that has already started")
        }

        participantRepository.delete(participant)

        val wasRegistered = participant.status == ParticipationStatus.REGISTERED
        val participantDto = toParticipantDto(participant)

        eventMessagePublisher.publishParticipantRemoved(participantDto)

        if (wasRegistered) {
            promoteFromWaitlist(eventId)
        }
    }

    @Transactional(readOnly = true)
    fun getEventParticipants(eventId: Long, pageable: Pageable): Page<EventParticipantDto> {
        return participantRepository.findByEventId(eventId, pageable)
            .map { this.toParticipantDto(it) }
    }

    @Transactional(readOnly = true)
    fun getUserEvents(userId: Long, pageable: Pageable): Page<EventParticipantDto> {
        return participantRepository.findByUserIdAndStatus(userId, ParticipationStatus.REGISTERED, pageable)
            .map { this.toParticipantDto(it) }
    }

    @Transactional(readOnly = true)
    fun getUserUpcomingEvents(userId: Long, pageable: Pageable): Page<EventParticipantDto> {
        return participantRepository.findUpcomingEventsByUserId(userId, LocalDateTime.now(), pageable)
            .map { this.toParticipantDto(it) }
    }

    @Transactional
    fun promoteFromWaitlist(eventId: Long) {
        val event = eventRepository.findById(eventId)
            .orElseThrow { NoSuchElementException("Event not found with ID: $eventId") }

        val registeredCount = participantRepository.countByEventIdAndStatus(eventId, ParticipationStatus.REGISTERED)

        if (registeredCount < event.capacity) {
            val waitlistedParticipants = participantRepository.findByEventId(eventId, Pageable.ofSize(100))
                .content
                .filter { it.status == ParticipationStatus.WAITLISTED }

            if (waitlistedParticipants.isNotEmpty()) {
                val toPromote = waitlistedParticipants.first()
                toPromote.status = ParticipationStatus.REGISTERED
                toPromote.updatedAt = LocalDateTime.now()

                val promotedParticipant = participantRepository.save(toPromote)
                val participantDto = toParticipantDto(promotedParticipant)

                eventMessagePublisher.publishParticipantStatusChanged(participantDto)
            }
        }
    }

    private fun toParticipantDto(participant: EventParticipant): EventParticipantDto {
        return EventParticipantDto(
            id = participant.id,
            eventId = participant.event.id,
            userId = participant.userId,
            status = participant.status,
            registeredAt = participant.registeredAt,
            updatedAt = participant.updatedAt
        )
    }
}