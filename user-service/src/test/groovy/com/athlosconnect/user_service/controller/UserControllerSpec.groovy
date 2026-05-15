package com.athlosconnect.user_service.controller

import com.athlosconnect.user_service.dto.AuthResponse
import com.athlosconnect.user_service.dto.CreateUserRequest
import com.athlosconnect.user_service.dto.LoginRequest
import com.athlosconnect.user_service.dto.UpdateUserRequest
import com.athlosconnect.user_service.dto.UserResponse
import com.athlosconnect.user_service.service.UserService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.BadCredentialsException
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class UserControllerSpec extends Specification {

    UserService userService = Mock()

    @Subject
    UserController userController

    def testEmail = "test@example.com"
    def testPassword = "password123"
    def testFirstName = "John"
    def testLastName = "Doe"
    def testId = 1L
    def testToken = "jwt-token"
    def now = LocalDateTime.now()

    def setup() {
        userController = new UserController(userService)
    }

    def "should register user successfully"() {
        given: "a valid user registration request"
        def request = new CreateUserRequest(
                testEmail,
                testPassword,
                testFirstName,
                testLastName,
                null
        )

        and: "the service will return a user response"
        def userResponse = new UserResponse(
                testId,
                testEmail,
                testFirstName,
                testLastName,
                null,
                now
        )
        userService.registerUser(request) >> userResponse

        when: "registering a user"
        def response = userController.registerUser(request)

        then: "the response status should be CREATED"
        response.statusCode == HttpStatus.CREATED

        and: "the response body should contain the user details"
        response.body.id == testId
        response.body.email == testEmail
        response.body.firstName == testFirstName
        response.body.lastName == testLastName
    }

    def "should handle exception when registering with existing email"() {
        given: "a registration request"
        def request = new CreateUserRequest(
                testEmail,
                testPassword,
                testFirstName,
                testLastName,
                null
        )

        and: "the service will throw an exception"
        userService.registerUser(request) >> { throw new IllegalArgumentException("Email already in use") }

        when: "registering a user"
        userController.registerUser(request)

        then: "an exception is thrown"
        def e = thrown(IllegalArgumentException)
        e.message == "Email already in use"
    }

    def "should login user successfully"() {
        given: "a valid login request"
        def request = new LoginRequest(
                testEmail,
                testPassword
        )

        and: "the service will return an auth response"
        def userResponse = new UserResponse(
                testId,
                testEmail,
                testFirstName,
                testLastName,
                null,
                now
        )
        def authResponse = new AuthResponse(
                testToken,
                userResponse
        )
        userService.loginUser(request) >> authResponse

        when: "logging in"
        def response = userController.loginUser(request)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain token and user details"
        response.body.token == testToken
        response.body.user.id == testId
        response.body.user.email == testEmail
    }

    def "should handle authentication failure during login"() {
        given: "a login request"
        def request = new LoginRequest(
                testEmail,
                "wrong-password"
        )

        and: "the service will throw an authentication exception"
        userService.loginUser(request) >> { throw new BadCredentialsException("Invalid credentials") }

        when: "logging in"
        userController.loginUser(request)

        then: "an exception is thrown"
        thrown(BadCredentialsException)
    }

    def "should get user by id successfully"() {
        given: "a user exists"
        def userResponse = new UserResponse(
                testId,
                testEmail,
                testFirstName,
                testLastName,
                null,
                now
        )
        userService.getUserById(testId) >> userResponse

        when: "getting user by id"
        def response = userController.getUser(testId)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain user details"
        response.body.id == testId
        response.body.email == testEmail
        response.body.firstName == testFirstName
        response.body.lastName == testLastName
    }

    def "should handle user not found"() {
        given: "user doesn't exist"
        userService.getUserById(99L) >> { throw new NoSuchElementException("User not found with id: 99") }

        when: "getting a non-existent user"
        userController.getUser(99L)

        then: "an exception is thrown"
        thrown(NoSuchElementException)
    }

    def "should update user successfully"() {
        given: "an update request"
        def request = new UpdateUserRequest(
                "Jane",
                "Smith",
                "http://example.com/image.jpg"
        )

        and: "the service will return an updated user"
        def updatedUser = new UserResponse(
                testId,
                testEmail,
                "Jane",
                "Smith",
                "http://example.com/image.jpg",
                now
        )
        userService.updateUser(testId, request) >> updatedUser

        when: "updating a user"
        def response = userController.updateUser(testId, request)

        then: "the response status should be OK"
        response.statusCode == HttpStatus.OK

        and: "the response body should contain updated user details"
        response.body.id == testId
        response.body.email == testEmail
        response.body.firstName == "Jane"
        response.body.lastName == "Smith"
        response.body.profilePictureUrl == "http://example.com/image.jpg"
    }

    def "should handle exception when updating non-existent user"() {
        given: "an update request"
        def request = new UpdateUserRequest(
                "Jane",
                "Smith",
                "http://example.com/image.jpg"
        )

        and: "the service will throw an exception"
        userService.updateUser(99L, request) >> { throw new NoSuchElementException("User not found with id: 99") }

        when: "updating a non-existent user"
        userController.updateUser(99L, request)

        then: "an exception is thrown"
        thrown(NoSuchElementException)
    }
}