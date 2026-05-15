package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.model.Role
import com.athlosconnect.user_service.model.User
import com.athlosconnect.user_service.repository.UserRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UsernameNotFoundException
import spock.lang.Specification

import java.time.LocalDateTime

class CustomUserDetailsServiceSpec extends Specification {

    UserRepository userRepository = Mock()
    CustomUserDetailsService userDetailsService = new CustomUserDetailsService(userRepository)

    def "should load user by username successfully"() {
        given:
        def email = "test@example.com"

        def testEmail = "test@example.com"
        def testPassword = "password123"
        def encodedPassword = "encodedPassword"
        def testFirstName = "John"
        def testLastName = "Doe"
        def testId = 1L
        def testToken = "jwt-token"
        def role = Role.USER
        def now = LocalDateTime.now()

        def testUser = new User(
                testId,
                testEmail,
                encodedPassword,
                testFirstName,
                testLastName,
                null,
                [role] as Set,
                now,
                now,
                true
        )

        when:
        def result = userDetailsService.loadUserByUsername(email)

        then:
        1 * userRepository.findByEmail(email) >> Optional.of(testUser)

        and:
        result.username == email
        result.password == "encodedPassword"
        result.isEnabled()
        result.authorities.contains(new SimpleGrantedAuthority("ROLE_USER"))
    }

    def "should throw exception when user not found"() {
        given:
        def email = "nonexistent@example.com"

        when:
        userDetailsService.loadUserByUsername(email)

        then:
        1 * userRepository.findByEmail(email) >> Optional.empty()
        thrown(UsernameNotFoundException)
    }
}