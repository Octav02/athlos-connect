package com.athlosconnect.event_service.model

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.locationtech.jts.geom.Point
import java.time.LocalDateTime

enum class EventStatus {
    ACTIVE, CANCELLED, COMPLETED
}

@Entity
@Table(name = "events")
data class Event(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    var title: String,

    @Column
    var description: String? = null,

    @Column(name = "activity_type", nullable = false)
    var activityType: String,

    @Column(name = "start_time", nullable = false)
    var startTime: LocalDateTime,

    @Column(name = "end_time", nullable = false)
    var endTime: LocalDateTime,

    @Column(nullable = false)
    var capacity: Int,

    @Column(name = "creator_id", nullable = false)
    val creatorId: Long,

    @Column(name = "location_name", nullable = false)
    var locationName: String,

    @Column(name = "location_coordinates", nullable = false, columnDefinition = "geometry(Point,4326)")
    var locationCoordinates: Point,

    @Column
    var address: String? = null,

    @Column
    var city: String? = null,

    @Column
    var state: String? = null,

    @Column(name = "zip_code")
    var zipCode: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: EventStatus = EventStatus.ACTIVE,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),

    @OneToMany(mappedBy = "event", cascade = [CascadeType.ALL], orphanRemoval = true)
    var participants: MutableSet<EventParticipant> = mutableSetOf()
)