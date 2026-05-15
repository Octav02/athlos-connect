package com.athlosconnect.chat_service.service

import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import jakarta.annotation.PostConstruct

@Service
class CircuitBreakerMonitorService(
    private val circuitBreakerRegistry: CircuitBreakerRegistry
) {

    private val logger = LoggerFactory.getLogger(CircuitBreakerMonitorService::class.java)

    @PostConstruct
    fun initializeMonitoring() {
        circuitBreakerRegistry.allCircuitBreakers.forEach { circuitBreaker ->
            setupEventListeners(circuitBreaker)
        }

        circuitBreakerRegistry.eventPublisher.onEntryAdded { event ->
            setupEventListeners(event.addedEntry)
        }
    }

    private fun setupEventListeners(circuitBreaker: CircuitBreaker) {
        val name = circuitBreaker.name

        circuitBreaker.eventPublisher
            .onStateTransition { event ->
                logger.warn(
                    "[{}] State transition: {} -> {}",
                    name,
                    event.stateTransition.fromState,
                    event.stateTransition.toState
                )

                if (event.stateTransition.toState == CircuitBreaker.State.OPEN) {
                    sendAlert(name, "Circuit breaker OPENED!")
                }
            }
            .onFailureRateExceeded { event ->
                logger.error(
                    "[{}] Failure rate exceeded threshold: {}%",
                    name,
                    String.format("%.2f", event.failureRate)
                )
            }
            .onSlowCallRateExceeded { event ->
                logger.warn(
                    "[{}] Slow call rate exceeded threshold: {}%",
                    name,
                    String.format("%.2f", event.slowCallRate)
                )
            }
            .onCallNotPermitted {
                logger.warn("[{}] Call rejected - circuit is OPEN", name)
            }
            .onError { event ->
                logger.debug(
                    "[{}] Call failed with error: {}",
                    name,
                    event.throwable?.message
                )
            }
            .onSuccess { event ->
                logger.trace(
                    "[{}] Call succeeded in {} ms",
                    name,
                    event.elapsedDuration.toMillis()
                )
            }
    }

    @Scheduled(fixedDelay = 60000)
    fun logCircuitBreakerMetrics() {
        circuitBreakerRegistry.allCircuitBreakers.forEach { circuitBreaker ->
            val metrics = circuitBreaker.metrics
            val state = circuitBreaker.state

            logger.info(
                """
                Circuit Breaker Metrics [{}]:
                - State: {}
                - Failure Rate: {}%
                - Slow Call Rate: {}%
                - Successful Calls: {}
                - Failed Calls: {}
                - Slow Calls: {}
                - Not Permitted Calls: {}
                - Buffered Calls: {}
                """.trimIndent(),
                circuitBreaker.name,
                state,
                String.format("%.2f", metrics.failureRate),
                String.format("%.2f", metrics.slowCallRate),
                metrics.numberOfSuccessfulCalls,
                metrics.numberOfFailedCalls,
                metrics.numberOfSlowCalls,
                metrics.numberOfNotPermittedCalls,
                metrics.numberOfBufferedCalls
            )
        }
    }

    fun getCircuitBreakerStatus(): Map<String, CircuitBreakerStatus> {
        return circuitBreakerRegistry.allCircuitBreakers.associate { cb ->
            val metrics = cb.metrics
            cb.name to CircuitBreakerStatus(
                name = cb.name,
                state = cb.state.toString(),
                failureRate = metrics.failureRate,
                slowCallRate = metrics.slowCallRate,
                numberOfSuccessfulCalls = metrics.numberOfSuccessfulCalls,
                numberOfFailedCalls = metrics.numberOfFailedCalls,
                numberOfSlowCalls = metrics.numberOfSlowCalls,
                numberOfNotPermittedCalls = metrics.numberOfNotPermittedCalls.toInt()
            )
        }
    }

    fun forceOpenCircuitBreaker(name: String) {
        circuitBreakerRegistry.circuitBreaker(name).transitionToOpenState()
        logger.warn("Circuit breaker '{}' manually transitioned to OPEN state", name)
    }

    fun resetCircuitBreaker(name: String) {
        circuitBreakerRegistry.circuitBreaker(name).reset()
        logger.info("Circuit breaker '{}' reset to CLOSED state", name)
    }

    private fun sendAlert(circuitBreakerName: String, message: String) {
        logger.error("ALERT [{}]: {}", circuitBreakerName, message)

    }
}

data class CircuitBreakerStatus(
    val name: String,
    val state: String,
    val failureRate: Float,
    val slowCallRate: Float,
    val numberOfSuccessfulCalls: Int,
    val numberOfFailedCalls: Int,
    val numberOfSlowCalls: Int,
    val numberOfNotPermittedCalls: Int
)