package com.athlosconnect.user_service.service

import com.athlosconnect.user_service.repository.UserRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class CustomUserDetailsService(private val userRepository: UserRepository) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val user = userRepository.findByEmail(username)
            .orElseThrow { UsernameNotFoundException("User not found with email: $username") }

        val authorities = user.roles.map { role ->
            SimpleGrantedAuthority("ROLE_${role.name}")
        }

        return User(
            user.email,
            user.password,
            user.active,
            true,
            true,
            true,
            authorities
        )
    }
}