package com.athlosconnect.chat_service.model

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "chat_messages")
data class ChatMessage(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_room_id", nullable = false)
    val chatRoom: ChatRoom,

    @Column(name = "sender_id", nullable = false)
    val senderId: Long,

    @Column(nullable = false, columnDefinition = "TEXT")
    val content: String,

    @Column(nullable = false)
    val sentAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = true)
    val attachmentUrl: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val messageType: MessageType = MessageType.TEXT,

    @Column(nullable = false)
    val isRead: Boolean = false
)

enum class MessageType {
    TEXT,
    IMAGE,
    FILE,
    SYSTEM
}