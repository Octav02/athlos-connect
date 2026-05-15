package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.dto.ChatMessageDto
import org.springframework.messaging.simp.SimpMessagingTemplate
import spock.lang.Specification
import spock.lang.Subject

class WebSocketServiceSpec extends Specification {

    SimpMessagingTemplate messagingTemplate = Mock()

    @Subject
    WebSocketService service = new WebSocketService(messagingTemplate)

    def "sendMessageToRoom uses correct destination"() {
        given:
        def message = new ChatMessageDto(null, 1L, 2L, "hi", java.time.LocalDateTime.now(), null, com.athlosconnect.chat_service.model.MessageType.TEXT, null, false)

        when:
        service.sendMessageToRoom(1L, message)

        then:
        1 * messagingTemplate.convertAndSend("/topic/chat.room.1", message)
    }

    def "sendMessageToUser uses correct destination"() {
        when:
        service.sendMessageToUser(5L, "payload")

        then:
        1 * messagingTemplate.convertAndSendToUser("5", "/queue/messages", "payload")
    }

    def "notifyChatRoomUpdated sends notification to each user"() {
        when:
        service.notifyChatRoomUpdated(3L, [1L,2L])

        then:
        1 * messagingTemplate.convertAndSendToUser("1", "/queue/messages", { Map m -> m.chatRoomId == 3L })
        1 * messagingTemplate.convertAndSendToUser("2", "/queue/messages", { Map m -> m.chatRoomId == 3L })
    }

    def "notifyTypingStatus sends typing event"() {
        when:
        service.notifyTypingStatus(7L, 2L, true)

        then:
        1 * messagingTemplate.convertAndSend("/topic/chat.room.7.typing", { Map m ->
            m.userId == 2L && m.isTyping == true && m.chatRoomId == 7L
        })
    }
}
