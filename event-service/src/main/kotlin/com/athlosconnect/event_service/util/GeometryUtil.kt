package com.athlosconnect.event_service.util

import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.Point
import org.locationtech.jts.geom.PrecisionModel

object GeometryUtil {
    private val geometryFactory = GeometryFactory(PrecisionModel(), 4326)

    fun createPoint(longitude: Double, latitude: Double): Point {
        return geometryFactory.createPoint(Coordinate(longitude, latitude))
    }
}