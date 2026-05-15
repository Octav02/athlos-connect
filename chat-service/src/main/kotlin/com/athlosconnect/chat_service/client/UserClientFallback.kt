package com.athlosconnect.chat_service.client

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class UserClientFallback : UserClient {

    private val logger = LoggerFactory.getLogger(UserClientFallback::class.java)

    override fun getById(id: Long): UserResponse {
        logger.warn("Circuit breaker activated: Falling back for user ID: {}", id)

        return UserResponse(
            id = id,
            email = "unavailable@system.local",
            firstName = "User",
            lastName = "$id",
            profilePictureUrl = null,
            createdAt = LocalDateTime.now()
        )
    }
}

@Component
class UserClientFallbackFactory(
    private val userClientFallback: UserClientFallback
) : org.springframework.cloud.openfeign.FallbackFactory<UserClient> {

    private val logger = LoggerFactory.getLogger(UserClientFallbackFactory::class.java)

    override fun create(cause: Throwable): UserClient {
        logger.error("UserClient fallback triggered due to: {}", cause.message, cause)

        return when (cause) {
            is feign.FeignException.ServiceUnavailable -> ServiceUnavailableFallback()
            is feign.FeignException.TooManyRequests -> RateLimitedFallback()
            else -> userClientFallback
        }
    }

    inner class ServiceUnavailableFallback : UserClient {
        override fun getById(id: Long): UserResponse {
            logger.warn("User service is unavailable, returning cached response for user: {}", id)

            return UserResponse(
                id = id,
                email = "service.unavailable@system.local",
                firstName = "Service",
                lastName = "Unavailable",
                profilePictureUrl = null,
                createdAt = LocalDateTime.now()
            )
        }
    }

    inner class RateLimitedFallback : UserClient {
        override fun getById(id: Long): UserResponse {
            logger.warn("Rate limit exceeded for user service, returning minimal response for user: {}", id)

            return UserResponse(
                id = id,
                email = "rate.limited@system.local",
                firstName = "Rate",
                lastName = "Limited",
                profilePictureUrl = null,
                createdAt = LocalDateTime.now()
            )
        }
    }
}