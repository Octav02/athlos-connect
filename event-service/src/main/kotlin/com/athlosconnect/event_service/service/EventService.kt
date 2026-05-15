package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventDto
import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventStatus
import com.athlosconnect.event_service.repository.EventRepository
import com.athlosconnect.event_service.util.GeometryUtil
import org.hibernate.Hibernate
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class EventService(
    private val eventRepository: EventRepository,
    private val eventMessagePublisher: EventMessagePublisher
) {

    @Transactional
    fun createEvent(eventDto: EventDto, creatorId: Long): EventDto {
        val locationPoint = GeometryUtil.createPoint(eventDto.longitude, eventDto.latitude)

        val event = Event(
            title = eventDto.title,
            description = eventDto.description,
            activityType = eventDto.activityType,
            startTime = eventDto.startTime,
            endTime = eventDto.endTime,
            capacity = eventDto.capacity,
            creatorId = creatorId,
            locationName = eventDto.locationName,
            locationCoordinates = locationPoint,
            address = eventDto.address,
            city = eventDto.city,
            state = eventDto.state,
            zipCode = eventDto.zipCode
        )

        val savedEvent = eventRepository.save(event)
        eventMessagePublisher.publishEventCreated(toEventDto(savedEvent))
        return toEventDto(savedEvent)
    }

    @Transactional(readOnly = true)
    fun getEventById(eventId: Long): EventDto {
        val event = eventRepository.findById(eventId)
            .orElseThrow { NoSuchElementException("Event not found with ID: $eventId") }
        return toEventDto(event)
    }

    @Transactional(readOnly = true)
    fun getAllEvents(pageable: Pageable): Page<EventDto> {
        return eventRepository
            .findAll(pageable)
            .map { toEventDto(it) }
    }

    @Transactional
    fun updateEvent(eventId: Long, eventDto: EventDto, userId: Long): EventDto {
        val event = eventRepository.findById(eventId)
            .orElseThrow { NoSuchElementException("Event not found with ID: $eventId") }

        if (event.creatorId != userId) {
            throw IllegalAccessException("Only the creator can update this event")
        }

        event.title = eventDto.title
        event.description = eventDto.description
        event.activityType = eventDto.activityType
        event.startTime = eventDto.startTime
        event.endTime = eventDto.endTime
        event.capacity = eventDto.capacity
        event.locationName = eventDto.locationName
        event.locationCoordinates = GeometryUtil.createPoint(eventDto.longitude, eventDto.latitude)
        event.address = eventDto.address
        event.city = eventDto.city
        event.state = eventDto.state
        event.zipCode = eventDto.zipCode

        val updatedEvent = eventRepository.save(event)
        eventMessagePublisher.publishEventUpdated(toEventDto(updatedEvent))
        return toEventDto(updatedEvent)
    }

    @Transactional
    fun cancelEvent(eventId: Long, userId: Long): EventDto {
        val event = eventRepository.findById(eventId)
            .orElseThrow { NoSuchElementException("Event not found with ID: $eventId") }

        if (event.creatorId != userId) {
            throw IllegalAccessException("Only the creator can cancel this event")
        }

        event.status = EventStatus.CANCELLED
        val cancelledEvent = eventRepository.save(event)
        eventMessagePublisher.publishEventCancelled(toEventDto(cancelledEvent))
        return toEventDto(cancelledEvent)
    }

    @Transactional(readOnly = true)
    fun getEventsByCreator(creatorId: Long, pageable: Pageable): Page<EventDto> {
        return eventRepository.findByCreatorId(creatorId, pageable)
            .map { this.toEventDto(it) }
    }

    @Transactional(readOnly = true)
    fun findNearbyEvents(
        latitude: Double,
        longitude: Double,
        radiusInKm: Double,
        pageable: Pageable
    ): Page<EventDto> {
        val point = GeometryUtil.createPoint(longitude, latitude)
        val radiusInMeters = radiusInKm * 1000

        return eventRepository.findNearbyEvents(
            point,
            radiusInMeters,
            EventStatus.ACTIVE,
            LocalDateTime.now(),
            pageable
        ).map { this.toEventDto(it) }
    }

    @Transactional(readOnly = true)
    fun findEventsByActivityType(
        activityType: String,
        pageable: Pageable
    ): Page<EventDto> {
        return eventRepository.findByActivityTypeAndStatusAndStartTimeAfter(
            activityType,
            EventStatus.ACTIVE,
            LocalDateTime.now(),
            pageable
        ).map { this.toEventDto(it) }
    }

    private fun toEventDto(event: Event): EventDto {
        val coordinates = event.locationCoordinates

        val participantCount = try {
            synchronized(event) {
                if (!Hibernate.isInitialized(event.participants)) {
                    Hibernate.initialize(event.participants)
                }
                event.participants.size
            }
        } catch (e: Exception) {
            0
        }


        return EventDto(
            id = event.id,
            title = event.title,
            description = event.description,
            activityType = event.activityType,
            startTime = event.startTime,
            endTime = event.endTime,
            capacity = event.capacity,
            locationName = event.locationName,
            latitude = coordinates.y,
            longitude = coordinates.x,
            address = event.address,
            city = event.city,
            state = event.state,
            zipCode = event.zipCode,
            status = event.status,
            createdAt = event.createdAt,
            updatedAt = event.updatedAt,
            creatorId = event.creatorId,
            participantCount = event.participants.size
        )
    }
}