package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventDto
import com.athlosconnect.event_service.dto.EventParticipantDto
import org.springframework.amqp.rabbit.core.RabbitTemplate
import spock.lang.Specification

class EventMessagePublisherSpec extends Specification {
    def rabbitTemplate = Mock(RabbitTemplate)
    def publisher = new EventMessagePublisher(rabbitTemplate)

    def 'publishEventCreated sends message'() {
        given:
        def dto = eventDto()

        when:
        publisher.publishEventCreated(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_CREATED_ROUTING_KEY, dto)
    }

    def 'publishEventUpdated sends message'() {
        given:
        def dto = eventDto()

        when:
        publisher.publishEventUpdated(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_UPDATED_ROUTING_KEY, dto)
    }

    def 'publishEventCancelled sends message'() {
        given:
        def dto = eventDto()

        when:
        publisher.publishEventCancelled(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_CANCELLED_ROUTING_KEY, dto)
    }

    def 'publishParticipantAdded sends message'() {
        given:
        def dto = participantDto(com.athlosconnect.event_service.model.ParticipationStatus.REGISTERED)

        when:
        publisher.publishParticipantAdded(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_PARTICIPANT_ADDED_ROUTING_KEY, dto)
    }

    def 'publishParticipantRemoved sends message'() {
        given:
        def dto = participantDto(com.athlosconnect.event_service.model.ParticipationStatus.REGISTERED)

        when:
        publisher.publishParticipantRemoved(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_PARTICIPANT_REMOVED_ROUTING_KEY, dto)
    }

    def 'publishParticipantStatusChanged sends message'() {
        given:
        def dto = participantDto(com.athlosconnect.event_service.model.ParticipationStatus.WAITLISTED)

        when:
        publisher.publishParticipantStatusChanged(dto)

        then:
        1 * rabbitTemplate.convertAndSend(EventMessagePublisher.EVENT_EXCHANGE, EventMessagePublisher.EVENT_PARTICIPANT_STATUS_CHANGED_ROUTING_KEY, dto)
    }

    private static EventDto eventDto() {
        new EventDto(null, 't', null, 'a',
                java.time.LocalDateTime.now().plusDays(1),
                java.time.LocalDateTime.now().plusDays(2),
                1, 'loc', 1d, 1d,
                null, null, null, null, null,
                null, null, null, null)
    }

    private static EventParticipantDto participantDto(status) {
        new EventParticipantDto(null, 1L, 2L, status, null, null)
    }
}
