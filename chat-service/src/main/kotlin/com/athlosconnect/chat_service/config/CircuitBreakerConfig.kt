package com.athlosconnect.chat_service.config

import feign.Feign
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import io.github.resilience4j.core.registry.EntryAddedEvent
import io.github.resilience4j.core.registry.EntryRemovedEvent
import io.github.resilience4j.core.registry.EntryReplacedEvent
import io.github.resilience4j.core.registry.RegistryEventConsumer
import io.github.resilience4j.feign.FeignDecorators
import io.github.resilience4j.feign.Resilience4jFeign
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
class CircuitBreakerConfig {

    private val logger = LoggerFactory.getLogger(CircuitBreakerConfig::class.java)

    @Bean
    fun customCircuitBreakerConfig(): CircuitBreakerConfig {
        return CircuitBreakerConfig.custom()
            .failureRateThreshold(50f)
            .waitDurationInOpenState(Duration.ofSeconds(30))
            .permittedNumberOfCallsInHalfOpenState(5)
            .slidingWindowSize(10)
            .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
            .minimumNumberOfCalls(5)
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            .recordExceptions(
                Exception::class.java,
                RuntimeException::class.java,
                feign.FeignException::class.java
            )
            .ignoreExceptions(
                IllegalArgumentException::class.java,
                IllegalStateException::class.java
            )
            .slowCallRateThreshold(80f)
            .slowCallDurationThreshold(Duration.ofSeconds(3))
            .build()
    }

    @Bean
    fun circuitBreakerRegistry(customConfig: CircuitBreakerConfig): CircuitBreakerRegistry {
        val registry = CircuitBreakerRegistry.of(customConfig)

        registry.eventPublisher
            .onEntryAdded(entryAddedEventConsumer())
            .onEntryRemoved(entryRemovedEventConsumer())
            .onEntryReplaced(entryReplacedEventConsumer())

        return registry
    }


    @Bean
    fun userServiceCircuitBreaker(registry: CircuitBreakerRegistry): CircuitBreaker {
        val circuitBreaker = registry.circuitBreaker("user-service")

        circuitBreaker.eventPublisher
            .onStateTransition { event ->
                logger.warn(
                    "Circuit Breaker 'user-service' state transition: {} -> {}",
                    event.stateTransition.fromState,
                    event.stateTransition.toState
                )
            }
            .onFailureRateExceeded { event ->
                logger.error(
                    "Circuit Breaker 'user-service' failure rate exceeded: {}%",
                    event.failureRate
                )
            }
            .onCallNotPermitted { event ->
                logger.warn(
                    "Circuit Breaker 'user-service' call not permitted"
                )
            }
            .onError { event ->
                logger.error(
                    "Circuit Breaker 'user-service' recorded error: {}",
                    event.throwable?.message
                )
            }
            .onSuccess { event ->
                logger.debug(
                    "Circuit Breaker 'user-service' recorded successful call"
                )
            }

        return circuitBreaker
    }

    @Bean
    fun feignBuilder(circuitBreaker: CircuitBreaker): Feign.Builder {
        val decorators = FeignDecorators.builder()
            .withCircuitBreaker(circuitBreaker)
            .build()

        return Resilience4jFeign.builder(decorators)
    }

    private fun entryAddedEventConsumer(): (EntryAddedEvent<CircuitBreaker>) -> Unit {
        return { event ->
            logger.info("Circuit breaker '{}' added to registry", event.addedEntry.name)
        }
    }

    private fun entryRemovedEventConsumer(): (EntryRemovedEvent<CircuitBreaker>) -> Unit {
        return { event ->
            logger.info("Circuit breaker '{}' removed from registry", event.removedEntry.name)
        }
    }

    private fun entryReplacedEventConsumer(): (EntryReplacedEvent<CircuitBreaker>) -> Unit {
        return { event ->
            logger.info("Circuit breaker '{}' replaced in registry", event.newEntry.name)
        }
    }

}