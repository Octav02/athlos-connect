package com.athlosconnect.chat_service.controller

import com.athlosconnect.chat_service.dto.*
import com.athlosconnect.chat_service.service.ChatService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/chats")
class ChatController(
    private val chatService: ChatService
) {
    private val log = LoggerFactory.getLogger(ChatController::class.java)
    @GetMapping
    fun getUserChatRooms(@RequestHeader("X-User-Id") userId: Long): ResponseEntity<ChatRoomListResponse> {
        return try {
            ResponseEntity.ok(chatService.getUserChatRooms(userId))
        } catch (ex: Exception) {
            log.error("Failed to get chat rooms for user $userId", ex)
            throw ex
        }
    }

    @GetMapping("/{chatRoomId}/participants")
    fun getChatRoomParticipants(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long
    ): ResponseEntity<ParticipantListResponse> {
        return try {
            ResponseEntity.ok(chatService.getChatRoomParticipants(chatRoomId, userId))
        } catch (ex: Exception) {
            log.error("Failed to get participants for chat room $chatRoomId and user $userId", ex)
            throw ex
        }
    }
    
//    @PostMapping("/user/{otherUserId}")
//    fun createDirectChat(
//        @RequestHeader("X-User-Id") userId: Long,
//        @PathVariable otherUserId: Long
//    ): ResponseEntity<ChatRoomDto> {
//        val request = CreateDirectChatRequest(otherUserId)
//        val chatRoom = chatService.createDirectChat(userId, request)
//        return ResponseEntity.status(HttpStatus.CREATED).body(chatRoom)
//    }
    
    @PostMapping("/group")
    fun createGroupChat(
        @RequestHeader("X-User-Id") userId: Long,
        @RequestBody request: CreateGroupChatRequest
    ): ResponseEntity<ChatRoomDto> {
        val chatRoom = chatService.createGroupChat(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(chatRoom)
    }
    
    @GetMapping("/{chatRoomId}/messages")
    fun getChatMessages(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<MessageListResponse> {
        return try {
            ResponseEntity.ok(chatService.getChatMessages(chatRoomId, userId, page, size))
        } catch (ex: Exception) {
            log.error("Failed to fetch messages for room $chatRoomId and user $userId", ex)
            throw ex
        }
    }
    
    @PostMapping("/{chatRoomId}/messages")
    fun sendMessage(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long,
        @RequestBody request: SendMessageRequest
    ): ResponseEntity<ChatMessageDto> {
        val messageRequest = SendMessageRequest(
            chatRoomId = chatRoomId,
            content = request.content,
            messageType = request.messageType,
            attachmentUrl = request.attachmentUrl
        )
        
        val message = chatService.sendMessage(userId, messageRequest)
        return ResponseEntity.status(HttpStatus.CREATED).body(message)
    }

    @PostMapping("/{chatRoomId}/participants")
    fun addParticipantsToGroupChat(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long,
        @RequestBody request: AddParticipantsRequest
    ): ResponseEntity<ParticipantListResponse> {
        return try {
            log.info("Add participants request: chatRoomId=$chatRoomId, userId=$userId, newParticipants=${request.userIds}")

            if (request.userIds.isEmpty()) {
                log.warn("Empty userIds list provided for adding participants")
                return ResponseEntity.badRequest().build()
            }

            val participants = chatService.addParticipantsToGroupChat(chatRoomId, userId, request)
            log.info("Successfully added ${request.userIds.size} participants to chat room $chatRoomId")
            ResponseEntity.status(HttpStatus.CREATED).body(participants)
        } catch (ex: IllegalAccessException) {
            log.error("Access denied: User $userId is not admin of chat room $chatRoomId", ex)
            ResponseEntity.status(HttpStatus.FORBIDDEN).build()
        } catch (ex: IllegalArgumentException) {
            log.error("Invalid request for adding participants to chat room $chatRoomId", ex)
            ResponseEntity.badRequest().build()
        } catch (ex: NoSuchElementException) {
            log.error("Resource not found when adding participants to chat room $chatRoomId", ex)
            ResponseEntity.notFound().build()
        } catch (ex: Exception) {
            log.error("Unexpected error adding participants to chat room $chatRoomId by user $userId", ex)
            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }
    }
    
    @DeleteMapping("/{chatRoomId}/participants/{participantId}")
    fun removeParticipantFromGroupChat(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long,
        @PathVariable participantId: Long
    ): ResponseEntity<Void> {
        chatService.removeParticipantFromGroupChat(chatRoomId, userId, participantId)
        return ResponseEntity.noContent().build()
    }
    
    @DeleteMapping("/{chatRoomId}/leave")
    fun leaveChat(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long
    ): ResponseEntity<Void> {
        chatService.leaveChat(chatRoomId, userId)
        return ResponseEntity.noContent().build()
    }
    
    @PutMapping("/{chatRoomId}/read")
    fun markAsRead(
        @RequestHeader("X-User-Id") userId: Long,
        @PathVariable chatRoomId: Long
    ): ResponseEntity<Void> {
        chatService.updateLastReadTimestamp(chatRoomId, userId)
        return ResponseEntity.ok().build()
    }
}