package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventParticipantDto
import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventParticipant
import com.athlosconnect.event_service.model.ParticipationStatus
import com.athlosconnect.event_service.repository.EventParticipantRepository
import com.athlosconnect.event_service.repository.EventRepository
import com.athlosconnect.event_service.util.GeometryUtil
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import spock.lang.Specification

class ParticipantServiceSpec extends Specification {
    def eventRepository = Mock(EventRepository)
    def participantRepository = Mock(EventParticipantRepository)
    def publisher = Mock(EventMessagePublisher)
    def service = new ParticipantService(eventRepository, participantRepository, publisher)

    def 'registerForEvent registers when capacity available'() {
        given:
        def event = newEvent([
                id:1L,
                title:'e',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:2,
                creatorId:3L,
                locationName:'L',
                longitude:0d,
                latitude:0d
        ])
        eventRepository.findById(1L) >> Optional.of(event)
        participantRepository.findByEventIdAndUserId(1L, 5L) >> Optional.empty()
        participantRepository.countByEventIdAndStatus(1L, ParticipationStatus.REGISTERED) >> 0
        participantRepository.save(_ as EventParticipant) >> { EventParticipant ep ->
            newParticipant(ep.event, 10L, ep.userId, ep.status)
        }

        when:
        def dto = service.registerForEvent(1L, 5L)

        then:
        dto.status == ParticipationStatus.REGISTERED
        dto.id == 10L
        1 * publisher.publishParticipantAdded(_ as EventParticipantDto)
    }

    def 'unregisterFromEvent removes participant and promotes waitlist'() {
        given:
        def event = newEvent([
                id:1L,
                title:'e',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:1,
                creatorId:3L,
                locationName:'L',
                longitude:0d,
                latitude:0d
        ])
        def participant = newParticipant(event, 11L, 5L, ParticipationStatus.REGISTERED)
        participantRepository.findByEventIdAndUserId(1L, 5L) >> Optional.of(participant)
        participantRepository.countByEventIdAndStatus(1L, ParticipationStatus.REGISTERED) >> 1
        eventRepository.findById(1L) >> Optional.of(event)
        participantRepository.findByEventId(1L, _ as Pageable) >> new PageImpl<>([
                newParticipant(event, 12L, 6L, ParticipationStatus.WAITLISTED)
        ])

        when:
        service.unregisterFromEvent(1L, 5L)

        then:
        1 * participantRepository.delete(participant)
        1 * publisher.publishParticipantRemoved(_)
    }

    private static java.time.LocalDateTime future(long days) {
        return java.time.LocalDateTime.now().plusDays(days)
    }

    private static Event newEvent(Map args) {
        new Event(
                (args.id ?: 0L) as long,
                (args.title ?: 't') as String,
                args.description,
                (args.activityType ?: 'a') as String,
                (args.startTime ?: future(1)) as java.time.LocalDateTime,
                (args.endTime ?: future(2)) as java.time.LocalDateTime,
                (args.capacity ?: 1) as int,
                (args.creatorId ?: 1L) as long,
                (args.locationName ?: 'loc') as String,
                GeometryUtil.INSTANCE.createPoint((args.longitude ?: 0d) as double, (args.latitude ?: 0d) as double),
                null, null, null, null,
                (args.status ?: com.athlosconnect.event_service.model.EventStatus.ACTIVE) as com.athlosconnect.event_service.model.EventStatus,
                args.createdAt ?: java.time.LocalDateTime.now(),
                args.updatedAt ?: java.time.LocalDateTime.now(),
                [] as Set
        )
    }

    private static EventParticipant newParticipant(Event event, Long id, Long userId, ParticipationStatus status) {
        def ep = new EventParticipant(
                id ?: 0L,
                event,
                userId,
                status,
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
        )
        return ep
    }
}
