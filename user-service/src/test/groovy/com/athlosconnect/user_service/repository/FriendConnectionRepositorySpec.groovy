package com.athlosconnect.user_service.repository

import com.athlosconnect.user_service.model.FriendConnection
import com.athlosconnect.user_service.model.FriendshipStatus
import com.athlosconnect.user_service.model.User
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime


class FriendConnectionRepositorySpec extends Specification {

    @Subject
    FriendConnectionRepository repository

    def now = LocalDateTime.now()

    def user1 = new User(
            1L,
            "user1@example.com",
            "encodedPassword",
            "User",
            "One",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def user2 = new User(
            2L,
            "user2@example.com",
            "encodedPassword",
            "User",
            "Two",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def user3 = new User(
            3L,
            "user3@example.com",
            "encodedPassword",
            "User",
            "Three",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def pendingConnection1To2 = new FriendConnection(
            1L,
            user1,
            user2,
            FriendshipStatus.PENDING,
            now,
            now
    )

    def pendingConnection2To3 = new FriendConnection(
            2L,
            user2,
            user3,
            FriendshipStatus.PENDING,
            now,
            now
    )

    def acceptedConnection1To3 = new FriendConnection(
            3L,
            user1,
            user3,
            FriendshipStatus.ACCEPTED,
            now,
            now
    )

    def acceptedConnection3To1 = new FriendConnection(
            4L,
            user3,
            user1,
            FriendshipStatus.ACCEPTED,
            now,
            now
    )

    def rejectedConnection = new FriendConnection(
            5L,
            user2,
            user1,
            FriendshipStatus.REJECTED,
            now,
            now
    )

    def setup() {
        repository = Mock(FriendConnectionRepository)

        repository.findByRequesterIdAndStatus(user1.id, FriendshipStatus.PENDING) >> [pendingConnection1To2]
        repository.findByRequesterIdAndStatus(user1.id, FriendshipStatus.ACCEPTED) >> [acceptedConnection1To3]
        repository.findByRequesterIdAndStatus(user1.id, FriendshipStatus.REJECTED) >> []

        repository.findByAddresseeIdAndStatus(user2.id, FriendshipStatus.PENDING) >> [pendingConnection1To2]
        repository.findByAddresseeIdAndStatus(user1.id, FriendshipStatus.REJECTED) >> [rejectedConnection]

        repository.findByRequesterIdAndAddresseeId(user1.id, user2.id) >> Optional.of(pendingConnection1To2)
        repository.findByRequesterIdAndAddresseeId(user1.id, user3.id) >> Optional.of(acceptedConnection1To3)
        repository.findByRequesterIdAndAddresseeId(user2.id, user1.id) >> Optional.empty()

        repository.findConnectionBetweenUsers(user1.id, user2.id) >> Optional.of(pendingConnection1To2)
        repository.findConnectionBetweenUsers(user2.id, user1.id) >> Optional.of(pendingConnection1To2)
        repository.findConnectionBetweenUsers(user2.id, user3.id) >> Optional.of(pendingConnection2To3)
        repository.findConnectionBetweenUsers(user1.id, user3.id) >> Optional.of(acceptedConnection1To3)
        repository.findConnectionBetweenUsers(user3.id, user1.id) >> Optional.of(acceptedConnection1To3)
        repository.findConnectionBetweenUsers(42L, 99L) >> Optional.empty()

        repository.findAcceptedConnectionsForUser(user1.id) >> [acceptedConnection1To3, acceptedConnection3To1]
        repository.findAcceptedConnectionsForUser(user2.id) >> []
    }

    def "should find pending requests sent by a user"() {
        when: "finding pending requests sent by user1"
        def result = repository.findByRequesterIdAndStatus(user1.id, FriendshipStatus.PENDING)

        then: "the correct pending connections should be returned"
        result.size() == 1
        with(result[0]) {
            id == pendingConnection1To2.id
            requester.id == user1.id
            addressee.id == user2.id
            status == FriendshipStatus.PENDING
        }
    }

    def "should return empty list when user has no requests with specific status"() {
        when: "finding rejected requests sent by user1"
        def result = repository.findByRequesterIdAndStatus(user1.id, FriendshipStatus.REJECTED)

        then: "an empty list should be returned"
        result.isEmpty()
    }

    def "should find pending requests received by a user"() {
        when: "finding pending requests received by user2"
        def result = repository.findByAddresseeIdAndStatus(user2.id, FriendshipStatus.PENDING)

        then: "the correct pending connections should be returned"
        result.size() == 1
        with(result[0]) {
            requester.id == user1.id
            addressee.id == user2.id
            status == FriendshipStatus.PENDING
        }
    }

    def "should find rejected requests received by a user"() {
        when: "finding rejected requests received by user1"
        def result = repository.findByAddresseeIdAndStatus(user1.id, FriendshipStatus.REJECTED)

        then: "the correct rejected connections should be returned"
        result.size() == 1
        with(result[0]) {
            requester.id == user2.id
            addressee.id == user1.id
            status == FriendshipStatus.REJECTED
        }
    }

    def "should find direct connection between requester and addressee"() {
        when: "finding direct connection from user1 to user2"
        def result = repository.findByRequesterIdAndAddresseeId(user1.id, user2.id)

        then: "the correct connection should be returned"
        result.isPresent()
        with(result.get()) {
            requester.id == user1.id
            addressee.id == user2.id
        }
    }

    def "should return empty when direct connection doesn't exist"() {
        when: "finding non-existent direct connection"
        def result = repository.findByRequesterIdAndAddresseeId(user2.id, user1.id)

        then: "empty optional should be returned"
        !result.isPresent()
    }

    def "should find connection between users in either direction"() {
        expect: "connections can be found in either direction"
        verifyConnectionBetweenUsers(user1.id, user2.id, pendingConnection1To2)
        verifyConnectionBetweenUsers(user2.id, user1.id, pendingConnection1To2)
        verifyConnectionBetweenUsers(user2.id, user3.id, pendingConnection2To3)
        verifyConnectionBetweenUsers(user1.id, user3.id, acceptedConnection1To3)
    }

    def "should return empty when no connection exists between users"() {
        when: "finding connection between non-connected users"
        def result = repository.findConnectionBetweenUsers(42L, 99L)

        then: "empty optional should be returned"
        !result.isPresent()
    }

    def "should find all accepted connections for a user"() {
        when: "finding accepted connections for user1"
        def result = repository.findAcceptedConnectionsForUser(user1.id)

        then: "all accepted connections should be returned"
        result.size() == 2
        result.every { it.status == FriendshipStatus.ACCEPTED }
        result.any { it.requester.id == user1.id && it.addressee.id == user3.id }
        result.any { it.requester.id == user3.id && it.addressee.id == user1.id }
    }

    def "should return empty list when user has no accepted connections"() {
        when: "finding accepted connections for user with none"
        def result = repository.findAcceptedConnectionsForUser(user2.id)

        then: "empty list should be returned"
        result.isEmpty()
    }

    private void verifyConnectionBetweenUsers(Long userId1, Long userId2, FriendConnection expectedConnection) {
        def result = repository.findConnectionBetweenUsers(userId1, userId2)
        assert result.isPresent()
        assert result.get().id == expectedConnection.id

        def conn = result.get()
        assert (conn.requester.id == expectedConnection.requester.id && conn.addressee.id == expectedConnection.addressee.id) ||
                (conn.requester.id == expectedConnection.addressee.id && conn.addressee.id == expectedConnection.requester.id)
    }
}