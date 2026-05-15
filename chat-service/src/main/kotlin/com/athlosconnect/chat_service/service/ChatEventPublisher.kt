package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.config.RabbitMQConfig
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class ChatEventPublisher(
    private val rabbitTemplate: RabbitTemplate
) {
    fun publishMessageSentEvent(
        messageId: Long,
        chatRoomId: Long,
        senderId: Long,
        content: String,
        recipientIds: List<Long>
    ) {
        val event = mapOf(
            "type" to "MESSAGE_SENT",
            "messageId" to messageId,
            "chatRoomId" to chatRoomId,
            "senderId" to senderId,
            "content" to content,
            "timestamp" to LocalDateTime.now().toString(),
            "recipientIds" to recipientIds
        )
        
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.CHAT_EXCHANGE,
            RabbitMQConfig.MESSAGE_SENT_ROUTING_KEY,
            event
        )
    }
    
    fun publishGroupCreatedEvent(
        chatRoomId: Long,
        creatorId: Long,
        groupName: String,
        participantIds: List<Long>
    ) {
        val event = mapOf(
            "type" to "GROUP_CREATED",
            "chatRoomId" to chatRoomId,
            "creatorId" to creatorId,
            "groupName" to groupName,
            "timestamp" to LocalDateTime.now().toString(),
            "participantIds" to participantIds
        )
        
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.CHAT_EXCHANGE,
            RabbitMQConfig.GROUP_CREATED_ROUTING_KEY,
            event
        )
    }
}