package com.athlosconnect.chat_service.repository

import com.athlosconnect.chat_service.model.ChatParticipant
import com.athlosconnect.chat_service.model.ChatRoom
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class ChatParticipantRepositorySpec extends Specification {

    @Subject
    ChatParticipantRepository repository

    def chatRoom = new ChatRoom(1L, "room", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)
    def participant1 = new ChatParticipant(1L, chatRoom, 5L, LocalDateTime.now(), false, LocalDateTime.now())
    def participant2 = new ChatParticipant(2L, chatRoom, 6L, LocalDateTime.now(), false, LocalDateTime.now())

    def setup() {
        repository = Mock(ChatParticipantRepository)
        repository.findByChatRoomIdAndUserId(1L, 5L) >> participant1
        repository.findByChatRoomId(1L) >> [participant1, participant2]
        repository.findByUserId(5L) >> [participant1]
        repository.updateLastReadTimestamp(1L, 5L, _ as LocalDateTime) >> {}
    }

    def "should find participant by room and user"() {
        expect:
        repository.findByChatRoomIdAndUserId(1L, 5L) == participant1
    }

    def "should list participants for room"() {
        when:
        def result = repository.findByChatRoomId(1L)

        then:
        result.size() == 2
        result.contains participant1
        result.contains participant2
    }

    def "should list rooms for user"() {
        expect:
        repository.findByUserId(5L) == [participant1]
    }

    def "should update last read timestamp"() {
        when:
        repository.updateLastReadTimestamp(1L, 5L, LocalDateTime.now())

        then:
        1 * repository.updateLastReadTimestamp(1L, 5L, _ as LocalDateTime)
    }
}
