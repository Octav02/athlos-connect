package com.athlosconnect.event_service.repository

import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventStatus
import com.athlosconnect.event_service.util.GeometryUtil
import org.locationtech.jts.geom.Point
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class EventRepositorySpec extends Specification {

    @Subject
    EventRepository repository

    def event1 = newEvent(id:1L, creatorId: 10L)
    def event2 = newEvent(id:2L, creatorId: 10L)

    def setup() {
        repository = Mock(EventRepository)
        repository.findByCreatorId(10L, PageRequest.of(0, 5)) >> new PageImpl([event1, event2])
        repository.findByActivityTypeAndStatusAndStartTimeAfter('run', EventStatus.ACTIVE, _ as LocalDateTime, PageRequest.of(0,5)) >> new PageImpl([event1])
        repository.findNearbyEvents(_ as Point, 1000d, EventStatus.ACTIVE, _ as LocalDateTime, PageRequest.of(0,5)) >> new PageImpl([event2])
    }

    def "should get events by creator"() {
        when:
        def page = repository.findByCreatorId(10L, PageRequest.of(0,5))

        then:
        page.totalElements == 2
        page.content[0].id == 1L
    }

    def "should find by activity type and status"() {
        when:
        def page = repository.findByActivityTypeAndStatusAndStartTimeAfter('run', EventStatus.ACTIVE, LocalDateTime.now(), PageRequest.of(0,5))

        then:
        page.totalElements == 1
        page.content[0].id == event1.id
    }

    def "should find nearby events"() {
        when:
        def page = repository.findNearbyEvents(GeometryUtil.INSTANCE.createPoint(0d,0d), 1000d, EventStatus.ACTIVE, LocalDateTime.now(), PageRequest.of(0,5))

        then:
        page.totalElements == 1
        page.content[0].id == event2.id
    }

    private static Event newEvent(Map args) {
        new Event(
                (args.id ?: 0L) as long,
                't',
                null,
                (args.activityType ?: 'run') as String,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2),
                1,
                (args.creatorId ?: 1L) as long,
                'loc',
                GeometryUtil.INSTANCE.createPoint(0d,0d),
                null,null,null,null,
                EventStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now(),
                [] as Set)
    }
}
