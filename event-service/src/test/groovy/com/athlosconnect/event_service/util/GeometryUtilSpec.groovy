package com.athlosconnect.event_service.util


import spock.lang.Specification

class GeometryUtilSpec extends Specification {
    def 'createPoint returns point with coordinates'() {
        when:
        def point = GeometryUtil.INSTANCE.createPoint(5.0, -1.0)

        then:
        point.x == 5.0
        point.y == -1.0
        point.SRID == 4326
    }
}
