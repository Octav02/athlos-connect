package com.athlosconnect.event_service.repository

import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventStatus
import org.locationtech.jts.geom.Point
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface EventRepository : JpaRepository<Event, Long> {

    fun findByCreatorId(creatorId: Long, pageable: Pageable): Page<Event>

    fun findByActivityTypeAndStatusAndStartTimeAfter(
        activityType: String,
        status: EventStatus,
        startTime: LocalDateTime,
        pageable: Pageable
    ): Page<Event>

    @Query("""
    SELECT e FROM Event e
    WHERE e.status = :status
    AND e.startTime > :startTime
    AND function('ST_DWithin', e.locationCoordinates, :point, :radiusInMeters) = true
    """)
    fun findNearbyEvents(
        point: Point,
        radiusInMeters: Double,
        status: EventStatus,
        startTime: LocalDateTime,
        pageable: Pageable
    ): Page<Event>
}