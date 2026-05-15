package com.athlosconnect.user_service.service


import com.athlosconnect.user_service.dto.FriendRequestDto
import com.athlosconnect.user_service.model.FriendConnection
import com.athlosconnect.user_service.model.FriendshipStatus
import com.athlosconnect.user_service.model.User
import com.athlosconnect.user_service.repository.FriendConnectionRepository
import com.athlosconnect.user_service.repository.UserRepository
import com.athlosconnect.user_service.service.FriendConnectionService
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Subject
import spock.lang.Unroll

import java.time.LocalDateTime

class FriendConnectionServiceSpec extends Specification {

    static final long USER_ID = 1L
    static final long FRIEND_ID = 2L
    static final long THIRD_ID = 3L
    static final long NONEXISTENT_ID = 99L

    @Shared now = LocalDateTime.now()

    FriendConnectionRepository friendConnectionRepository = Mock()
    UserRepository userRepository = Mock()

    @Subject
    FriendConnectionService friendService = new FriendConnectionService(
            friendConnectionRepository, userRepository
    )

    def testUserId = USER_ID
    def testFriendId = FRIEND_ID
    def thirdUserId = THIRD_ID
    def testConnectionId = 1L

    def testUser = new User(
            testUserId,
            "user@example.com",
            "encodedPassword",
            "John",
            "Doe",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def testFriend = new User(
            testFriendId,
            "friend@example.com",
            "encodedPassword",
            "Jane",
            "Smith",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def thirdUser = new User(
            thirdUserId,
            "third@example.com",
            "encodedPassword",
            "Third",
            "User",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def userSentPendingConnection = new FriendConnection(
            testConnectionId,
            testUser,
            testFriend,
            FriendshipStatus.PENDING,
            now,
            now
    )

    def friendSentPendingConnection = new FriendConnection(
            testConnectionId,
            testFriend,
            testUser,
            FriendshipStatus.PENDING,
            now,
            now
    )

    def acceptedConnection = new FriendConnection(
            testConnectionId,
            testUser,
            testFriend,
            FriendshipStatus.ACCEPTED,
            now,
            now
    )

    def rejectedConnection = new FriendConnection(
            testConnectionId,
            testFriend,
            testUser,
            FriendshipStatus.REJECTED,
            now,
            now
    )

    def setup() {
        userRepository.findById(testUserId) >> Optional.of(testUser)
        userRepository.findById(testFriendId) >> Optional.of(testFriend)
        userRepository.findById(thirdUserId) >> Optional.of(thirdUser)
        userRepository.existsById(testUserId) >> true
        userRepository.existsById(testFriendId) >> true
        userRepository.existsById(thirdUserId) >> true
        userRepository.existsById(NONEXISTENT_ID) >> false

        friendConnectionRepository.findAcceptedConnectionsForUser(testUserId) >> [acceptedConnection]
        friendConnectionRepository.findAcceptedConnectionsForUser(testFriendId) >> [acceptedConnection]
        friendConnectionRepository.findAcceptedConnectionsForUser(thirdUserId) >> []

        friendConnectionRepository.findByAddresseeIdAndStatus(testUserId, FriendshipStatus.PENDING) >> [friendSentPendingConnection]
        friendConnectionRepository.findByRequesterIdAndStatus(testUserId, FriendshipStatus.PENDING) >> [userSentPendingConnection]

        friendConnectionRepository.findConnectionBetweenUsers(testUserId, testFriendId) >> Optional.of(acceptedConnection)
        friendConnectionRepository.findConnectionBetweenUsers(testUserId, thirdUserId) >> Optional.empty()
    }


    def "should get friends list successfully"() {
        when: "getting user's friends"
        def result = friendService.getFriends(testUserId)

        then: "accepted friends should be returned"
        result.size() == 1
        with(result[0]) {
            id == testFriendId
            email == testFriend.email
            firstName == testFriend.firstName
            lastName == testFriend.lastName
            friendshipId == testConnectionId
            friendsSince == now
        }
    }

    def "should return empty friends list when user has no friends"() {
        when: "getting friends for user with no friends"
        def result = friendService.getFriends(thirdUserId)

        then: "empty list should be returned"
        result.isEmpty()
    }

    def "should get pending friend requests received by user"() {
        when: "getting pending received requests"
        def result = friendService.getPendingReceivedRequests(testUserId)

        then: "pending requests should be returned"
        result.size() == 1
        with(result[0]) {
            id == testConnectionId
            requesterId == testFriendId
            addresseeId == testUserId
            status == FriendshipStatus.PENDING
        }
    }

    def "should get pending friend requests sent by user"() {
        when: "getting pending sent requests"
        def result = friendService.getPendingSentRequests(testUserId)

        then: "pending sent requests should be returned"
        result.size() == 1
        with(result[0]) {
            id == testConnectionId
            requesterId == testUserId
            addresseeId == testFriendId
            status == FriendshipStatus.PENDING
        }
    }

    def "should throw exception if user doesn't exist when getting requests"() {
        given: "user doesn't exist"
        userRepository.existsById(NONEXISTENT_ID) >> false

        when: "getting pending received requests"
        friendService.getPendingReceivedRequests(NONEXISTENT_ID)

        then: "exception is thrown"
        thrown(NoSuchElementException)
    }


    def "should send friend request successfully"() {
        given: "setup for new connection"
        def request = new FriendRequestDto(thirdUserId)

        friendConnectionRepository.save(_ as FriendConnection) >> { FriendConnection conn ->
            return new FriendConnection(
                    2L,
                    conn.requester,
                    conn.addressee,
                    conn.status,
                    conn.createdAt,
                    conn.updatedAt
            )
        }

        when: "sending a friend request"
        def result = friendService.sendFriendRequest(testUserId, request)

        then: "correct response returned"
        with(result) {
            requesterId == testUserId
            addresseeId == thirdUserId
            status == FriendshipStatus.PENDING
        }
    }

    @Unroll
    def "should throw exception when sending invalid friend request: #scenario"() {
        given: "setup for the test scenario"
        def request = new FriendRequestDto(requesteeId)

        if (requesterId == requesteeId) {
            userRepository.findById(requesterId) >> Optional.of(testUser)
        }

        if (scenario == "connection exists") {
            userRepository.findById(requesterId) >> Optional.of(testUser)
            userRepository.findById(requesteeId) >> Optional.of(testFriend)
            friendConnectionRepository.findConnectionBetweenUsers(requesterId, requesteeId) >>
                    Optional.of(acceptedConnection)
        }

        if (scenario == "requestee doesn't exist") {
            userRepository.findById(requesterId) >> Optional.of(testUser)
            userRepository.findById(requesteeId) >> Optional.empty()
        }

        friendConnectionRepository.save(_ as FriendConnection) >> { FriendConnection conn ->
            return new FriendConnection(
                    123L,
                    conn.requester,
                    conn.addressee,
                    conn.status,
                    conn.createdAt,
                    conn.updatedAt
            )
        }

        when: "sending an invalid friend request"
        friendService.sendFriendRequest(requesterId, request)

        then: "appropriate exception is thrown"
        thrown(expectedException)

        where:
        scenario                  | requesterId | requesteeId    | expectedException
        "request to self"         | USER_ID     | USER_ID        | IllegalArgumentException
        "connection exists"       | USER_ID     | FRIEND_ID      | IllegalStateException
        "requestee doesn't exist" | USER_ID     | NONEXISTENT_ID | NoSuchElementException
    }

    def "should accept friend request successfully"() {
        given: "pending friend request exists"
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(friendSentPendingConnection)

        and: "saving updates the status"
        friendConnectionRepository.save(_ as FriendConnection) >> { FriendConnection conn ->
            return new FriendConnection(
                    testConnectionId,
                    conn.requester,
                    conn.addressee,
                    FriendshipStatus.ACCEPTED,
                    conn.createdAt,
                    conn.updatedAt
            )
        }

        when: "accepting the friend request"
        def result = friendService.acceptFriendRequest(testUserId, testConnectionId)

        then: "response contains updated status"
        result.status == FriendshipStatus.ACCEPTED
    }

    def "should reject friend request successfully"() {
        given: "pending friend request exists"
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(friendSentPendingConnection)

        and: "saving updates the status"
        friendConnectionRepository.save(_ as FriendConnection) >> { FriendConnection conn ->
            return new FriendConnection(
                    testConnectionId,
                    conn.requester,
                    conn.addressee,
                    FriendshipStatus.REJECTED,
                    conn.createdAt,
                    conn.updatedAt
            )
        }

        when: "rejecting the friend request"
        def result = friendService.rejectFriendRequest(testUserId, testConnectionId)

        then: "response contains updated status"
        result.status == FriendshipStatus.REJECTED
    }

    def "should throw exception when request not sent to user"() {
        given: "request not sent to the user"
        userRepository.existsById(USER_ID) >> true
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(userSentPendingConnection)

        when: "accepting a request"
        friendService.acceptFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalArgumentException)
    }

    def "should throw exception when request not in pending state"() {
        given: "request not in pending state"
        userRepository.existsById(USER_ID) >> true
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(rejectedConnection)

        when: "accepting a request"
        friendService.acceptFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalStateException)
    }

    def "should throw exception when rejecting request not sent to user"() {
        given: "request not sent to the user"
        userRepository.existsById(USER_ID) >> true
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(userSentPendingConnection)

        when: "rejecting a request"
        friendService.rejectFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalArgumentException)
    }

