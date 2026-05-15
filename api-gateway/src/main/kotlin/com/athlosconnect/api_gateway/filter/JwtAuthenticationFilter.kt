package com.athlosconnect.api_gateway.filter

import com.athlosconnect.api_gateway.security.JwtUtil
import org.slf4j.LoggerFactory
import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.core.Ordered
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.server.reactive.ServerHttpRequest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.ReactiveSecurityContextHolder
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.web.server.context.ServerSecurityContextRepository
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

@Component
class JwtAuthenticationFilter(
    private val jwtUtil: JwtUtil,
    private val securityContextRepository: ServerSecurityContextRepository = WebSessionServerSecurityContextRepository()
) : GlobalFilter, Ordered {
    private val logger = LoggerFactory.getLogger(JwtAuthenticationFilter::class.java)

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE + 10

    override fun filter(exchange: ServerWebExchange, chain: GatewayFilterChain): Mono<Void> {
        val request = exchange.request
        val path = request.path.value()
        val method = request.method.name()

        logger.error("FULL REQUEST DETAILS:")
        logger.error("Path: $path")
        logger.error("Method: $method")
        logger.error("Full Headers: ${request.headers}")

        val authHeader = request.headers.getFirst(HttpHeaders.AUTHORIZATION)
        logger.error("Authorization Header: $authHeader")

        val excludedPaths = listOf(
            "/api/users/register",
            "/api/users/login",
            "/api/users/search",
            "/actuator/**"
        )

        if (excludedPaths.any { path.startsWith(it) } || method == "OPTIONS") {
            return chain.filter(exchange)
        }

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.error("Missing or invalid Authorization header")
            return handleUnauthorized(exchange)
        }

        val token = authHeader.substring(7)
        logger.error("Token extracted, first 10 chars: ${token.take(10)}...")

        return try {
            if (!jwtUtil.validateToken(token)) {
                logger.error("Invalid token")
                handleUnauthorized(exchange)
            } else {
                val userId = jwtUtil.extractUserId(token)
                val roles = jwtUtil.extractRoles(token)

                logger.info("Authenticated user $userId with roles $roles")

                val authorities = roles.split(",")
                    .filter { it.isNotEmpty() }
                    .map { SimpleGrantedAuthority("ROLE_$it") }

                val authToken = UsernamePasswordAuthenticationToken(userId, null, authorities)

                val securityContext = SecurityContextImpl(authToken)

                securityContextRepository.save(exchange, securityContext)
                    .then(Mono.defer {
                        val mutatedRequest: ServerHttpRequest = exchange.request.mutate()
                            .header("X-User-Id", userId)
                            .header("X-User-Roles", roles)
                            .build()

                        val mutatedExchange = exchange.mutate()
                            .request(mutatedRequest)
                            .build()

                        securityContextRepository.save(exchange, securityContext)
                            .then(
                                chain.filter(exchange)
                                    .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(securityContext)))
                            )
                    })
            }
        } catch (e: Exception) {
            logger.error("Authentication error", e)
            handleUnauthorized(exchange)
        }
    }

    private fun handleUnauthorized(exchange: ServerWebExchange): Mono<Void> {
        logger.error("Unauthorized access attempt")
        val response = exchange.response
        response.statusCode = HttpStatus.UNAUTHORIZED
        return response.setComplete()
    }
}