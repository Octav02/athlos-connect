package com.athlosconnect.user_service.security

import com.athlosconnect.user_service.model.User
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.stereotype.Component
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtUtil {

    private val logger = LoggerFactory.getLogger(JwtUtil::class.java)

    @Value("\${jwt.secret}")
    private lateinit var secretString: String

    @Value("\${jwt.expiration}")
    private val jwtExpiration: Long = 0

    private val secretKey: SecretKey by lazy {
        try {
            val keyBytes = Base64.getDecoder().decode(secretString.trim())
            Keys.hmacShaKeyFor(keyBytes)
        } catch (e: Exception) {
            val rawBytes = secretString.toByteArray(Charsets.UTF_8)
            Keys.hmacShaKeyFor(rawBytes)
        }
    }
    fun generateToken(user: User): String {
        val claims = hashMapOf<String, Any>()
        claims["id"] = user.id!!
        claims["roles"] = user.roles.map { it.name }

        return createToken(claims, user.email)
    }

    private fun createToken(claims: Map<String, Any>, subject: String): String {
        return Jwts.builder()
            .setClaims(claims)
            .setSubject(subject)
            .setIssuedAt(Date(System.currentTimeMillis()))
            .setExpiration(Date(System.currentTimeMillis() + jwtExpiration))
            .signWith(secretKey, SignatureAlgorithm.HS256)
            .compact()
    }

    fun validateToken(token: String, userDetails: UserDetails): Boolean {
        val username = extractUsername(token)
        return (username == userDetails.username && !isTokenExpired(token))
    }

    fun extractUsername(token: String): String {
        return extractClaim(token, Claims::getSubject)
    }

    fun extractUserId(token: String): Long {
        return extractAllClaims(token)["id"] as Long
    }

    fun extractExpiration(token: String): Date {
        return extractClaim(token, Claims::getExpiration)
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

    private fun isTokenExpired(token: String): Boolean {
        return extractExpiration(token).before(Date())
    }
}