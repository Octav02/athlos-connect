package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.dto.FriendConnectionResponse
import com.athlosconnect.user_service.dto.FriendRequestDto
import com.athlosconnect.user_service.dto.FriendResponse
import com.athlosconnect.user_service.dto.UserSearchResponse
import com.athlosconnect.user_service.model.FriendConnection
import com.athlosconnect.user_service.model.FriendshipStatus
import com.athlosconnect.user_service.model.User
import org.slf4j.LoggerFactory
import com.athlosconnect.user_service.repository.FriendConnectionRepository
import com.athlosconnect.user_service.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.*

@Service
class FriendConnectionService(
    private val friendConnectionRepository: FriendConnectionRepository,
    private val userRepository: UserRepository
) {

    private val logger = LoggerFactory.getLogger(javaClass)
    fun getFriends(userId: Long): List<FriendResponse> {
        val guser = getUserById(userId)
        val connections = friendConnectionRepository.findAcceptedConnectionsForUser(userId)

        return connections.map { connection ->
            if (connection.requester.id == userId) {
                mapUserToFriendResponse(connection.addressee, connection.id!!, connection.createdAt)
            } else {
                mapUserToFriendResponse(connection.requester, connection.id!!, connection.createdAt)
            }
        }
    }

    fun getPendingReceivedRequests(userId: Long): List<FriendConnectionResponse> {
        validateUserExists(userId)
        val pendingRequests = friendConnectionRepository.findByAddresseeIdAndStatus(userId, FriendshipStatus.PENDING)
        return pendingRequests.map { mapToFriendConnectionResponse(it) }
    }

    fun getPendingSentRequests(userId: Long): List<FriendConnectionResponse> {
        validateUserExists(userId)
        val pendingRequests = friendConnectionRepository.findByRequesterIdAndStatus(userId, FriendshipStatus.PENDING)
        return pendingRequests.map { mapToFriendConnectionResponse(it) }
    }

    @Transactional
    fun sendFriendRequest(requesterId: Long, friendRequestDto: FriendRequestDto): FriendConnectionResponse {
        val requester = getUserById(requesterId)
        val addressee = getUserById(friendRequestDto.addresseeId)

        if (requester.id == addressee.id) {
            throw IllegalArgumentException("Cannot send friend request to yourself")
        }

        val existingConnection = friendConnectionRepository.findConnectionBetweenUsers(
            requesterId, friendRequestDto.addresseeId
        )

        if (existingConnection.isPresent) {
            val connection = existingConnection.get()
            throw IllegalStateException(
                "A connection already exists between these users with status: ${connection.status}"
            )
        }

        val friendConnection = FriendConnection(
            requester = requester,
            addressee = addressee,
            status = FriendshipStatus.PENDING,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        val savedConnection = friendConnectionRepository.save(friendConnection)
        return mapToFriendConnectionResponse(savedConnection)
    }

    @Transactional
    fun acceptFriendRequest(userId: Long, connectionId: Long): FriendConnectionResponse {
        validateUserExists(userId)
        val connection = getFriendConnectionById(connectionId)

        if (connection.addressee.id != userId) {
            throw IllegalArgumentException("This friend request was not sent to you")
        }

        if (connection.status != FriendshipStatus.PENDING) {
            throw IllegalStateException("This friend request is not in pending state")
        }

        connection.status = FriendshipStatus.ACCEPTED
        connection.updatedAt = LocalDateTime.now()

        val savedConnection = friendConnectionRepository.save(connection)
        return mapToFriendConnectionResponse(savedConnection)
    }

    @Transactional
    fun rejectFriendRequest(userId: Long, connectionId: Long): FriendConnectionResponse {
        validateUserExists(userId)
        val connection = getFriendConnectionById(connectionId)

        if (connection.addressee.id != userId) {
            throw IllegalArgumentException("This friend request was not sent to you")
        }

        if (connection.status != FriendshipStatus.PENDING) {
            throw IllegalStateException("This friend request is not in pending state")
        }

        connection.status = FriendshipStatus.REJECTED
        connection.updatedAt = LocalDateTime.now()

        val savedConnection = friendConnectionRepository.save(connection)
        return mapToFriendConnectionResponse(savedConnection)
    }

    @Transactional
    fun cancelFriendRequest(userId: Long, connectionId: Long) {
        validateUserExists(userId)
        val connection = getFriendConnectionById(connectionId)

        if (connection.requester.id != userId) {
            throw IllegalArgumentException("This friend request was not sent by you")
        }

        if (connection.status != FriendshipStatus.PENDING) {
            throw IllegalStateException("This friend request is not in pending state")
        }

        friendConnectionRepository.delete(connection)
    }

    @Transactional
    fun removeFriend(userId: Long, friendId: Long) {
        validateUserExists(userId)
        validateUserExists(friendId)

        val connection = friendConnectionRepository.findConnectionBetweenUsers(userId, friendId)
            .orElseThrow { IllegalStateException("No friendship exists between these users") }

        if (connection.status != FriendshipStatus.ACCEPTED) {
            throw IllegalStateException("These users are not friends")
        }

        friendConnectionRepository.delete(connection)
    }

    fun searchUsers(query: String): List<UserSearchResponse> {
        if (query.length < 2) {
            return emptyList()
        }

        val searchTerm = query.lowercase()
        logger.info("Searching for users with term: $searchTerm")
        val users = userRepository.searchByTerm(searchTerm)
        logger.info("Found ${users.size} users")

        return users.map { mapToUserSearchResponse(it) }
    }

    private fun getUserById(userId: Long): User {
        return userRepository.findById(userId)
            .orElseThrow { NoSuchElementException("User not found with id: $userId") }
    }

    private fun validateUserExists(userId: Long) {
        if (!userRepository.existsById(userId)) {
            throw NoSuchElementException("User not found with id: $userId")
        }
    }

    private fun getFriendConnectionById(connectionId: Long): FriendConnection {
        return friendConnectionRepository.findById(connectionId)
            .orElseThrow { NoSuchElementException("Friend connection not found with id: $connectionId") }
    }

    private fun mapToFriendConnectionResponse(connection: FriendConnection): FriendConnectionResponse {
        return FriendConnectionResponse(
            id = connection.id!!,
            requesterId = connection.requester.id!!,
            requesterFirstName = connection.requester.firstName,
            requesterLastName = connection.requester.lastName,
            requesterEmail = connection.requester.email,
            requesterProfilePictureUrl = connection.requester.profilePictureUrl,
            addresseeId = connection.addressee.id!!,
            addresseeFirstName = connection.addressee.firstName,
            addresseeLastName = connection.addressee.lastName,
            addresseeEmail = connection.addressee.email,
            addresseeProfilePictureUrl = connection.addressee.profilePictureUrl,
            status = connection.status,
            createdAt = connection.createdAt,
            updatedAt = connection.updatedAt
        )
    }

    private fun mapUserToFriendResponse(user: User, connectionId: Long, connectionCreatedAt: LocalDateTime): FriendResponse {
        return FriendResponse(
            id = user.id!!,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            profilePictureUrl = user.profilePictureUrl,
            friendshipId = connectionId,
            friendsSince = connectionCreatedAt
        )
    }

    private fun mapToUserSearchResponse(user: User): UserSearchResponse {
        return UserSearchResponse(
            id = user.id!!,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            profilePictureUrl = user.profilePictureUrl
        )
    }
}