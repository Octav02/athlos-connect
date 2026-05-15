package com.athlosconnect.user_service.controller

import com.athlosconnect.user_service.dto.*
import com.athlosconnect.user_service.service.UserService
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/users")
class UserController(private val userService: UserService) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @PostMapping("/register")
    fun registerUser(@Valid @RequestBody request: CreateUserRequest): ResponseEntity<UserResponse> {
        logger.info("Received registration request for email: {}", request.email)
        try {
            val user = userService.registerUser(request)
            logger.info("User registration successful for ID: {}", user.id)
            return ResponseEntity.status(HttpStatus.CREATED).body(user)
        } catch (e: Exception) {
            logger.error("User registration failed for email: {}", request.email, e)
            throw e
        }
    }

    @PostMapping("/login")
    fun loginUser(@Valid @RequestBody request: LoginRequest): ResponseEntity<AuthResponse> {
        logger.info("Received login request for user: {}", request.email)
        try {
            val authResponse = userService.loginUser(request)
            logger.info("User login successful: {}", request.email)
            return ResponseEntity.ok(authResponse)
        } catch (e: Exception) {
            logger.error("User login failed: {}", request.email, e)
            throw e
        }
    }

    @GetMapping("/{id}")
    fun getUser(@PathVariable id: Long): ResponseEntity<UserResponse> {
        logger.info("Received request to get user with ID: {}", id)
        try {
            val user = userService.getUserById(id)
            logger.debug("Retrieved user data for ID: {}", id)
            return ResponseEntity.ok(user)
        } catch (e: Exception) {
            logger.error("Failed to retrieve user with ID: {}", id, e)
            throw e
        }
    }

    @PutMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest
    ): ResponseEntity<UserResponse> {
        logger.info("Received request to update user with ID: {}", id)
        try {
            val updatedUser = userService.updateUser(id, request)
            logger.info("Successfully updated user with ID: {}", id)
            return ResponseEntity.ok(updatedUser)
        } catch (e: Exception) {
            logger.error("Failed to update user with ID: {}", id, e)
            throw e
        }
    }
}