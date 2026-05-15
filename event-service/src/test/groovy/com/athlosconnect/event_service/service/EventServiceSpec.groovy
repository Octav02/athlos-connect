package com.athlosconnect.event_service.service

import com.athlosconnect.event_service.dto.EventDto
import com.athlosconnect.event_service.model.Event
import com.athlosconnect.event_service.model.EventStatus
import com.athlosconnect.event_service.repository.EventRepository
import com.athlosconnect.event_service.service.EventService
import com.athlosconnect.event_service.util.GeometryUtil
import org.locationtech.jts.geom.Point
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import spock.lang.Specification

class EventServiceSpec extends Specification {
    def eventRepository = Mock(EventRepository)
    def publisher = Mock(EventMessagePublisher)
    def service = new EventService(eventRepository, publisher)

    def 'createEvent saves and publishes event'() {
        given:
        def dto = new EventDto(null, 't', null, 'a', future(1), future(2), 2, 'loc', 1d, 1d, null, null, null, null, null, null, null, null, null)
        Event saved = null
        eventRepository.save(_ as Event) >> { Event e ->
            saved = e
            newEvent([
                id:1L,
                title:e.title,
                activityType:e.activityType,
                startTime:e.startTime,
                endTime:e.endTime,
                capacity:e.capacity,
                creatorId:e.creatorId,
                locationName:e.locationName,
                longitude:e.locationCoordinates.x,
                latitude:e.locationCoordinates.y
            ])
        }

        when:
        def result = service.createEvent(dto, 99L)

        then:
        result.id == 1
        1 * publisher.publishEventCreated(_ as EventDto)
        saved.creatorId == 99L
    }

    def 'updateEvent updates fields when creator matches'() {
        given:
        Point p = GeometryUtil.INSTANCE.createPoint(1,1)
        def event = newEvent([
                id:1L,
                title:'old',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:1,
                creatorId:10L,
                locationName:'L',
                longitude:1d,
                latitude:1d
        ])
        eventRepository.findById(1L) >> Optional.of(event)
        eventRepository.save(event) >> event
        def dto = new EventDto(null, 'new', null, 'b', future(2), future(3), 5, 'L2', 3d, 2d, null, null, null, null, null, null, null, null, null)

        when:
        def result = service.updateEvent(1L, dto, 10L)

        then:
        result.title == 'new'
        1 * publisher.publishEventUpdated(_)
    }

    def 'updateEvent throws when user not creator'() {
        given:
        def event = newEvent([
                id:1L,
                title:'old',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:1,
                creatorId:10L,
                locationName:'L',
                longitude:0d,
                latitude:0d
        ])
        eventRepository.findById(1L) >> Optional.of(event)

        when:
        service.updateEvent(1L,
                new EventDto(null,'n',null,'a',future(1),future(2),1,'L',0d,0d,null,null,null,null,null,null,null,null,null),
                11L)

        then:
        thrown(IllegalAccessException)
    }

    def 'cancelEvent marks cancelled and publishes'() {
        given:
        def event = newEvent([
                id:1L,
                title:'old',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:1,
                creatorId:10L,
                locationName:'L',
                longitude:0d,
                latitude:0d
        ])
        eventRepository.findById(1L) >> Optional.of(event)
        eventRepository.save(event) >> event

        when:
        def result = service.cancelEvent(1L, 10L)

        then:
        result.status == EventStatus.CANCELLED
        1 * publisher.publishEventCancelled(_)
    }

    def 'getEventsByCreator returns page of dtos'() {
        given:
        def events = [newEvent([
                id:1L,
                title:'e',
                activityType:'a',
                startTime:future(1),
                endTime:future(2),
                capacity:1,
                creatorId:10L,
                locationName:'L',
                longitude:0d,
                latitude:0d
        ])]
        eventRepository.findByCreatorId(10L, _ as Pageable) >> new PageImpl<>(events)

        when:
        def page = service.getEventsByCreator(10L, Pageable.unpaged())

        then:
        page.totalElements == 1
    }

    private static java.time.LocalDateTime future(long days) {
        return java.time.LocalDateTime.now().plusDays(days)
    }

    private static Event newEvent(Map args) {
        return new Event(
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
                args.address as String,
                args.city as String,
                args.state as String,
                args.zipCode as String,
                (args.status ?: EventStatus.ACTIVE) as EventStatus,
                args.createdAt ?: java.time.LocalDateTime.now(),
                args.updatedAt ?: java.time.LocalDateTime.now(),
                [] as Set
        )
    }
}
