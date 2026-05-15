package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatParticipant
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface ChatParticipantRepository : JpaRepository<ChatParticipant, Long> {
    
    fun findByChatRoomIdAndUserId(chatRoomId: Long, userId: Long): ChatParticipant?
    
    fun findByChatRoomId(chatRoomId: Long): List<ChatParticipant>
    
    fun findByUserId(userId: Long): List<ChatParticipant>
    
    @Modifying
    @Query("""
        UPDATE ChatParticipant cp
        SET cp.lastReadTimestamp = :timestamp
        WHERE cp.chatRoom.id = :chatRoomId
          AND cp.userId = :userId
    """)
    fun updateLastReadTimestamp(
        @Param("chatRoomId") chatRoomId: Long,
        @Param("userId")    userId: Long,
        @Param("timestamp") timestamp: LocalDateTime
    )
}