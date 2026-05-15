package com.athlosconnect.user_service.repository

import com.athlosconnect.user_service.model.FriendConnection
import com.athlosconnect.user_service.model.FriendshipStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.*

@Repository
interface FriendConnectionRepository : JpaRepository<FriendConnection, Long> {

    fun findByRequesterIdAndStatus(requesterId: Long, status: FriendshipStatus): List<FriendConnection>

    fun findByAddresseeIdAndStatus(addresseeId: Long, status: FriendshipStatus): List<FriendConnection>

    fun findByRequesterIdAndAddresseeId(requesterId: Long, addresseeId: Long): Optional<FriendConnection>

    @Query("SELECT fc FROM FriendConnection fc WHERE " +
            "(fc.requester.id = :userId AND fc.addressee.id = :friendId) OR " +
            "(fc.requester.id = :friendId AND fc.addressee.id = :userId)")
    fun findConnectionBetweenUsers(userId: Long, friendId: Long): Optional<FriendConnection>

    @Query("SELECT fc FROM FriendConnection fc WHERE " +
            "((fc.requester.id = :userId) OR (fc.addressee.id = :userId)) " +
            "AND fc.status = 'ACCEPTED'")
    fun findAcceptedConnectionsForUser(userId: Long): List<FriendConnection>

}