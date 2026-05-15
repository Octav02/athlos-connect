package com.athlosconnect.chat_service.client

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import java.time.LocalDateTime

@FeignClient(
    name = "user-service",
    url = "http://user-service:8081",
    fallbackFactory = UserClientFallbackFactory::class,
    configuration = [UserClientConfiguration::class]
)
interface UserClient {

    @GetMapping("/api/users/{id}")
    @CircuitBreaker(name = "user-service", fallbackMethod = "getByIdFallback")
    fun getById(@PathVariable("id") id: Long): UserResponse
}

data class UserResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val profilePictureUrl: String?,
    val createdAt: LocalDateTime
)