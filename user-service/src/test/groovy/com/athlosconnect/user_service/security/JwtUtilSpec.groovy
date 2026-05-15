package com.athlosconnect.user_service.security

import com.athlosconnect.user_service.model.Role
import com.athlosconnect.user_service.model.User
import org.springframework.security.core.userdetails.UserDetails
import spock.lang.Specification
import spock.lang.Subject

import java.lang.reflect.Field
import java.time.LocalDateTime

class JwtUtilSpec extends Specification {

    @Subject
    JwtUtil jwtUtil

    def testSecretKey = "testsecretkeytestsecretkeytestsecretkeytestsecretkey"
    def testExpiration = 3600000

    def TEST_LARGE_ID = 2147483650L

    def setup() {
        jwtUtil = new JwtUtil()

        Field secretStringField = JwtUtil.class.getDeclaredField("secretString")
        secretStringField.setAccessible(true)
        secretStringField.set(jwtUtil, Base64.getEncoder().encodeToString(testSecretKey.getBytes()))

        Field jwtExpirationField = JwtUtil.class.getDeclaredField("jwtExpiration")
        jwtExpirationField.setAccessible(true)
        jwtExpirationField.set(jwtUtil, Long.valueOf(testExpiration))
    }

    def "should generate and validate token for user"() {
        given: "a user"
        def now = LocalDateTime.now()
        def role = Role.USER
        def roles = [role] as Set
        def user = new User(
                TEST_LARGE_ID,
                "test@example.com",
                "encodedPassword",
                "John",
                "Doe",
                null,
                roles,
                now,
                now,
                true
        )

        and: "user details for validation"
        def userDetails = Mock(UserDetails)
        userDetails.getUsername() >> "test@example.com"

        def differentUserDetails = Mock(UserDetails)
        differentUserDetails.getUsername() >> "wrong@example.com"

        when: "generating a token"
        def token = jwtUtil.generateToken(user)

        then: "token should be valid"
        token != null
        !token.isEmpty()

        and: "token should validate for the correct user"
        jwtUtil.validateToken(token, userDetails) == true

        and: "token should not validate for a different user"
        jwtUtil.validateToken(token, differentUserDetails) == false
    }

    def "should extract claims from token"() {
        given: "a user and a token"
        def now = LocalDateTime.now()
        def role = Role.USER
        def roles = [role] as Set
        def user = new User(
                TEST_LARGE_ID,
                "test@example.com",
                "encodedPassword",
                "John",
                "Doe",
                null,
                roles,
                now,
                now,
                true
        )
        def token = jwtUtil.generateToken(user)

        when: "extracting claims"
        def username = jwtUtil.extractUsername(token)
        def userId = jwtUtil.extractUserId(token)
        def expiration = jwtUtil.extractExpiration(token)

        then: "extracted values should match user data"
        username == "test@example.com"
        userId == TEST_LARGE_ID
        expiration != null
        expiration.after(new Date())

        and: "expiration should be roughly the configured time from now"
        def diffInMs = expiration.time - System.currentTimeMillis()
        Math.abs(diffInMs - testExpiration) < 5000
    }
}