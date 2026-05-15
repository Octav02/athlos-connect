package com.athlosconnect.user_service.controller

import com.athlosconnect.user_service.dto.FriendConnectionResponse
import com.athlosconnect.user_service.dto.FriendRequestDto
import com.athlosconnect.user_service.dto.FriendResponse
import com.athlosconnect.user_service.dto.UserSearchResponse
import com.athlosconnect.user_service.service.FriendConnectionService
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/users")
class FriendConnectionController(private val friendConnectionService: FriendConnectionService) {

    private val logger = LoggerFactory.getLogger(FriendConnectionController::class.java)

    @GetMapping("/{userId}/friends")
    fun getFriends(@PathVariable userId: Long): ResponseEntity<List<FriendResponse>> {

        val friends = friendConnectionService.getFriends(userId)
        return ResponseEntity.ok(friends)
    }

    @GetMapping("/{userId}/friends/requests/received")
    fun getPendingReceivedRequests(@PathVariable userId: Long): ResponseEntity<List<FriendConnectionResponse>> {
        val requests = friendConnectionService.getPendingReceivedRequests(userId)
        return ResponseEntity.ok(requests)
    }

    @GetMapping("/{userId}/friends/requests/sent")
    fun getPendingSentRequests(@PathVariable userId: Long): ResponseEntity<List<FriendConnectionResponse>> {
        val requests = friendConnectionService.getPendingSentRequests(userId)
        return ResponseEntity.ok(requests)
    }

    @PostMapping("/{userId}/friends/requests")
    fun sendFriendRequest(
        @PathVariable userId: Long,
        @Valid @RequestBody request: FriendRequestDto
    ): ResponseEntity<FriendConnectionResponse> {
        val friendRequest = friendConnectionService.sendFriendRequest(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(friendRequest)
    }

    @PutMapping("/{userId}/friends/requests/{connectionId}/accept")
    fun acceptFriendRequest(
        @PathVariable userId: Long,
        @PathVariable connectionId: Long
    ): ResponseEntity<FriendConnectionResponse> {
        val acceptedRequest = friendConnectionService.acceptFriendRequest(userId, connectionId)
        return ResponseEntity.ok(acceptedRequest)
    }

    @PutMapping("/{userId}/friends/requests/{connectionId}/reject")
    fun rejectFriendRequest(
        @PathVariable userId: Long,
        @PathVariable connectionId: Long
    ): ResponseEntity<FriendConnectionResponse> {
        val rejectedRequest = friendConnectionService.rejectFriendRequest(userId, connectionId)
        return ResponseEntity.ok(rejectedRequest)
    }

    @DeleteMapping("/{userId}/friends/requests/{connectionId}")
    fun cancelFriendRequest(
        @PathVariable userId: Long,
        @PathVariable connectionId: Long
    ): ResponseEntity<Unit> {
        friendConnectionService.cancelFriendRequest(userId, connectionId)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{userId}/friends/{friendId}")
    fun removeFriend(
        @PathVariable userId: Long,
        @PathVariable friendId: Long
    ): ResponseEntity<Void> {
        friendConnectionService.removeFriend(userId, friendId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/search")
    fun searchUsers(
        @RequestParam query: String
    ): ResponseEntity<List<UserSearchResponse>> {
        logger.info("Searching for users with query: {}", query)
        val users = friendConnectionService.searchUsers(query)
        return ResponseEntity.ok(users)
    }
}