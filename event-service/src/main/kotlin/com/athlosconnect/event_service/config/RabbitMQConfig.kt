package com.athlosconnect.event_service.config

import com.athlosconnect.event_service.service.EventMessagePublisher
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.rabbit.connection.ConnectionFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RabbitMQConfig {

    @Bean
    fun eventExchange(): TopicExchange {
        return TopicExchange(EventMessagePublisher.EVENT_EXCHANGE)
    }

    @Bean
    fun eventCreatedQueue(): Queue {
        return Queue("event.created.queue")
    }

    @Bean
    fun eventUpdatedQueue(): Queue {
        return Queue("event.updated.queue")
    }

    @Bean
    fun eventCancelledQueue(): Queue {
        return Queue("event.cancelled.queue")
    }

    @Bean
    fun eventParticipantAddedQueue(): Queue {
        return Queue("event.participant.added.queue")
    }

    @Bean
    fun eventParticipantRemovedQueue(): Queue {
        return Queue("event.participant.removed.queue")
    }

    @Bean
    fun eventParticipantStatusChangedQueue(): Queue {
        return Queue("event.participant.status.changed.queue")
    }

    @Bean
    fun bindingEventCreated(eventExchange: TopicExchange, eventCreatedQueue: Queue): Binding {
        return BindingBuilder.bind(eventCreatedQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_CREATED_ROUTING_KEY)
    }

    @Bean
    fun bindingEventUpdated(eventExchange: TopicExchange, eventUpdatedQueue: Queue): Binding {
        return BindingBuilder.bind(eventUpdatedQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_UPDATED_ROUTING_KEY)
    }

    @Bean
    fun bindingEventCancelled(eventExchange: TopicExchange, eventCancelledQueue: Queue): Binding {
        return BindingBuilder.bind(eventCancelledQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_CANCELLED_ROUTING_KEY)
    }

    @Bean
    fun bindingEventParticipantAdded(
        eventExchange: TopicExchange,
        eventParticipantAddedQueue: Queue
    ): Binding {
        return BindingBuilder.bind(eventParticipantAddedQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_PARTICIPANT_ADDED_ROUTING_KEY)
    }

    @Bean
    fun bindingEventParticipantRemoved(
        eventExchange: TopicExchange,
        eventParticipantRemovedQueue: Queue
    ): Binding {
        return BindingBuilder.bind(eventParticipantRemovedQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_PARTICIPANT_REMOVED_ROUTING_KEY)
    }

    @Bean
    fun bindingEventParticipantStatusChanged(
        eventExchange: TopicExchange,
        eventParticipantStatusChangedQueue: Queue
    ): Binding {
        return BindingBuilder.bind(eventParticipantStatusChangedQueue)
            .to(eventExchange)
            .with(EventMessagePublisher.EVENT_PARTICIPANT_STATUS_CHANGED_ROUTING_KEY)
    }

    @Bean
    fun rabbitTemplate(connectionFactory: ConnectionFactory): RabbitTemplate {
        val template = RabbitTemplate(connectionFactory)
        template.messageConverter = messageConverter()
        return template
    }

    @Bean
    fun messageConverter(): Jackson2JsonMessageConverter {
        return Jackson2JsonMessageConverter()
    }
}