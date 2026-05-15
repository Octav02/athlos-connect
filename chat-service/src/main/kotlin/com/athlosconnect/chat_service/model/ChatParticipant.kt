package com.athlosconnect.chat_service.model

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "chat_participants", 
       uniqueConstraints = [UniqueConstraint(columnNames = ["chat_room_id", "user_id"])])
data class ChatParticipant(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_room_id", nullable = false)
    val chatRoom: ChatRoom,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val joinedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(nullable = false)
    val isAdmin: Boolean = false,
    
    @Column(nullable = false)
    val lastReadTimestamp: LocalDateTime = LocalDateTime.now()
)