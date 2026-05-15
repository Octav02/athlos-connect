package com.athlosconnect.chat_service.controller

import com.athlosconnect.chat_service.dto.ChatMessageDto
import com.athlosconnect.chat_service.dto.ChatRoomDto
import com.athlosconnect.chat_service.dto.SendMessageRequest
import com.athlosconnect.chat_service.service.ChatService
import org.springframework.http.HttpStatus
import spock.lang.Specification
import spock.lang.Subject

class ChatControllerSpec extends Specification {

    ChatService chatService = Mock()

    @Subject
    ChatController controller = new ChatController(chatService)

    def "sendMessage delegates to service"() {
        given:
        def dto = new ChatMessageDto(5L, 2L, 1L, "hi", java.time.LocalDateTime.now(), null, com.athlosconnect.chat_service.model.MessageType.TEXT, null, false)
        chatService.sendMessage(1L, _ as SendMessageRequest) >> dto

        when:
        def response = controller.sendMessage(1L, 2L, new SendMessageRequest(2L, "hi", com.athlosconnect.chat_service.model.MessageType.TEXT, null))

        then:
        response.statusCode == HttpStatus.CREATED
        response.body.id == 5L
    }
}
