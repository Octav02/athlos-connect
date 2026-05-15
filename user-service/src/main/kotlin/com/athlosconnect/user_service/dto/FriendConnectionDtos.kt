package com.athlosconnect.user_service.dto

import com.athlosconnect.user_service.model.FriendshipStatus
import jakarta.validation.constraints.NotNull
import java.time.LocalDateTime

data class FriendRequestDto(
    @field:NotNull(message = "Addressee ID is required")
    val addresseeId: Long
)

data class FriendConnectionResponse(
    val id: Long,
    val requesterId: Long,
    val requesterFirstName: String,
    val requesterLastName: String,
    val requesterEmail: String,
    val requesterProfilePictureUrl: String?,
    val addresseeId: Long,
    val addresseeFirstName: String,
    val addresseeLastName: String,
    val addresseeEmail: String,
    val addresseeProfilePictureUrl: String?,
    val status: FriendshipStatus,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

data class FriendResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val profilePictureUrl: String?,
    val friendshipId: Long,
    val friendsSince: LocalDateTime
)

data class UserSearchResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val profilePictureUrl: String?
)