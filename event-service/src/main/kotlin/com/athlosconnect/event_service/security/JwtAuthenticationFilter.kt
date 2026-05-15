package com.athlosconnect.event_service.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.User
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthenticationFilter(
    private val jwtUtil: JwtUtil
) : OncePerRequestFilter() {

    private val logger = LoggerFactory.getLogger(JwtAuthenticationFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val path = request.requestURI

        logger.debug("==== EVENT SERVICE AUTH DEBUG ====")
        logger.debug("Processing request: $path")

        val userId = request.getHeader("X-User-Id")
        val userRoles = request.getHeader("X-User-Roles")

        logger.debug("Gateway headers present: X-User-Id=$userId, X-User-Roles=$userRoles")

        if (userId != null && userRoles != null) {
            logger.debug("Found gateway headers - userId: $userId, roles: $userRoles")
            try {
                val authorities = userRoles.split(",")
                    .map { SimpleGrantedAuthority(it.trim()) }

                val authentication = UsernamePasswordAuthenticationToken(userId, null, authorities)
                authentication.details = WebAuthenticationDetailsSource().buildDetails(request)
                SecurityContextHolder.getContext().authentication = authentication

                logger.debug("Authentication set from gateway headers")
                filterChain.doFilter(request, response)
                return
            } catch (e: Exception) {
                logger.error("Error processing gateway headers", e)
            }
        }

        val authHeader = request.getHeader("Authorization")

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response)
            return
        }

        try {
            val jwt = authHeader.substring(7)
            val username = jwtUtil.extractUsername(jwt)
            val userId = jwtUtil.extractUserId(jwt).toString()
            val roles = jwtUtil.extractRoles(jwt)

            if (SecurityContextHolder.getContext().authentication == null) {
                val authorities = roles.map { SimpleGrantedAuthority(it) }
                val userDetails = User.builder()
                    .username(userId)
                    .password("")
                    .authorities(authorities)
                    .build()

                val authToken = UsernamePasswordAuthenticationToken(
                    userDetails, null, authorities
                )
                authToken.details = WebAuthenticationDetailsSource().buildDetails(request)
                SecurityContextHolder.getContext().authentication = authToken
                logger.debug("JWT authentication successful for user ID: $userId")
            }
        } catch (e: Exception) {
            logger.error("Error processing JWT token", e)
        }

        filterChain.doFilter(request, response)
    }
}