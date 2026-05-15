package com.athlosconnect.event_service.repository

import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventParticipant
import com.athlosconnect.event_service.model.ParticipationStatus
import com.athlosconnect.event_service.util.GeometryUtil
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class EventParticipantRepositorySpec extends Specification {

    @Subject
    EventParticipantRepository repository

    def event = newEvent(id:1L)
    def participant = newParticipant(event, 10L, ParticipationStatus.REGISTERED)

    def setup() {
        repository = Mock(EventParticipantRepository)
        repository.findByEventIdAndUserId(1L, 5L) >> Optional.of(participant)
        repository.findByEventId(1L, PageRequest.of(0,5)) >> new PageImpl([participant])
        repository.countByEventIdAndStatus(1L, ParticipationStatus.REGISTERED) >> 1
        repository.findByUserIdAndStatus(5L, ParticipationStatus.REGISTERED, PageRequest.of(0,5)) >> new PageImpl([participant])
        repository.findUpcomingEventsByUserId(5L, _ as LocalDateTime, PageRequest.of(0,5)) >> new PageImpl([participant])
    }

    def "should find participant by event and user"() {
        expect:
        repository.findByEventIdAndUserId(1L,5L).get().id == participant.id
    }

    def "should list participants for event"() {
        expect:
        repository.findByEventId(1L, PageRequest.of(0,5)).totalElements == 1
    }

    def "should count participants by status"() {
        expect:
        repository.countByEventIdAndStatus(1L, ParticipationStatus.REGISTERED) == 1
    }

    def "should list user participations by status"() {
        expect:
        repository.findByUserIdAndStatus(5L, ParticipationStatus.REGISTERED, PageRequest.of(0,5)).content[0].id == participant.id
    }

    def "should find upcoming events for user"() {
        when:
        def page = repository.findUpcomingEventsByUserId(5L, LocalDateTime.now(), PageRequest.of(0,5))

        then:
        page.totalElements == 1
        page.content[0].id == participant.id
    }

    private static Event newEvent(Map args) {
        new Event(
                (args.id ?: 0L) as long,
                't',
                null,
                'run',
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2),
                1,
                10L,
                'loc',
                GeometryUtil.INSTANCE.createPoint(0d,0d),
                null,null,null,null,
                com.athlosconnect.event_service.model.EventStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now(),
                [] as Set)
    }

    private static EventParticipant newParticipant(Event event, Long userId, ParticipationStatus status) {
        new EventParticipant(1L, event, userId, status, LocalDateTime.now(), LocalDateTime.now())
    }
}
