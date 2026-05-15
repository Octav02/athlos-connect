package com.athlosconnect.api_gateway.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import spock.lang.Specification
import spock.lang.Subject

import java.lang.reflect.Field
import java.time.LocalDateTime
import java.time.ZoneId

class JwtUtilSpec extends Specification {

    @Subject
    JwtUtil jwtUtil

    def testSecretKey = "testsecretkeytestsecretkeytestsecretkeytestsecretkey"
    def testExpiration = 3600000
    def testUserId = 1
    def testRoles = ["USER", "ADMIN"]
    def testEmail = "test@example.com"

    def setup() {
        jwtUtil = new JwtUtil()

        Field secretStringField = JwtUtil.class.getDeclaredField("secretString")
        secretStringField.setAccessible(true)
        secretStringField.set(jwtUtil, Base64.getEncoder().encodeToString(testSecretKey.getBytes()))
    }

    def "should validate a valid token"() {
        given: "a valid token"
        def token = generateValidToken()

        when: "validating the token"
        def result = jwtUtil.validateToken(token)

        then: "validation should succeed"
        result == true
    }

    def "should reject an invalid token"() {
        given: "an invalid token"
        def invalidToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyfQ.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c"

        when: "validating the token"
        def result = jwtUtil.validateToken(invalidToken)

        then: "validation should fail"
        result == false
    }

    def "should extract user ID from token"() {
        given: "a valid token with user ID"
        def token = generateValidToken()

        when: "extracting user ID"
        def userId = jwtUtil.extractUserId(token)

        then: "the correct user ID should be returned"
        userId == testUserId.toString()
    }

    def "should extract roles from token"() {
        given: "a valid token with roles"
        def token = generateValidToken()

        when: "extracting roles"
        def roles = jwtUtil.extractRoles(token)

        then: "the correct roles should be returned"
        roles == "USER,ADMIN"
    }

    def "should extract username from token"() {
        given: "a valid token with username"
        def token = generateValidToken()

        when: "extracting username"
        def username = jwtUtil.extractUsername(token)

        then: "the correct username should be returned"
        username == testEmail
    }

    private String generateValidToken() {
        def secretKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(
                Base64.getEncoder().encodeToString(testSecretKey.getBytes())
        ))

        def claims = [
                id: testUserId,
                roles: testRoles
        ]

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(testEmail)
                .setIssuedAt(new Date())
                .setExpiration(Date.from(
                        LocalDateTime.now().plusHours(1).atZone(ZoneId.systemDefault()).toInstant()
                ))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact()
    }
}