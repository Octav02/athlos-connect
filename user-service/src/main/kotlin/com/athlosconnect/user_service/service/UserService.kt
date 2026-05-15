package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.dto.AuthResponse
import com.athlosconnect.user_service.dto.CreateUserRequest
import com.athlosconnect.user_service.dto.LoginRequest
import com.athlosconnect.user_service.dto.UpdateUserRequest
import com.athlosconnect.user_service.dto.UserResponse
import com.athlosconnect.user_service.model.User
import com.athlosconnect.user_service.repository.UserRepository
import com.athlosconnect.user_service.security.JwtUtil
import org.slf4j.LoggerFactory
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtUtil: JwtUtil,
    private val authenticationManager: AuthenticationManager
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun registerUser(request: CreateUserRequest): UserResponse {
        logger.info("Attempting to register new user with email: {}", request.email)

        if (userRepository.existsByEmail(request.email)) {
            logger.warn("Registration failed: Email already in use: {}", request.email)
            throw IllegalArgumentException("Email already in use")
        }

        val user = User(
            email = request.email,
            password = passwordEncoder.encode(request.password),
            firstName = request.firstName,
            lastName = request.lastName,
            profilePictureUrl = request.profilePictureUrl
        )

        val savedUser = userRepository.save(user)
        logger.info("User registered successfully with ID: {}", savedUser.id)
        return mapToUserResponse(savedUser)
    }

    fun loginUser(request: LoginRequest): AuthResponse {
        logger.info("Login attempt for user: {}", request.email)

        try {
            val authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken(request.email, request.password)
            )
            logger.debug("Authentication successful for user: {}", request.email)

            val user = userRepository.findByEmail(request.email)
                .orElseThrow { UsernameNotFoundException("User not found with email: ${request.email}") }

            val token = jwtUtil.generateToken(user)
            logger.info("Login successful for user: {}", request.email)

            return AuthResponse(
                token = token,
                user = mapToUserResponse(user)
            )
        } catch (e: Exception) {
            logger.error("Login failed for user: {}", request.email, e)
            throw e
        }
    }

    fun getUserById(id: Long): UserResponse {
        logger.debug("Fetching user with ID: {}", id)

        val user = userRepository.findById(id)
            .orElseThrow {
                logger.warn("User not found with ID: {}", id)
                NoSuchElementException("User not found with id: $id")
            }

        logger.debug("Retrieved user: {}", user.email)
        return mapToUserResponse(user)
    }

    @Transactional
    fun updateUser(id: Long, request: UpdateUserRequest): UserResponse {
        logger.info("Updating user with ID: {}", id)

        val user = userRepository.findById(id)
            .orElseThrow {
                logger.warn("Cannot update: User not found with ID: {}", id)
                NoSuchElementException("User not found with id: $id")
            }

        val updatedUser = user.copy(
            firstName = request.firstName ?: user.firstName,
            lastName = request.lastName ?: user.lastName,
            profilePictureUrl = request.profilePictureUrl ?: user.profilePictureUrl,
            updatedAt = LocalDateTime.now()
        )

        val result = userRepository.save(updatedUser)
        logger.info("User updated successfully: {}", id)
        return mapToUserResponse(result)
    }

    private fun mapToUserResponse(user: User): UserResponse {
        return UserResponse(
            id = user.id!!,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            profilePictureUrl = user.profilePictureUrl,
            createdAt = user.createdAt
        )
    }
}