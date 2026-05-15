package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.client.UserClient
import com.athlosconnect.chat_service.dto.*
import com.athlosconnect.chat_service.client.UserResponse
import com.athlosconnect.chat_service.model.*
import com.athlosconnect.chat_service.repository.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class ChatServiceSpec extends Specification {

    ChatRoomRepository chatRoomRepository = Mock()
    ChatMessageRepository chatMessageRepository = Mock()
    ChatParticipantRepository chatParticipantRepository = Mock()
    ChatEventPublisher chatEventPublisher = Mock()
    UserClient userClient = Mock()

    @Subject
    ChatService chatService

    def setup() {
        chatService = new ChatService(
                chatRoomRepository,
                chatMessageRepository,
                chatParticipantRepository,
                chatEventPublisher,
                userClient
        )
    }

    def "should create direct chat successfully when users exist"() {
        given: "valid user IDs and request"
        def userId = 1L
        def otherUserId = 2L
        def request = new CreateDirectChatRequest(otherUserId)
        def userDto = new UserResponse(otherUserId, "john@test.com", "John", "Doe", null, LocalDateTime.now())
        def chatRoom = new ChatRoom(100L, "Direct Chat", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)

        and: "no existing direct chat"
        chatRoomRepository.findDirectChatBetweenUsers(userId, otherUserId) >> null

        and: "other user exists"
        userClient.getById(otherUserId) >> userDto

        and: "chat room is saved successfully"
        chatRoomRepository.save(_) >> chatRoom
        chatRoomRepository.findById(100L) >> Optional.of(chatRoom)
        chatParticipantRepository.saveAll(_) >> { participants -> participants }

        when: "creating direct chat"
        def result = chatService.createDirectChat(userId, request)

        then: "result should contain correct chat room details"
        result.id == 100L
        result.name == "Direct Chat"
        !result.isGroupChat
    }

    def "should return existing direct chat when one already exists"() {
        given: "existing direct chat between users"
        def userId = 1L
        def otherUserId = 2L
        def request = new CreateDirectChatRequest(otherUserId)
        def existingChatRoom = new ChatRoom(200L, "Direct Chat", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)

        and: "existing chat is found"
        chatRoomRepository.findDirectChatBetweenUsers(userId, otherUserId) >> existingChatRoom

        when: "attempting to create direct chat"
        def result = chatService.createDirectChat(userId, request)

        then: "existing chat room should be returned"
        result.id == 200L
        result.name == "Direct Chat"
    }

    def "should send message and publish event successfully"() {
        given: "valid send message request"
        def userId = 1L
        def chatRoomId = 100L
        def content = "Hello, World!"
        def request = new SendMessageRequest(chatRoomId, content, MessageType.TEXT, null)
        def chatRoom = new ChatRoom(chatRoomId, "Room", false, LocalDateTime.now(), LocalDateTime.now(), [] as Set, [] as List)
        def savedMessage = new ChatMessage(500L, chatRoom, userId, content, LocalDateTime.now(), null, MessageType.TEXT, false)
        def participantIds = [userId, 2L, 3L]

        and: "user is participant in chat room"
        chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId) >>
                new ChatParticipant(0L, chatRoom, userId, LocalDateTime.now(), false, LocalDateTime.now())

        and: "chat room reference and participants exist"
        chatRoomRepository.getReferenceById(chatRoomId) >> chatRoom
        chatParticipantRepository.findByChatRoomId(chatRoomId) >> participantIds.collect {
            new ChatParticipant(0L, chatRoom, it, LocalDateTime.now(), false, LocalDateTime.now())
        }

        and: "message is saved successfully"
        chatMessageRepository.save(_) >> savedMessage
        chatParticipantRepository.updateLastReadTimestamp(_, _, _) >> {}

        and: "user client returns user data"
        userClient.getById(userId) >> new UserResponse(userId, "alice@test.com", "Alice", "Smith", null, LocalDateTime.now())

        when: "sending message"
        def result = chatService.sendMessage(userId, request)

        then: "result should contain message details"
        result.id == 500L
        result.content == content
        result.senderId == userId
    }

    def "should throw exception when user is not participant while sending message"() {
        given: "send message request from non-participant"
        def userId = 1L
        def chatRoomId = 100L
        def request = new SendMessageRequest(chatRoomId, "Hello", MessageType.TEXT, null)

        and: "user is not a participant"
        chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId) >> null

        when: "sending message"
        chatService.sendMessage(userId, request)

        then: "IllegalAccessException should be thrown"
        thrown(IllegalAccessException)

    }
}