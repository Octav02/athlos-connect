package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.dto.CreateUserRequest
import com.athlosconnect.user_service.dto.LoginRequest
import com.athlosconnect.user_service.dto.UpdateUserRequest
import com.athlosconnect.user_service.model.User
import com.athlosconnect.user_service.repository.UserRepository
import com.athlosconnect.user_service.security.JwtUtil
import com.athlosconnect.user_service.service.UserService
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.password.PasswordEncoder
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime
import java.util.Optional

class UserServiceSpec extends Specification {

    UserRepository userRepository = Mock()
    PasswordEncoder passwordEncoder = Mock()
    JwtUtil jwtUtil = Mock()
    AuthenticationManager authenticationManager = Mock()

    @Subject
    UserService userService = new UserService(
            userRepository, passwordEncoder, jwtUtil, authenticationManager
    )

    def testEmail = "test@example.com"
    def testPassword = "password123"
    def encodedPassword = "encodedPassword"
    def testFirstName = "John"
    def testLastName = "Doe"
    def testId = 1L
    def testToken = "jwt-token"
    def now = LocalDateTime.now()

    def testUser = new User(
            testId,
            testEmail,
            encodedPassword,
            testFirstName,
            testLastName,
            null,
            [] as Set,
            now,
            now,
            true
    )

    def "should register new user successfully"() {
        given: "a registration request"
        def request = new CreateUserRequest(
                testEmail,
                testPassword,
                testFirstName,
                testLastName,
                null
        )

        and: "email is not already in use"
        userRepository.existsByEmail(testEmail) >> false

        and: "password will be encoded"
        passwordEncoder.encode(testPassword) >> encodedPassword

        and: "user repository will save user"
        userRepository.save(_ as User) >> testUser

        when: "registering a user"
        def result = userService.registerUser(request)

        then: "the result should contain correct user data"
        result != null
        result.id == testId
        result.email == testEmail
        result.firstName == testFirstName
        result.lastName == testLastName
        result.profilePictureUrl == null
        result.createdAt == now
    }

    def "should throw exception when registering with existing email"() {
        given: "a registration request with existing email"
        def request = new CreateUserRequest(testEmail, testPassword, testFirstName, testLastName, null)

        and: "email is already in use"
        userRepository.existsByEmail(testEmail) >> true

        when: "registering a user"
        userService.registerUser(request)

        then: "an exception is thrown"
        thrown(IllegalArgumentException)
    }

    def "should throw exception when error occurs during user registration save"() {
        given: "a registration request"
        def request = new CreateUserRequest(testEmail, testPassword, testFirstName, testLastName, null)

        and: "email is not already in use"
        userRepository.existsByEmail(testEmail) >> false

        and: "password will be encoded"
        passwordEncoder.encode(testPassword) >> encodedPassword

        and: "save operation will fail"
        userRepository.save(_ as User) >> { User user ->
            throw new RuntimeException("Database error")
        }

        when: "registering a user"
        userService.registerUser(request)

        then: "the exception is propagated"
        thrown(RuntimeException)
    }

    def "should login user successfully"() {
        given: "a login request"
        def request = new LoginRequest(testEmail, testPassword)

        and: "authentication will succeed"
        Authentication authentication = Mock()
        authenticationManager.authenticate(_ as UsernamePasswordAuthenticationToken) >> authentication

        and: "user exists in repository"
        userRepository.findByEmail(testEmail) >> Optional.of(testUser)

        and: "jwt token will be generated"
        jwtUtil.generateToken(testUser) >> testToken

        when: "logging in"
        def result = userService.loginUser(request)

        then: "the result should contain token and user data"
        result != null
        result.token == testToken
        result.user.id == testId
        result.user.email == testEmail
    }

