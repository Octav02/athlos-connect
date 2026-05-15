package com.athlosconnect.chat_service.service

import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import spock.lang.Specification
import spock.lang.Subject

class CircuitBreakerMonitorServiceSpec extends Specification {

    CircuitBreakerRegistry registry = Mock()
    CircuitBreaker circuitBreaker = Mock()
    CircuitBreaker.Metrics metrics = Mock()

    @Subject
    CircuitBreakerMonitorService service = new CircuitBreakerMonitorService(registry)

    def setup() {
        registry.allCircuitBreakers >> [circuitBreaker]
        registry.circuitBreaker("test") >> circuitBreaker
        circuitBreaker.name >> "test"
        circuitBreaker.metrics >> metrics
        circuitBreaker.state >> CircuitBreaker.State.CLOSED
        metrics.failureRate >> 10f
        metrics.slowCallRate >> 5f
        metrics.numberOfSuccessfulCalls >> 5
        metrics.numberOfFailedCalls >> 1
        metrics.numberOfSlowCalls >> 0
        metrics.numberOfNotPermittedCalls >> 0
    }

    def "getCircuitBreakerStatus returns metrics"() {
        when:
        def result = service.getCircuitBreakerStatus()

        then:
        result.size() == 1
        result["test"].state == "CLOSED"
        result["test"].failureRate == 10f
    }

    def "forceOpenCircuitBreaker delegates to registry"() {
        when:
        service.forceOpenCircuitBreaker("test")

        then:
        1 * circuitBreaker.transitionToOpenState()
    }

    def "resetCircuitBreaker delegates to registry"() {
        when:
        service.resetCircuitBreaker("test")

        then:
        1 * circuitBreaker.reset()
    }
}
