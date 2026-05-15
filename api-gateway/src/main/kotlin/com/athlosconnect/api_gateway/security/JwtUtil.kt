package com.athlosconnect.api_gateway.security

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.security.Key
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtUtil {

    private val logger = LoggerFactory.getLogger(JwtUtil::class.java)

    @Value("\${jwt.secret}")
    private lateinit var secretString: String

    private val secretKey: SecretKey by lazy {
        try {
            val keyBytes = Base64.getDecoder().decode(secretString.trim())
            Keys.hmacShaKeyFor(keyBytes)
        } catch (e: Exception) {
            val rawBytes = secretString.toByteArray(Charsets.UTF_8)
            Keys.hmacShaKeyFor(rawBytes)
        }
    }

    fun validateToken(token: String): Boolean {
        return try {
            logger.info("Token to validate: $token")
            logger.info("Secret Key Length: ${secretString.length}")
            logger.info("Secret Key (first 10 chars): ${secretString.take(10)}")

            Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
            true
        } catch (e: Exception) {
            logger.info("Token validation failed: ${e.message}")
            false
        }
    }

    fun extractUserId(token: String): String {
        val claims = extractAllClaims(token)
        logger.info("User ID is: $claims")
        return claims["id"].toString()
    }

    fun extractRoles(token: String): String {
        val claims = extractAllClaims(token)
        @Suppress("UNCHECKED_CAST")
        val roles = claims["roles"] as List<String>?
        logger.info("Roles is: $roles")
        return roles?.joinToString(",") ?: ""
    }

    fun extractUsername(token: String): String {
        return extractClaim(token, Claims::getSubject)
    }

    fun <T> extractClaim(token: String, claimsResolver: (Claims) -> T): T {
        val claims = extractAllClaims(token)
        return claimsResolver(claims)
    }

    private fun extractAllClaims(token: String): Claims {
        return Jwts.parserBuilder()
            .setSigningKey(secretKey)
            .build()
            .parseClaimsJws(token)
            .body
    }
}