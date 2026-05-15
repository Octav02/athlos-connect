package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatMessage
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface ChatMessageRepository : JpaRepository<ChatMessage, Long> {
    
    fun findByChatRoomIdOrderBySentAtDesc(chatRoomId: Long, pageable: Pageable): Page<ChatMessage>
    
    fun findByChatRoomIdAndSentAtAfterOrderBySentAt(
        chatRoomId: Long, 
        timestamp: LocalDateTime
    ): List<ChatMessage>
    
    @Query("""
        SELECT COUNT(cm) FROM ChatMessage cm
        JOIN cm.chatRoom.participants cp
        WHERE cm.chatRoom.id = :chatRoomId
        AND cp.userId = :userId
        AND cm.sentAt > cp.lastReadTimestamp
        AND cm.senderId != :userId
    """)
    fun countUnreadMessagesForUser(
        @Param("chatRoomId") chatRoomId: Long,
        @Param("userId") userId: Long
    ): Long
}