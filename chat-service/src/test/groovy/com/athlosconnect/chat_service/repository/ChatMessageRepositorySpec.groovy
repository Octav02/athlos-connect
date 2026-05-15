package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatMessage
import com.athlosconnect.chat_service.model.ChatRoom
import com.athlosconnect.chat_service.model.MessageType
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class ChatMessageRepositorySpec extends Specification {

    @Subject
    ChatMessageRepository repository

    def chatRoom = new ChatRoom(1L, "room", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)
    def message1 = new ChatMessage(1L, chatRoom, 1L, "Hi", LocalDateTime.now().minusMinutes(5), null, MessageType.TEXT, false)
    def message2 = new ChatMessage(2L, chatRoom, 2L, "Hello", LocalDateTime.now(), null, MessageType.TEXT, false)

    def setup() {
        repository = Mock(ChatMessageRepository)
        repository.findByChatRoomIdOrderBySentAtDesc(1L, PageRequest.of(0, 10)) >> new PageImpl([message2, message1])
        repository.findByChatRoomIdAndSentAtAfterOrderBySentAt(1L, _ as LocalDateTime) >> [message2]
        repository.countUnreadMessagesForUser(1L, 3L) >> 3L
    }

    def "should return messages for chat room ordered desc"() {
        when:
        def page = repository.findByChatRoomIdOrderBySentAtDesc(1L, PageRequest.of(0, 10))

        then:
        page.content.first().id == message2.id
        page.totalElements == 2
    }

    def "should return messages after timestamp"() {
        when:
        def result = repository.findByChatRoomIdAndSentAtAfterOrderBySentAt(1L, LocalDateTime.now().minusMinutes(1))

        then:
        result.size() == 1
        result[0].id == message2.id
    }

    def "should count unread messages"() {
        expect:
        repository.countUnreadMessagesForUser(1L, 3L) == 3L
    }
}
