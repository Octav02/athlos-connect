package com.athlosconnect.event_service.repository

import com.athlosconnect.event_service.model.EventParticipant
import com.athlosconnect.event_service.model.ParticipationStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface EventParticipantRepository : JpaRepository<EventParticipant, Long> {

    fun findByEventIdAndUserId(eventId: Long, userId: Long): Optional<EventParticipant>

    fun findByEventId(eventId: Long, pageable: Pageable): Page<EventParticipant>

    fun countByEventIdAndStatus(eventId: Long, status: ParticipationStatus): Int

    fun findByUserIdAndStatus(userId: Long, status: ParticipationStatus, pageable: Pageable): Page<EventParticipant>

    @Query("""
        SELECT ep FROM EventParticipant ep
        JOIN FETCH ep.event e
        WHERE ep.userId = :userId
        AND e.startTime > :now
        ORDER BY e.startTime ASC
    """)
    fun findUpcomingEventsByUserId(userId: Long, now: java.time.LocalDateTime, pageable: Pageable): Page<EventParticipant>
}