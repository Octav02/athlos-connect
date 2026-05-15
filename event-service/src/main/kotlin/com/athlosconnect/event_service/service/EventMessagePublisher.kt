package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventDto
import com.athlosconnect.event_service.dto.EventParticipantDto
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Service

@Service
class EventMessagePublisher(private val rabbitTemplate: RabbitTemplate) {

    companion object {
        const val EVENT_EXCHANGE = "event.exchange"
        const val EVENT_CREATED_ROUTING_KEY = "event.created"
        const val EVENT_UPDATED_ROUTING_KEY = "event.updated"
        const val EVENT_CANCELLED_ROUTING_KEY = "event.cancelled"
        const val EVENT_PARTICIPANT_ADDED_ROUTING_KEY = "event.participant.added"
        const val EVENT_PARTICIPANT_REMOVED_ROUTING_KEY = "event.participant.removed"
        const val EVENT_PARTICIPANT_STATUS_CHANGED_ROUTING_KEY = "event.participant.status.changed"
    }

    fun publishEventCreated(eventDto: EventDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_CREATED_ROUTING_KEY, eventDto)
    }

    fun publishEventUpdated(eventDto: EventDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_UPDATED_ROUTING_KEY, eventDto)
    }

    fun publishEventCancelled(eventDto: EventDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_CANCELLED_ROUTING_KEY, eventDto)
    }

    fun publishParticipantAdded(participantDto: EventParticipantDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_PARTICIPANT_ADDED_ROUTING_KEY, participantDto)
    }

    fun publishParticipantRemoved(participantDto: EventParticipantDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_PARTICIPANT_REMOVED_ROUTING_KEY, participantDto)
    }

    fun publishParticipantStatusChanged(participantDto: EventParticipantDto) {
        rabbitTemplate.convertAndSend(EVENT_EXCHANGE, EVENT_PARTICIPANT_STATUS_CHANGED_ROUTING_KEY, participantDto)
    }
}