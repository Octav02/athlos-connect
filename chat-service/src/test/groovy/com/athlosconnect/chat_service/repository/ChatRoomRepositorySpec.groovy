package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatRoom
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class ChatRoomRepositorySpec extends Specification {

    @Subject
    ChatRoomRepository repository

    def chatRoom1 = new ChatRoom(1L, "first", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)
    def chatRoom2 = new ChatRoom(2L, "second", true, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)

    def setup() {
        repository = Mock(ChatRoomRepository)
        repository.findByParticipantId(10L) >> [chatRoom1, chatRoom2]
        repository.findByParticipantIdWithAllData(10L) >> [chatRoom1]
        repository.findDirectChatBetweenUsers(1L, 2L) >> chatRoom1
        repository.findDirectChatBetweenUsers(3L, 4L) >> null
        repository.countUnreadMessagesForUser(1L, 10L) >> 5L
    }

    def "should find rooms by participant"() {
        when:
        def rooms = repository.findByParticipantId(10L)

        then:
        rooms.size() == 2
        rooms[0].id == chatRoom1.id
        rooms[1].id == chatRoom2.id
    }

    def "should find rooms with full data"() {
        expect:
        repository.findByParticipantIdWithAllData(10L) == [chatRoom1]
    }

    def "should find direct chat or return null"() {
        expect:
        repository.findDirectChatBetweenUsers(1L, 2L) == chatRoom1
        repository.findDirectChatBetweenUsers(3L, 4L) == null
    }

    def "should count unread messages"() {
        expect:
        repository.countUnreadMessagesForUser(1L, 10L) == 5L
    }
}
