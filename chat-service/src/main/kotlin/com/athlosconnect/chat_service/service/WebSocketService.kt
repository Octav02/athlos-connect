package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.dto.ChatMessageDto
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service

@Service
class WebSocketService(
    private val messagingTemplate: SimpMessagingTemplate
) {
    fun sendMessageToRoom(chatRoomId: Long, message: ChatMessageDto) {
        messagingTemplate.convertAndSend("/topic/chat.room.$chatRoomId", message)
    }
    
    fun sendMessageToUser(userId: Long, message: Any) {
        messagingTemplate.convertAndSendToUser(
            userId.toString(),
            "/queue/messages",
            message
        )
    }
    
    fun notifyChatRoomUpdated(chatRoomId: Long, userIds: List<Long>) {
        val notification = mapOf(
            "type" to "CHAT_ROOM_UPDATED",
            "chatRoomId" to chatRoomId,
            "timestamp" to System.currentTimeMillis()
        )
        
        userIds.forEach { userId ->
            sendMessageToUser(userId, notification)
        }
    }
    
    fun notifyTypingStatus(chatRoomId: Long, userId: Long, isTyping: Boolean) {
        val notification = mapOf(
            "type" to "TYPING_STATUS",
            "chatRoomId" to chatRoomId,
            "userId" to userId,
            "isTyping" to isTyping,
            "timestamp" to System.currentTimeMillis()
        )
        
        messagingTemplate.convertAndSend("/topic/chat.room.$chatRoomId.typing", notification)
    }
}