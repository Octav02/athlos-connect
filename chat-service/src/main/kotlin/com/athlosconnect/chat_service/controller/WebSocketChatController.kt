package com.athlosconnect.chat_service.controller

import com.athlosconnect.chat_service.client.UserClient
import com.athlosconnect.chat_service.dto.ChatMessageDto
import com.athlosconnect.chat_service.dto.SendMessageRequest
import com.athlosconnect.chat_service.service.ChatService
import com.athlosconnect.chat_service.service.WebSocketService
import org.springframework.messaging.handler.annotation.DestinationVariable
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessageHeaderAccessor
import org.springframework.stereotype.Controller

@Controller
class WebSocketChatController(
    private val chatService: ChatService,
    private val userClient: UserClient,
    private val webSocketService: WebSocketService
) {
    @MessageMapping("/chat.sendMessage")
    fun sendMessage(
        @Payload messageRequest: SendMessageRequest,
        headerAccessor: SimpMessageHeaderAccessor
    ) {
        val userId = headerAccessor.sessionAttributes?.get("USER_ID") as? Long
            ?: throw IllegalStateException("User ID not found in WebSocket session")
        
        val message = chatService.sendMessage(userId, messageRequest)
        
        webSocketService.sendMessageToRoom(messageRequest.chatRoomId, message)
    }
    
    @MessageMapping("/chat.typing.{roomId}")
    fun typingNotification(
        @DestinationVariable roomId: Long,
        @Payload isTyping: Boolean,
        headerAccessor: SimpMessageHeaderAccessor
    ) {
        val userId = headerAccessor.sessionAttributes?.get("USER_ID") as? Long
            ?: throw IllegalStateException("User ID not found in WebSocket session")
        
        webSocketService.notifyTypingStatus(roomId, userId, isTyping)
    }
    
    @MessageMapping("/chat.join.{roomId}")
    fun joinChatRoom(
        @DestinationVariable roomId: Long,
        headerAccessor: SimpMessageHeaderAccessor
    ) {
        val userId = headerAccessor.sessionAttributes?.get("USER_ID") as? Long
            ?: throw IllegalStateException("User ID not found in WebSocket session")
        
        chatService.updateLastReadTimestamp(roomId, userId)
        
        headerAccessor.sessionAttributes?.put("ROOM_ID", roomId)

        val user     = userClient.getById(userId)
        val fullName = "${user.firstName} ${user.lastName}"
        
//        val joinNotification = ChatMessageDto(
//            chatRoomId = roomId,
//            senderId = 0,
//            content = "User $fullName joined the chat",
//            senderName = "System"
//        )
//
//        webSocketService.sendMessageToRoom(roomId, joinNotification)
    }
}