package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.client.UserClient
import com.athlosconnect.chat_service.dto.*
import com.athlosconnect.chat_service.model.ChatMessage
import com.athlosconnect.chat_service.model.ChatParticipant
import com.athlosconnect.chat_service.model.ChatRoom
import com.athlosconnect.chat_service.model.MessageType
import com.athlosconnect.chat_service.repository.ChatMessageRepository
import com.athlosconnect.chat_service.repository.ChatParticipantRepository
import com.athlosconnect.chat_service.repository.ChatRoomRepository
import jakarta.transaction.Transactional
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class ChatService(
    private val chatRoomRepository: ChatRoomRepository,
    private val chatMessageRepository: ChatMessageRepository,
    private val chatParticipantRepository: ChatParticipantRepository,
    private val chatEventPublisher: ChatEventPublisher,
    private val userClient: UserClient
) {

    private val log = LoggerFactory.getLogger(ChatService::class.java)

    @Transactional
    fun getUserChatRooms(userId: Long): ChatRoomListResponse {
        log.debug("Getting chat rooms for user: $userId")

        val rooms = chatRoomRepository.findByParticipantIdWithAllData(userId)
        log.debug("Found ${rooms.size} chat rooms for user $userId")

        val dtos = rooms.map { room ->
            val messages = room.messages.toList()
            val participants = room.participants.toList()

            val latestMessageDto = messages
                .maxByOrNull { it.sentAt }
                ?.let { mapToMessageDto(it) }

            val unreadCount = chatRoomRepository.countUnreadMessagesForUser(room.id, userId)

            ChatRoomDto(
                id = room.id,
                name = room.name,
                isGroupChat = room.isGroupChat,
                createdAt = room.createdAt,
                participantIds = participants.map { it.userId },
                lastMessage = latestMessageDto,
                unreadCount = unreadCount
            )
        }

        return ChatRoomListResponse(dtos)
    }

    @Transactional
    fun getChatRoomParticipants(chatRoomId: Long, userId: Long): ParticipantListResponse {
        log.debug("Getting participants for chat room $chatRoomId, requested by user $userId")

        val chatRoom = chatRoomRepository.findById(chatRoomId)
            .orElseThrow {
                log.warn("Chat room $chatRoomId not found")
                NoSuchElementException("Chat room not found")
            }

        verifyParticipant(chatRoomId, userId)

        val participants = chatParticipantRepository.findByChatRoomId(chatRoomId)
        log.debug("Found ${participants.size} participants for chat room $chatRoomId")

        val participantDtos = participants.mapNotNull { participant ->
            try {
                log.debug("Fetching user details for participant ${participant.userId}")

                val user = userClient.getById(participant.userId)

                ChatParticipantDto(
                    id = participant.id,
                    userId = participant.userId,
                    chatRoomId = participant.chatRoom.id,
                    joinedAt = participant.joinedAt,
                    isAdmin = participant.isAdmin,
                    userName = "${user.firstName} ${user.lastName}".trim(),
                    userFirstName = user.firstName,
                    userLastName = user.lastName
                )
            } catch (ex: Exception) {
                log.warn("Failed to get user details for participant ${participant.userId}: ${ex.message}")

                ChatParticipantDto(
                    id = participant.id,
                    userId = participant.userId,
                    chatRoomId = participant.chatRoom.id,
                    joinedAt = participant.joinedAt,
                    isAdmin = participant.isAdmin,
                    userName = "User ${participant.userId}",
                    userFirstName = "User",
                    userLastName = "${participant.userId}"
                )
            }
        }

        log.debug("Successfully mapped ${participantDtos.size} participants")
        return ParticipantListResponse(participantDtos)
    }



    @Transactional
    fun createGroupChat(userId: Long, request: CreateGroupChatRequest): ChatRoomDto {
        log.debug("Creating group chat '${request.name}' by user $userId with ${request.participantIds.size} participants")

        if (request.participantIds.isEmpty()) {
            throw IllegalArgumentException("Group chat must have at least one participant besides the creator")
        }

        if (request.name.isBlank()) {
            throw IllegalArgumentException("Group chat name cannot be empty")
        }

        request.participantIds.forEach { participantId ->
            try {
                userClient.getById(participantId)
            } catch (ex: Exception) {
                log.warn("Participant user $participantId not found: ${ex.message}")
                throw NoSuchElementException("User $participantId not found")
            }
        }

        val chatRoom = ChatRoom(
            name = request.name,
            isGroupChat = true
        )
        val savedChatRoom = chatRoomRepository.save(chatRoom)
        log.debug("Created new group chat room '${request.name}' with ID ${savedChatRoom.id}")

        val adminParticipant = ChatParticipant(
            chatRoom = savedChatRoom,
            userId = userId,
            isAdmin = true
        )

        val otherParticipants = request.participantIds
            .filter { it != userId }
            .map { participantId ->
                ChatParticipant(
                    chatRoom = savedChatRoom,
                    userId = participantId,
                    isAdmin = false
                )
            }

        val allParticipants = mutableListOf(adminParticipant)
        allParticipants.addAll(otherParticipants)
        chatParticipantRepository.saveAll(allParticipants)
        log.debug("Added ${allParticipants.size} participants to group chat ${savedChatRoom.id}")

        val systemMessage = ChatMessage(
            chatRoom = savedChatRoom,
            senderId = userId,
            content = "Group '${request.name}' created",
            messageType = MessageType.SYSTEM
        )
        chatMessageRepository.save(systemMessage)

        chatEventPublisher.publishGroupCreatedEvent(
            savedChatRoom.id,
            userId,
            request.name,
            request.participantIds
        )

        return mapToChatRoomDto(
            chatRoomRepository.findById(savedChatRoom.id).orElseThrow(),
            userId
        )
    }

    @Transactional
    fun getChatMessages(chatRoomId: Long, userId: Long, page: Int, size: Int): MessageListResponse {
        log.debug("Getting messages for chat room $chatRoomId, page $page, size $size, user $userId")

        verifyParticipant(chatRoomId, userId)

        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "sentAt"))
        val messagesPage = chatMessageRepository.findByChatRoomIdOrderBySentAtDesc(chatRoomId, pageable)

        chatParticipantRepository.updateLastReadTimestamp(
            chatRoomId, userId, LocalDateTime.now()
        )

        val messageDtos = messagesPage.content.map { mapToMessageDto(it) }
        log.debug("Retrieved ${messageDtos.size} messages for chat room $chatRoomId")

        return MessageListResponse(
            messages = messageDtos,
            totalPages = messagesPage.totalPages,
            currentPage = page,
            totalMessages = messagesPage.totalElements
        )
    }

    @Transactional
    fun sendMessage(userId: Long, request: SendMessageRequest): ChatMessageDto {
        log.debug("Sending message from user $userId to chat room ${request.chatRoomId}")

        verifyParticipant(request.chatRoomId, userId)

        val participantIds = chatParticipantRepository
            .findByChatRoomId(request.chatRoomId)
            .map { it.userId }

        val chatRoomRef = chatRoomRepository.getReferenceById(request.chatRoomId)

        val message = ChatMessage(
            chatRoom = chatRoomRef,
            senderId = userId,
            content = request.content,
            messageType = request.messageType,
            attachmentUrl = request.attachmentUrl
        )
        val saved = chatMessageRepository.save(message)
        log.debug("Saved message with ID ${saved.id}")

        updateLastReadTimestamp(request.chatRoomId, userId)

        chatEventPublisher.publishMessageSentEvent(
            saved.id,
            saved.chatRoom.id,
            saved.senderId,
            saved.content,
            participantIds.filter { it != userId }
        )

        return mapToMessageDto(saved)
    }

    @Transactional
    fun removeParticipantFromGroupChat(chatRoomId: Long, userId: Long, participantId: Long) {
        log.debug("Removing participant $participantId from chat room $chatRoomId by user $userId")

        verifyAdmin(chatRoomId, userId)

        val chatRoom = chatRoomRepository.findById(chatRoomId)
            .orElseThrow { NoSuchElementException("Chat room not found") }

        if (!chatRoom.isGroupChat) {
            throw IllegalArgumentException("Cannot remove participants from a direct chat")
        }

        val participant = chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, participantId)
            ?: throw NoSuchElementException("Participant not found in this chat room")

        if (participant.isAdmin &&
            chatParticipantRepository.findByChatRoomId(chatRoomId)
                .count { it.isAdmin } <= 1) {
            throw IllegalStateException("Cannot remove the last admin from the group")
        }

        chatParticipantRepository.delete(participant)
        log.debug("Removed participant $participantId from chat room $chatRoomId")

        try {
            val removedUser = userClient.getById(participantId)
            val systemMessage = ChatMessage(
                chatRoom = chatRoom,
                senderId = userId,
                content = "${removedUser.firstName} ${removedUser.lastName} was removed from the group",
                messageType = MessageType.SYSTEM
            )
            chatMessageRepository.save(systemMessage)
        } catch (ex: Exception) {
            log.warn("Could not create system message for removed participant $participantId")
        }
    }

    @Transactional
    fun leaveChat(chatRoomId: Long, userId: Long) {
        log.debug("User $userId leaving chat room $chatRoomId")

        val chatRoom = chatRoomRepository.findById(chatRoomId)
            .orElseThrow { NoSuchElementException("Chat room not found") }

        val participant = chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId)
            ?: throw NoSuchElementException("You are not a participant in this chat room")

        if (chatRoom.isGroupChat) {
            if (participant.isAdmin &&
                chatParticipantRepository.findByChatRoomId(chatRoomId)
                    .count { it.isAdmin } <= 1) {

                val potentialAdmin = chatParticipantRepository.findByChatRoomId(chatRoomId)
                    .firstOrNull { it.userId != userId }

                if (potentialAdmin != null) {
                    val updatedAdmin = potentialAdmin.copy(isAdmin = true)
                    chatParticipantRepository.save(updatedAdmin)
                    log.debug("Promoted user ${potentialAdmin.userId} to admin in chat room $chatRoomId")

                    try {
                        val newAdmin = userClient.getById(potentialAdmin.userId)
                        val promotionMessage = ChatMessage(
                            chatRoom = chatRoom,
                            senderId = userId,
                            content = "${newAdmin.firstName} ${newAdmin.lastName} is now an admin",
                            messageType = MessageType.SYSTEM
                        )
                        chatMessageRepository.save(promotionMessage)
                    } catch (ex: Exception) {
                        log.warn("Could not create admin promotion message")
                    }
                } else {
                    log.debug("No other participants, deleting chat room $chatRoomId")
                    chatRoomRepository.delete(chatRoom)
                    return
                }
            }

            try {
                val leavingUser = userClient.getById(userId)
                val systemMessage = ChatMessage(
                    chatRoom = chatRoom,
                    senderId = userId,
                    content = "${leavingUser.firstName} ${leavingUser.lastName} left the group",
                    messageType = MessageType.SYSTEM
                )
                chatMessageRepository.save(systemMessage)
            } catch (ex: Exception) {
                log.warn("Could not create leave message for user $userId")
            }
        }

        chatParticipantRepository.delete(participant)
        log.debug("User $userId successfully left chat room $chatRoomId")
    }

    @Transactional
    fun updateLastReadTimestamp(chatRoomId: Long, userId: Long) {
        val participant = chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId)
            ?: throw NoSuchElementException("User is not a participant in this chat room")

        chatParticipantRepository.updateLastReadTimestamp(
            chatRoomId,
            userId,
            LocalDateTime.now()
        )
    }

    @Transactional
    fun addParticipantsToGroupChat(
        chatRoomId: Long,
        userId: Long,
        request: AddParticipantsRequest
    ): ParticipantListResponse {
        log.debug("Adding ${request.userIds.size} participants to chat room $chatRoomId by user $userId")

        verifyAdmin(chatRoomId, userId)

        val chatRoom = chatRoomRepository.findById(chatRoomId)
            .orElseThrow { NoSuchElementException("Chat room not found") }

        if (!chatRoom.isGroupChat) {
            throw IllegalArgumentException("Cannot add participants to a direct chat")
        }

        request.userIds.forEach { newUserId ->
            try {
                userClient.getById(newUserId)
            } catch (ex: Exception) {
                log.warn("New participant user $newUserId not found: ${ex.message}")
                throw NoSuchElementException("User $newUserId not found")
            }
        }

        val existingParticipantIds = chatParticipantRepository.findByChatRoomId(chatRoomId)
            .map { it.userId }

        val newParticipantIds = request.userIds.filter { it !in existingParticipantIds }

        if (newParticipantIds.isEmpty()) {
            throw IllegalArgumentException("All specified users are already participants")
        }

        val newParticipants = newParticipantIds.map { participantId ->
            ChatParticipant(
                chatRoom = chatRoom,
                userId = participantId,
                isAdmin = false
            )
        }

        val savedParticipants = chatParticipantRepository.saveAll(newParticipants)
        log.debug("Added ${savedParticipants.size} new participants to chat room $chatRoomId")

        newParticipantIds.forEach { newUserId ->
            try {
                val newUser = userClient.getById(newUserId)
                val systemMessage = ChatMessage(
                    chatRoom = chatRoom,
                    senderId = userId,
                    content = "${newUser.firstName} ${newUser.lastName} was added to the group",
                    messageType = MessageType.SYSTEM
                )
                chatMessageRepository.save(systemMessage)
            } catch (ex: Exception) {
                log.warn("Could not create system message for new participant $newUserId")
            }
        }

        return ParticipantListResponse(
            savedParticipants.map { mapToParticipantDto(it) }
        )
    }

    private fun verifyParticipant(chatRoomId: Long, userId: Long) {
        val exists = chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId) != null
        if (!exists) {
            log.warn("User $userId is not a participant in chat room $chatRoomId")
            throw IllegalAccessException("User is not a participant in this chat room")
        }
    }

    private fun verifyAdmin(chatRoomId: Long, userId: Long) {
        val participant = chatParticipantRepository.findByChatRoomIdAndUserId(chatRoomId, userId)
            ?: throw IllegalAccessException("User is not a participant in this chat room")

        if (!participant.isAdmin) {
            log.warn("User $userId does not have admin privileges in chat room $chatRoomId")
            throw IllegalAccessException("User does not have admin privileges in this chat room")
        }
    }

    private fun mapToMessageDto(message: ChatMessage): ChatMessageDto {
        return try {
            val user = userClient.getById(message.senderId)
            val fullName = "${user.firstName} ${user.lastName}".trim()

            ChatMessageDto(
                id = message.id,
                chatRoomId = message.chatRoom.id,
                senderId = message.senderId,
                content = message.content,
                sentAt = message.sentAt,
                attachmentUrl = message.attachmentUrl,
                messageType = message.messageType,
                isRead = message.isRead,
                senderName = fullName
            )
        } catch (ex: Exception) {
            log.warn("Failed to get user details for message sender ${message.senderId}: ${ex.message}")
            ChatMessageDto(
                id = message.id,
                chatRoomId = message.chatRoom.id,
                senderId = message.senderId,
                content = message.content,
                sentAt = message.sentAt,
                attachmentUrl = message.attachmentUrl,
                messageType = message.messageType,
                isRead = message.isRead,
                senderName = "User ${message.senderId}"
            )
        }
    }

    private fun mapToChatRoomDto(chatRoom: ChatRoom, currentUserId: Long): ChatRoomDto {
        val latestMessage = chatRoom.messages.maxByOrNull { it.sentAt }?.let { mapToMessageDto(it) }

        val unreadCount = latestMessage?.let {
            chatMessageRepository.countUnreadMessagesForUser(chatRoom.id, currentUserId)
        } ?: 0

        return ChatRoomDto(
            id = chatRoom.id,
            name = chatRoom.name,
            isGroupChat = chatRoom.isGroupChat,
            createdAt = chatRoom.createdAt,
            participantIds = chatRoom.participants.map { it.userId },
            lastMessage = latestMessage,
            unreadCount = unreadCount
        )
    }

    private fun mapToParticipantDto(participant: ChatParticipant): ChatParticipantDto {
        return try {
            val user = userClient.getById(participant.userId)
            ChatParticipantDto(
                id = participant.id,
                userId = participant.userId,
                chatRoomId = participant.chatRoom.id,
                joinedAt = participant.joinedAt,
                isAdmin = participant.isAdmin,
                userName = "${user.firstName} ${user.lastName}".trim(),
                userFirstName = user.firstName,
                userLastName = user.lastName
            )
        } catch (ex: Exception) {
            log.warn("Failed to get user details for participant ${participant.userId}: ${ex.message}")
            ChatParticipantDto(
                id = participant.id,
                userId = participant.userId,
                chatRoomId = participant.chatRoom.id,
                joinedAt = participant.joinedAt,
                isAdmin = participant.isAdmin,
                userName = "User ${participant.userId}",
                userFirstName = "User",
                userLastName = "${participant.userId}"
            )
        }
    }
}