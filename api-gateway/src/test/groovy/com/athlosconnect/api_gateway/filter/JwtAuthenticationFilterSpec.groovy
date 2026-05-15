package com.athlosconnect.api_gateway.filter

import com.athlosconnect.api_gateway.security.JwtUtil
import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.mock.http.server.reactive.MockServerHttpRequest
import org.springframework.mock.web.server.MockServerWebExchange
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.web.server.context.ServerSecurityContextRepository
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import spock.lang.Specification
import spock.lang.Subject

class JwtAuthenticationFilterSpec extends Specification {

    JwtUtil jwtUtil = Mock()
    ServerSecurityContextRepository securityContextRepository = Mock()
    GatewayFilterChain filterChain = Mock()

    @Subject
    JwtAuthenticationFilter filter

    def validToken = "valid.jwt.token"
    def userId = "123"
    def roles = "USER,ADMIN"

    def setup() {
        filter = new JwtAuthenticationFilter(jwtUtil, securityContextRepository)

        securityContextRepository.save(_ as ServerWebExchange, _ as SecurityContext) >> Mono.empty()
        filterChain.filter(_ as ServerWebExchange) >> Mono.empty()
    }

    def "should allow access to excluded paths without token"() {
        given: "a request to an excluded path"
        def exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users/login").build()
        )

        when: "the filter processes the request"
        def resultMono = filter.filter(exchange, filterChain)

        then: "the result completes successfully"
        StepVerifier.create(resultMono).verifyComplete()

        and: "the status is OK (not UNAUTHORIZED)"
        exchange.getResponse().getStatusCode() == null
    }

    def "should reject requests without valid token for protected paths"() {
        given: "a request to a protected path without token"
        def exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users/profile").build()
        )

        when: "the filter processes the request"
        def resultMono = filter.filter(exchange, filterChain)

        then: "the result completes successfully"
        StepVerifier.create(resultMono).verifyComplete()

        and: "the status is UNAUTHORIZED"
        exchange.getResponse().getStatusCode() == HttpStatus.UNAUTHORIZED
    }

    def "should accept requests with valid token for protected paths"() {
        given: "a request with valid token"
        def exchange = MockServerWebExchange.from(
                MockServerHttpRequest
                        .get("/api/users/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer $validToken")
                        .build()
        )

        and: "the token is valid"
        jwtUtil.validateToken(validToken) >> true
        jwtUtil.extractUserId(validToken) >> userId
        jwtUtil.extractRoles(validToken) >> roles

        when: "the filter processes the request"
        def resultMono = filter.filter(exchange, filterChain)

        then: "the result completes successfully"
        StepVerifier.create(resultMono).verifyComplete()

        and: "the status is not UNAUTHORIZED"
        exchange.getResponse().getStatusCode() == null
    }

    def "should reject requests with invalid token"() {
        given: "a request with invalid token"
        def invalidToken = "invalid.token"
        def exchange = MockServerWebExchange.from(
                MockServerHttpRequest
                        .get("/api/users/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer $invalidToken")
                        .build()
        )

        and: "token validation fails"
        jwtUtil.validateToken(invalidToken) >> false

        when: "the filter processes the request"
        def resultMono = filter.filter(exchange, filterChain)

        then: "the result completes successfully"
        StepVerifier.create(resultMono).verifyComplete()

        and: "the status is UNAUTHORIZED"
        exchange.getResponse().getStatusCode() == HttpStatus.UNAUTHORIZED
    }

    def "should handle exceptions during token validation"() {
        given: "a request with a token that throws exception during validation"
        def badToken = "exception.token"
        def exchange = MockServerWebExchange.from(
                MockServerHttpRequest
                        .get("/api/users/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer $badToken")
                        .build()
        )

        and: "token validation throws exception"
        jwtUtil.validateToken(badToken) >> { throw new RuntimeException("Token validation error") }

        when: "the filter processes the request"
        def resultMono = filter.filter(exchange, filterChain)

        then: "the result completes successfully"
        StepVerifier.create(resultMono).verifyComplete()

        and: "the status is UNAUTHORIZED"
        exchange.getResponse().getStatusCode() == HttpStatus.UNAUTHORIZED
    }
}