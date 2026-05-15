package com.athlosconnect.event_service.controller

import com.athlosconnect.event_service.dto.EventDto
import com.athlosconnect.event_service.service.EventService
import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/events")
class EventController(private val eventService: EventService) {

    @PostMapping
    fun createEvent(
        @Valid @RequestBody eventDto: EventDto,
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<EventDto> {
        val userId = getUserIdFromUserDetails(userDetails)
        val createdEvent = eventService.createEvent(eventDto, userId)
        return ResponseEntity.status(HttpStatus.CREATED).body(createdEvent)
    }

    @GetMapping("/{id}")
    fun getEvent(@PathVariable id: Long): ResponseEntity<EventDto> {
        val event = eventService.getEventById(id)
        return ResponseEntity.ok(event)
    }

    @PutMapping("/{id}")
    fun updateEvent(
        @PathVariable id: Long,
        @Valid @RequestBody eventDto: EventDto,
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<EventDto> {
        val userId = getUserIdFromUserDetails(userDetails)
        val updatedEvent = eventService.updateEvent(id, eventDto, userId)
        return ResponseEntity.ok(updatedEvent)
    }

    @DeleteMapping("/{id}")
    fun cancelEvent(
        @PathVariable id: Long,
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<EventDto> {
        val userId = getUserIdFromUserDetails(userDetails)
        val cancelledEvent = eventService.cancelEvent(id, userId)
        return ResponseEntity.ok(cancelledEvent)
    }

    @GetMapping("/created")
    fun getEventsByCreator(
        @AuthenticationPrincipal userDetails: UserDetails,
        pageable: Pageable
    ): ResponseEntity<Page<EventDto>> {
        val userId = getUserIdFromUserDetails(userDetails)
        val events = eventService.getEventsByCreator(userId, pageable)
        return ResponseEntity.ok(events)
    }

    @GetMapping
    fun getAllEvents(pageable: Pageable): ResponseEntity<Page<EventDto>> {
        val eventsPage = eventService.getAllEvents(pageable)
        return ResponseEntity.ok(eventsPage)
    }

    @GetMapping("/nearby")
    fun getNearbyEvents(
        @RequestParam latitude: Double,
        @RequestParam longitude: Double,
        @RequestParam(defaultValue = "10.0") radiusInKm: Double,
        pageable: Pageable
    ): ResponseEntity<Page<EventDto>> {
        val events = eventService.findNearbyEvents(latitude, longitude, radiusInKm, pageable)
        return ResponseEntity.ok(events)
    }

    @GetMapping("/byActivity")
    fun getEventsByActivity(
        @RequestParam activityType: String,
        pageable: Pageable
    ): ResponseEntity<Page<EventDto>> {
        val events = eventService.findEventsByActivityType(activityType, pageable)
        return ResponseEntity.ok(events)
    }

    private fun getUserIdFromUserDetails(userDetails: UserDetails): Long {
        return userDetails.username.toLong()
    }
}