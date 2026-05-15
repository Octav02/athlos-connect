package com.athlosconnect.user_service.controller

import com.athlosconnect.user_service.dto.FriendConnectionResponse
import com.athlosconnect.user_service.dto.FriendRequestDto
import com.athlosconnect.user_service.dto.FriendResponse
import com.athlosconnect.user_service.dto.UserSearchResponse
import com.athlosconnect.user_service.model.FriendshipStatus
import com.athlosconnect.user_service.service.FriendConnectionService
import org.springframework.http.HttpStatus
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class FriendConnectionControllerSpec extends Specification {

    FriendConnectionService friendConnectionService = Mock()

    @Subject
    FriendConnectionController friendConnectionController

    def userId = 1L
    def friendId = 2L
    def connectionId = 1L
    def now = LocalDateTime.now()

    def setup() {
        friendConnectionController = new FriendConnectionController(friendConnectionService)
    }

    def "should get friends successfully"() {
        given: "a user has friends"
        def friends = [
                new FriendResponse(
                        friendId,
                        "friend@example.com",
                        "Jane",
                        "Smith",
                        null,
                        connectionId,
                        now
                )
        ]
        friendConnectionService.getFriends(userId) >> friends

        when: "getting friends"
        def response = friendConnectionController.getFriends(userId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain friends"
        response.body.size() == 1
        response.body[0].id == friendId
        response.body[0].email == "friend@example.com"
        response.body[0].firstName == "Jane"
        response.body[0].lastName == "Smith"
    }

    def "should handle exception when getting friends for non-existent user"() {
        given: "user doesn't exist"
        friendConnectionService.getFriends(99L) >> { throw new NoSuchElementException("User not found with id: 99") }

        when: "getting friends for a non-existent user"
        friendConnectionController.getFriends(99L)

        then: "an exception is thrown"
        thrown(NoSuchElementException)
    }

    def "should get pending received requests successfully"() {
        given: "a user has pending received requests"
        def pendingRequests = [
                new FriendConnectionResponse(
                        connectionId,
                        friendId,
                        "Jane",
                        "Smith",
                        "friend@example.com",
                        null,
                        userId,
                        "John",
                        "Doe",
                        "user@example.com",
                        null,
                        FriendshipStatus.PENDING,
                        now,
                        now
                )
        ]
        friendConnectionService.getPendingReceivedRequests(userId) >> pendingRequests

        when: "getting pending received requests"
        def response = friendConnectionController.getPendingReceivedRequests(userId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain pending requests"
        response.body.size() == 1
        response.body[0].id == connectionId
        response.body[0].requesterId == friendId
        response.body[0].addresseeId == userId
        response.body[0].status == FriendshipStatus.PENDING
    }

    def "should get pending sent requests successfully"() {
        given: "a user has pending sent requests"
        def pendingRequests = [
                new FriendConnectionResponse(
                        connectionId,
                        userId,
                        "John",
                        "Doe",
                        "user@example.com",
                        null,
                        friendId,
                        "Jane",
                        "Smith",
                        "friend@example.com",
                        null,
                        FriendshipStatus.PENDING,
                        now,
                        now
                )
        ]
        friendConnectionService.getPendingSentRequests(userId) >> pendingRequests

        when: "getting pending sent requests"
        def response = friendConnectionController.getPendingSentRequests(userId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain pending requests"
        response.body.size() == 1
        response.body[0].id == connectionId
        response.body[0].requesterId == userId
        response.body[0].addresseeId == friendId
        response.body[0].status == FriendshipStatus.PENDING
    }

    def "should send friend request successfully"() {
        given: "a friend request"
        def request = new FriendRequestDto(friendId)
        def createdRequest = new FriendConnectionResponse(
                connectionId,
                userId,
                "John",
                "Doe",
                "user@example.com",
                null,
                friendId,
                "Jane",
                "Smith",
                "friend@example.com",
                null,
                FriendshipStatus.PENDING,
                now,
                now
        )
        friendConnectionService.sendFriendRequest(userId, request) >> createdRequest

        when: "sending a friend request"
        def response = friendConnectionController.sendFriendRequest(userId, request)

        then: "the response status should be CREATED"
        response.statusCode == HttpStatus.CREATED

        and: "the response body should contain the created request"
        response.body.id == connectionId
        response.body.requesterId == userId
        response.body.addresseeId == friendId
        response.body.status == FriendshipStatus.PENDING
    }

    def "should handle exception when sending friend request to self"() {
        given: "a friend request to self"
        def request = new FriendRequestDto(userId)
        friendConnectionService.sendFriendRequest(userId, request) >> {
            throw new IllegalArgumentException("Cannot send friend request to yourself")
        }

        when: "sending a friend request to self"
        friendConnectionController.sendFriendRequest(userId, request)

        then: "an exception is thrown"
        thrown(IllegalArgumentException)
    }

    def "should accept friend request successfully"() {
        given: "a pending friend request exists"
        def acceptedRequest = new FriendConnectionResponse(
                connectionId,
                friendId,
                "Jane",
                "Smith",
                "friend@example.com",
                null,
                userId,
                "John",
                "Doe",
                "user@example.com",
                null,
                FriendshipStatus.ACCEPTED,
                now,
                now
        )
        friendConnectionService.acceptFriendRequest(userId, connectionId) >> acceptedRequest

        when: "accepting a friend request"
        def response = friendConnectionController.acceptFriendRequest(userId, connectionId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain the accepted request"
        response.body.id == connectionId
        response.body.status == FriendshipStatus.ACCEPTED
    }

    def "should reject friend request successfully"() {
        given: "a pending friend request exists"
        def rejectedRequest = new FriendConnectionResponse(
                connectionId,
                friendId,
                "Jane",
                "Smith",
                "friend@example.com",
                null,
                userId,
                "John",
                "Doe",
                "user@example.com",
                null,
                FriendshipStatus.REJECTED,
                now,
                now
        )
        friendConnectionService.rejectFriendRequest(userId, connectionId) >> rejectedRequest

        when: "rejecting a friend request"
        def response = friendConnectionController.rejectFriendRequest(userId, connectionId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain the rejected request"
        response.body.id == connectionId
        response.body.status == FriendshipStatus.REJECTED
    }

    def "should cancel friend request successfully"() {
        when: "canceling a friend request"
        def response = friendConnectionController.cancelFriendRequest(userId, connectionId)

        then: "the response status should be NO_CONTENT"
        response.statusCode == HttpStatus.NO_CONTENT

        and: "service method was called"
        1 * friendConnectionService.cancelFriendRequest(userId, connectionId)
    }

    def "should remove friend successfully"() {
        when: "removing a friend"
        def response = friendConnectionController.removeFriend(userId, friendId)

        then: "the response status should be NO_CONTENT"
        response.statusCode == HttpStatus.NO_CONTENT

        and: "service method was called"
        1 * friendConnectionService.removeFriend(userId, friendId)
    }

    def "should search users successfully"() {
        given: "users matching search query"
        def searchResults = [
                new UserSearchResponse(
                        userId,
                        "john.doe@example.com",
                        "John",
                        "Doe",
                        null
                ),
                new UserSearchResponse(
                        friendId,
                        "jane.smith@example.com",
                        "Jane",
                        "Smith",
                        null
                )
        ]
        friendConnectionService.searchUsers("doe") >> searchResults

        when: "searching users"
        def response = friendConnectionController.searchUsers("doe")

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain search results"
        response.body.size() == 2
        response.body[0].id == userId
        response.body[0].email == "john.doe@example.com"
        response.body[1].id == friendId
        response.body[1].email == "jane.smith@example.com"
    }
}