    def "should throw exception when authentication fails during login"() {
        given: "a login request"
        def request = new LoginRequest(testEmail, testPassword)

        and: "authentication will fail"
        authenticationManager.authenticate(_ as UsernamePasswordAuthenticationToken) >> {
            throw new BadCredentialsException("Invalid credentials")
        }

        when: "logging in"
        userService.loginUser(request)

        then: "the exception is propagated"
        thrown(BadCredentialsException)
    }

    def "should throw exception when user not found by email during login"() {
        given: "a login request"
        def request = new LoginRequest(testEmail, testPassword)

        and: "authentication will succeed"
        Authentication authentication = Mock()
        authenticationManager.authenticate(_ as UsernamePasswordAuthenticationToken) >> authentication

        and: "user does not exist in repository"
        userRepository.findByEmail(testEmail) >> Optional.empty()

        when: "logging in"
        userService.loginUser(request)

        then: "UsernameNotFoundException is thrown"
        thrown(UsernameNotFoundException)
    }

    def "should throw exception when token generation fails during login"() {
        given: "a login request"
        def request = new LoginRequest(testEmail, testPassword)

        and: "authentication will succeed"
        Authentication authentication = Mock()
        authenticationManager.authenticate(_ as UsernamePasswordAuthenticationToken) >> authentication

        and: "user exists in repository"
        userRepository.findByEmail(testEmail) >> Optional.of(testUser)

        and: "token generation will fail"
        jwtUtil.generateToken(testUser) >> {
            throw new RuntimeException("Token generation error")
        }

        when: "logging in"
        userService.loginUser(request)

        then: "the exception is propagated"
        thrown(RuntimeException)
    }

    def "should get user by id successfully"() {
        given: "user exists"
        userRepository.findById(testId) >> Optional.of(testUser)

        when: "getting user by id"
        def result = userService.getUserById(testId)

        then: "user data should be returned correctly"
        result != null
        result.id == testId
        result.email == testEmail
        result.firstName == testFirstName
        result.lastName == testLastName
    }

    def "should throw exception when user not found by id"() {
        given: "user does not exist"
        userRepository.findById(testId) >> Optional.empty()

        when: "getting user by id"
        userService.getUserById(testId)

        then: "an exception is thrown"
        thrown(NoSuchElementException)
    }

    def "should update user successfully"() {
        given: "update request"
        def updatedFirstName = "Jane"
        def updatedLastName = "Smith"
        def request = new UpdateUserRequest(updatedFirstName, updatedLastName, null)

        and: "user exists"
        userRepository.findById(testId) >> Optional.of(testUser)

        and: "updated user will be saved"
        def updatedUser = new User(
                testId,
                testEmail,
                encodedPassword,
                updatedFirstName,
                updatedLastName,
                null,
                [] as Set,
                now,
                now,
                true
        )
        userRepository.save(_ as User) >> updatedUser

        when: "updating user"
        def result = userService.updateUser(testId, request)

        then: "updated user data should be returned"
        result != null
        result.id == testId
        result.firstName == updatedFirstName
        result.lastName == updatedLastName
    }

    def "should throw exception when user not found during update"() {
        given: "update request"
        def updatedFirstName = "Jane"
        def updatedLastName = "Smith"
        def request = new UpdateUserRequest(updatedFirstName, updatedLastName, null)

        and: "user does not exist"
        userRepository.findById(testId) >> Optional.empty()

        when: "updating user"
        userService.updateUser(testId, request)

        then: "an exception is thrown"
        thrown(NoSuchElementException)
    }

    def "should throw exception when error occurs during user update save"() {
        given: "update request"
        def updatedFirstName = "Jane"
        def updatedLastName = "Smith"
        def request = new UpdateUserRequest(updatedFirstName, updatedLastName, null)

        and: "user exists"
        userRepository.findById(testId) >> Optional.of(testUser)

        and: "save operation will fail"
        userRepository.save(_ as User) >> { User user ->
            throw new RuntimeException("Database error")
        }

        when: "updating user"
        userService.updateUser(testId, request)

        then: "the exception is propagated"
        thrown(RuntimeException)
    }
}