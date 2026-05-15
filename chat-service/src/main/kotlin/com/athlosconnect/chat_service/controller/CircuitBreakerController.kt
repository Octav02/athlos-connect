package com.athlosconnect.chat_service.controller

import com.athlosconnect.chat_service.service.CircuitBreakerMonitorService
import com.athlosconnect.chat_service.service.CircuitBreakerStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/circuit-breaker")
@PreAuthorize("hasRole('ADMIN')")
class CircuitBreakerController(
    private val monitorService: CircuitBreakerMonitorService
) {

    @GetMapping("/status")
    fun getCircuitBreakerStatus(): ResponseEntity<Map<String, CircuitBreakerStatus>> {
        return ResponseEntity.ok(monitorService.getCircuitBreakerStatus())
    }

    @PostMapping("/{name}/force-open")
    fun forceOpenCircuitBreaker(@PathVariable name: String): ResponseEntity<Map<String, String>> {
        monitorService.forceOpenCircuitBreaker(name)
        return ResponseEntity.ok(mapOf(
            "message" to "Circuit breaker '$name' forced to OPEN state",
            "warning" to "This is for testing only! Circuit will auto-transition to HALF_OPEN after configured wait duration"
        ))
    }

    @PostMapping("/{name}/reset")
    fun resetCircuitBreaker(@PathVariable name: String): ResponseEntity<Map<String, String>> {
        monitorService.resetCircuitBreaker(name)
        return ResponseEntity.ok(mapOf(
            "message" to "Circuit breaker '$name' reset to CLOSED state"
        ))
    }
}