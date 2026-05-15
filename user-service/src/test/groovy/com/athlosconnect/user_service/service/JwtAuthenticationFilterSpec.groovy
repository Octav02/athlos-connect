package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.security.JwtAuthenticationFilter
import com.athlosconnect.user_service.security.JwtUtil
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import spock.lang.Specification

class JwtAuthenticationFilterSpec extends Specification {

    JwtUtil jwtUtil = Mock()
    UserDetailsService userDetailsService = Mock()

    JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, userDetailsService)

    HttpServletRequest request = Mock()
    HttpServletResponse response = Mock()
    FilterChain filterChain = Mock()

    def setup() {
        SecurityContextHolder.clearContext()
    }

    def "should skip authentication when no Authorization header"() {
        when:
        filter.doFilterInternal(request, response, filterChain)

        then:
        1 * request.getHeader("Authorization") >> null
        1 * filterChain.doFilter(request, response)
        0 * jwtUtil._
        0 * userDetailsService._
    }

    def "should skip authentication when Authorization header doesn't start with Bearer"() {
        when:
        filter.doFilterInternal(request, response, filterChain)

        then:
        1 * request.getHeader("Authorization") >> "Basic abc123"
        1 * filterChain.doFilter(request, response)
        0 * jwtUtil._
        0 * userDetailsService._
    }

    def "should authenticate user when token is valid"() {
        given:
        def token = "valid-jwt-token"
        def email = "user@example.com"
        def userDetails = Mock(UserDetails)

        when:
        filter.doFilterInternal(request, response, filterChain)

        then:
        1 * request.getHeader("Authorization") >> "Bearer $token"
        1 * jwtUtil.extractUsername(token) >> email
        1 * userDetailsService.loadUserByUsername(email) >> userDetails
        1 * jwtUtil.validateToken(token, userDetails) >> true
        1 * request.getRemoteAddr() >> "127.0.0.1"
        1 * filterChain.doFilter(request, response)

        and:
        SecurityContextHolder.getContext().authentication != null
    }

    def "should not authenticate when token is invalid"() {
        given:
        def token = "invalid-jwt-token"
        def email = "user@example.com"
        def userDetails = Mock(UserDetails)

        when:
        filter.doFilterInternal(request, response, filterChain)

        then:
        1 * request.getHeader("Authorization") >> "Bearer $token"
        1 * jwtUtil.extractUsername(token) >> email
        1 * userDetailsService.loadUserByUsername(email) >> userDetails
        1 * jwtUtil.validateToken(token, userDetails) >> false
        1 * filterChain.doFilter(request, response)

        and:
        SecurityContextHolder.getContext().authentication == null
    }
}