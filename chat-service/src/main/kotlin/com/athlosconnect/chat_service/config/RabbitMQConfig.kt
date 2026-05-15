package com.athlosconnect.chat_service.config

import org.springframework.amqp.core.*
import org.springframework.amqp.rabbit.connection.ConnectionFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RabbitMQConfig {

    companion object {
        const val CHAT_EXCHANGE = "chat.exchange"
        const val MESSAGE_SENT_ROUTING_KEY = "chat.message.sent"
        const val GROUP_CREATED_ROUTING_KEY = "chat.group.created"
        const val NOTIFICATION_QUEUE = "notification.queue"
    }

    @Bean
    fun chatExchange(): TopicExchange {
        return TopicExchange(CHAT_EXCHANGE)
    }

    @Bean
    fun notificationQueue(): Queue {
        return Queue(NOTIFICATION_QUEUE)
    }

    @Bean
    fun bindMessageSentToNotificationQueue(
        notificationQueue: Queue,
        chatExchange: TopicExchange
    ): Binding {
        return BindingBuilder
            .bind(notificationQueue)
            .to(chatExchange)
            .with(MESSAGE_SENT_ROUTING_KEY)
    }

    @Bean
    fun bindGroupCreatedToNotificationQueue(
        notificationQueue: Queue,
        chatExchange: TopicExchange
    ): Binding {
        return BindingBuilder
            .bind(notificationQueue)
            .to(chatExchange)
            .with(GROUP_CREATED_ROUTING_KEY)
    }

    @Bean
    fun jsonMessageConverter(): Jackson2JsonMessageConverter {
        return Jackson2JsonMessageConverter()
    }

    @Bean
    fun rabbitTemplate(
        connectionFactory: ConnectionFactory,
        converter: Jackson2JsonMessageConverter
    ): RabbitTemplate {
        val rabbitTemplate = RabbitTemplate(connectionFactory)
        rabbitTemplate.messageConverter = converter
        return rabbitTemplate
    }
}