    def "should throw exception when rejecting request not in pending state"() {
        given: "request sent to the user but not in pending state"
        userRepository.existsById(USER_ID) >> true


        def nonPendingConnection = new FriendConnection(
                testConnectionId,
                testFriend,
                testUser,
                FriendshipStatus.ACCEPTED,
                now,
                now
        )

        friendConnectionRepository.findById(testConnectionId) >> Optional.of(nonPendingConnection)

        when: "rejecting a request"
        friendService.rejectFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalStateException)
    }

    def "should cancel friend request successfully"() {
        given: "user sent a pending request"
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(userSentPendingConnection)

        when: "canceling the friend request"
        friendService.cancelFriendRequest(testUserId, testConnectionId)

        then: "the request should be deleted"
        1 * friendConnectionRepository.delete(userSentPendingConnection)
    }

    def "should throw exception when canceling request not sent by user"() {
        given: "request not sent by the user"
        userRepository.existsById(USER_ID) >> true
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(friendSentPendingConnection)

        when: "canceling a request"
        friendService.cancelFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalArgumentException)
    }

    def "should throw exception when canceling request not in pending state"() {
        given: "request not in pending state"
        userRepository.existsById(USER_ID) >> true
        friendConnectionRepository.findById(testConnectionId) >> Optional.of(acceptedConnection)

        when: "canceling a request"
        friendService.cancelFriendRequest(USER_ID, testConnectionId)

        then: "exception is thrown"
        thrown(IllegalStateException)
    }

    def "should remove friend successfully"() {
        given: "connection exists and is accepted"
        userRepository.existsById(USER_ID) >> true
        userRepository.existsById(FRIEND_ID) >> true
        friendConnectionRepository.findConnectionBetweenUsers(testUserId, testFriendId) >> Optional.of(acceptedConnection)

        when: "removing a friend"
        friendService.removeFriend(testUserId, testFriendId)

        then: "the connection should be deleted"
        1 * friendConnectionRepository.delete(acceptedConnection)
    }

    def "should throw exception when removing non-existent friendship"() {
        given: "no connection exists"
        userRepository.existsById(USER_ID) >> true
        userRepository.existsById(THIRD_ID) >> true
        friendConnectionRepository.findConnectionBetweenUsers(USER_ID, THIRD_ID) >> Optional.empty()

        when: "removing a non-existent friendship"
        friendService.removeFriend(USER_ID, THIRD_ID)

        then: "exception is thrown"
        thrown(IllegalStateException)
    }

    def "should throw exception when removing non-accepted connection"() {
        given: "user repository returns expected values"
        userRepository.existsById(testUserId) >> true
        userRepository.existsById(testFriendId) >> true

        and: "a pending connection is returned (not accepted)"
        def pendingConnection = new FriendConnection(
                1L,
                testUser,
                testFriend,
                FriendshipStatus.PENDING,
                now,
                now
        )

        friendConnectionRepository = Mock()
        friendConnectionRepository.findConnectionBetweenUsers(testUserId, testFriendId) >> Optional.of(pendingConnection)

        friendService = new FriendConnectionService(friendConnectionRepository, userRepository)

        when: "removing a non-accepted connection"
        friendService.removeFriend(testUserId, testFriendId)

        then: "an IllegalStateException should be thrown"
        def exception = thrown(IllegalStateException)
        exception.message == "These users are not friends"
    }


    def "should search users successfully with valid query"() {
        given: "search query and users exist"
        def query = "John"
        userRepository.searchByTerm(query.toLowerCase()) >> [testUser]

        when: "searching for users"
        def result = friendService.searchUsers(query)

        then: "matching users should be returned"
        result.size() == 1
        with(result[0]) {
            id == testUserId
            email == testUser.email
            firstName == testUser.firstName
            lastName == testUser.lastName
        }
    }

    def "should return empty list for short search queries"() {
        when: "searching with short query"
        def result = friendService.searchUsers("J")

        then: "empty list should be returned"
        result.isEmpty()
    }

    def "should return empty list when no users match search query"() {
        given: "search query with no matches"
        def query = "NonExistent"
        userRepository.searchByTerm(query.toLowerCase()) >> []

        when: "searching for users"
        def result = friendService.searchUsers(query)

        then: "empty list should be returned"
        result.isEmpty()
    }
}