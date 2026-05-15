package com.athlosconnect.event_service.dto

import com.athlosconnect.event_service.model.EventStatus
import jakarta.validation.constraints.*
import java.time.LocalDateTime

data class EventDto(
    val id: Long? = null,

    @field:NotBlank(message = "Title is required")
    @field:Size(min = 3, max = 255, message = "Title must be between 3 and 255 characters")
    val title: String,

    val description: String? = null,

    @field:NotBlank(message = "Activity type is required")
    val activityType: String,

    @field:NotNull(message = "Start time is required")
    @field:Future(message = "Start time must be in the future")
    val startTime: LocalDateTime,

    @field:NotNull(message = "End time is required")
    @field:Future(message = "End time must be in the future")
    val endTime: LocalDateTime,

    @field:Min(value = 1, message = "Capacity must be at least 1")
    val capacity: Int,

    @field:NotBlank(message = "Location name is required")
    val locationName: String,

    @field:NotNull(message = "Latitude is required")
    @field:DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @field:DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    val latitude: Double,

    @field:NotNull(message = "Longitude is required")
    @field:DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @field:DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    val longitude: Double,

    val address: String? = null,
    val city: String? = null,
    val state: String? = null,
    val zipCode: String? = null,
    val status: EventStatus? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val creatorId: Long? = null,
    val participantCount: Int? = null
)