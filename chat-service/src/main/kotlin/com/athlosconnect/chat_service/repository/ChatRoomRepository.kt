package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatRoom
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ChatRoomRepository : JpaRepository<ChatRoom, Long> {
    
    @Query("SELECT DISTINCT cr FROM ChatRoom cr JOIN cr.participants cp WHERE cp.userId = :userId")
    fun findByParticipantId(@Param("userId") userId: Long): List<ChatRoom>

    @EntityGraph(attributePaths = ["messages", "participants"])
    @Query(
        """
    SELECT DISTINCT cr
    FROM   ChatRoom cr
    JOIN   cr.participants p
    WHERE  p.userId = :userId
        """
    )
    fun findByParticipantIdWithAllData(@Param("userId") userId: Long): List<ChatRoom>
    
    @Query("""
        SELECT cr FROM ChatRoom cr 
        WHERE cr.isGroupChat = false 
        AND cr.id IN (
            SELECT cp1.chatRoom.id FROM ChatParticipant cp1 
            WHERE cp1.userId = :firstUserId 
            AND cp1.chatRoom.id IN (
                SELECT cp2.chatRoom.id FROM ChatParticipant cp2 
                WHERE cp2.userId = :secondUserId
            )
        )
    """)
    fun findDirectChatBetweenUsers(
        @Param("firstUserId") firstUserId: Long, 
        @Param("secondUserId") secondUserId: Long
    ): ChatRoom?

    @Query(
        """
  SELECT COUNT(cm) FROM ChatMessage cm
  JOIN cm.chatRoom.participants cp
  WHERE cm.chatRoom.id = :chatRoomId
    AND cp.userId = :userId
    AND cm.sentAt > cp.lastReadTimestamp
    AND cm.senderId != :userId
"""
    )
    fun countUnreadMessagesForUser(
        @Param("chatRoomId") chatRoomId: Long,
        @Param("userId") userId: Long
    ): Long

}