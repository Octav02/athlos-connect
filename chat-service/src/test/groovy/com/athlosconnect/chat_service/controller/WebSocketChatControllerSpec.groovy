package com.athlosconnect.chat_service.controller

import com.athlosconnect.chat_service.client.UserClient
import com.athlosconnect.chat_service.dto.ChatMessageDto
import com.athlosconnect.chat_service.dto.SendMessageRequest
import com.athlosconnect.chat_service.service.ChatService
import com.athlosconnect.chat_service.service.WebSocketService
import org.springframework.messaging.simp.SimpMessageHeaderAccessor
import spock.lang.Specification
import spock.lang.Subject

class WebSocketChatControllerSpec extends Specification {

    ChatService chatService = Mock()
    UserClient userClient = Mock()
    WebSocketService webSocketService = Mock()

    @Subject
    WebSocketChatController controller = new WebSocketChatController(chatService, userClient, webSocketService)

    def headerAccessor(Map attrs = ["USER_ID":1L]) {
        def ha = SimpMessageHeaderAccessor.create()
        ha.setSessionAttributes(new java.util.concurrent.ConcurrentHashMap(attrs))
        return ha
    }

    def "sendMessage sends via websocket"() {
        given:
        def request = new SendMessageRequest(2L, "hi", com.athlosconnect.chat_service.model.MessageType.TEXT, null)
        def msg = new ChatMessageDto(1L, 2L, 1L, "hi", java.time.LocalDateTime.now(), null, com.athlosconnect.chat_service.model.MessageType.TEXT, null, false)
        chatService.sendMessage(1L, request) >> msg

        when:
        controller.sendMessage(request, headerAccessor())

        then:
        1 * webSocketService.sendMessageToRoom(2L, msg)
    }

    def "typingNotification forwards to service"() {
        when:
        controller.typingNotification(3L, true, headerAccessor())

        then:
        1 * webSocketService.notifyTypingStatus(3L, 1L, true)
    }

    def "joinChatRoom updates read timestamp and notifies room"() {
        given:
        userClient.getById(1L) >> new com.athlosconnect.chat_service.client.UserResponse(1L, "a@b.com", "A","B", null, java.time.LocalDateTime.now())

        when:
        controller.joinChatRoom(5L, headerAccessor())

        then:
        1 * chatService.updateLastReadTimestamp(5L, 1L)
        1 * webSocketService.sendMessageToRoom(5L, _ as ChatMessageDto)
    }
}
