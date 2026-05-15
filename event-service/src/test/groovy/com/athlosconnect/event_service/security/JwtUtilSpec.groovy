package com.athlosconnect.event_service.security


import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import spock.lang.Specification

class JwtUtilSpec extends Specification {
    def jwtUtil = new JwtUtil()

    def setup() {
        def key = Base64.getEncoder().encodeToString('secret123456789012345678901234567890'.bytes)
        jwtUtil.@secretString = key
    }

    private String createToken(Long id, String username, List<String> roles) {
        return Jwts.builder()
            .setSubject(username)
            .claim('id', id)
            .claim('roles', roles)
            .setExpiration(new Date(System.currentTimeMillis() + 3600000))
            .signWith(SignatureAlgorithm.HS256, Base64.getDecoder().decode(jwtUtil.@secretString))
            .compact()
    }

    def 'extractUsername and userId work'() {
        given:
        def token = createToken(5L, 'user', ['ROLE_USER'])

        expect:
        jwtUtil.extractUsername(token) == 'user'
        jwtUtil.extractUserId(token) == 5L
        jwtUtil.extractRoles(token) == ['ROLE_USER']
    }

    def 'validateToken validates by username'() {
        given:
        def token = createToken(3L, '3', ['ROLE_USER'])
        def user = [getUsername:{ '3' }] as org.springframework.security.core.userdetails.UserDetails

        expect:
        jwtUtil.validateToken(token, user)
    }
}
