package com.athlosconnect.event_service.controller

import com.athlosconnect.event_service.dto.EventParticipantDto
import com.athlosconnect.event_service.service.ParticipantService
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/events")
class ParticipantController(private val participantService: ParticipantService) {

    @PostMapping("/{eventId}/participants")
    fun registerForEvent(
        @PathVariable eventId: Long,
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<EventParticipantDto> {
        val userId = getUserIdFromUserDetails(userDetails)
        val registration = participantService.registerForEvent(eventId, userId)
        return ResponseEntity.status(HttpStatus.CREATED).body(registration)
    }

    @DeleteMapping("/{eventId}/participants")
    fun unregisterFromEvent(
        @PathVariable eventId: Long,
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<Void> {
        val userId = getUserIdFromUserDetails(userDetails)
        participantService.unregisterFromEvent(eventId, userId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{eventId}/participants")
    fun getEventParticipants(
        @PathVariable eventId: Long,
        pageable: Pageable
    ): ResponseEntity<Page<EventParticipantDto>> {
        val participants = participantService.getEventParticipants(eventId, pageable)
        return ResponseEntity.ok(participants)
    }

    @GetMapping("/my-events")
    fun getUserEvents(
        @AuthenticationPrincipal userDetails: UserDetails,
        pageable: Pageable
    ): ResponseEntity<Page<EventParticipantDto>> {
        val userId = getUserIdFromUserDetails(userDetails)
        val events = participantService.getUserEvents(userId, pageable)
        return ResponseEntity.ok(events)
    }

    @GetMapping("/my-upcoming-events")
    fun getUserUpcomingEvents(
        @AuthenticationPrincipal userDetails: UserDetails,
        pageable: Pageable
    ): ResponseEntity<Page<EventParticipantDto>> {
        val userId = getUserIdFromUserDetails(userDetails)
        val events = participantService.getUserUpcomingEvents(userId, pageable)
        return ResponseEntity.ok(events)
    }

    private fun getUserIdFromUserDetails(userDetails: UserDetails): Long {
        return userDetails.username.toLong()
    }
}