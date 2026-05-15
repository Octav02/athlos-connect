package com.athlosconnect.chat_service.service

import com.athlosconnect.chat_service.config.RabbitMQConfig
import org.springframework.amqp.rabbit.core.RabbitTemplate
import spock.lang.Specification
import spock.lang.Subject

class ChatEventPublisherSpec extends Specification {

    RabbitTemplate rabbitTemplate = Mock()

    @Subject
    ChatEventPublisher publisher = new ChatEventPublisher(rabbitTemplate)

    def "publishMessageSentEvent sends event to RabbitMQ"() {
        when:
        publisher.publishMessageSentEvent(1L, 2L, 3L, "hello", [4L,5L])

        then:
        1 * rabbitTemplate.convertAndSend(RabbitMQConfig.CHAT_EXCHANGE,
                RabbitMQConfig.MESSAGE_SENT_ROUTING_KEY,
                { Map msg ->
                    msg.type == "MESSAGE_SENT" &&
                    msg.messageId == 1L &&
                    msg.chatRoomId == 2L &&
                    msg.senderId == 3L &&
                    msg.content == "hello" &&
                    msg.recipientIds == [4L,5L]
                })
    }

    def "publishGroupCreatedEvent sends event to RabbitMQ"() {
        when:
        publisher.publishGroupCreatedEvent(10L, 1L, "group", [1L,2L])

        then:
        1 * rabbitTemplate.convertAndSend(RabbitMQConfig.CHAT_EXCHANGE,
                RabbitMQConfig.GROUP_CREATED_ROUTING_KEY,
                { Map msg ->
                    msg.type == "GROUP_CREATED" &&
                    msg.chatRoomId == 10L &&
                    msg.creatorId == 1L &&
                    msg.groupName == "group" &&
                    msg.participantIds == [1L,2L]
                })
    }
}
