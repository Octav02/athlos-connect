package com.athlosconnect.api_gateway.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.slf4j.LoggerFactory
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.context.ServerSecurityContextRepository
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.reactive.CorsWebFilter
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource
import org.springframework.web.server.WebFilter

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {
    private val logger = LoggerFactory.getLogger(SecurityConfig::class.java)

    @Bean
    fun securityContextRepository(): ServerSecurityContextRepository {
        return WebSessionServerSecurityContextRepository()
    }

    @Bean
    fun springSecurityFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain {
        return http
            .csrf { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .logout { it.disable() }
            .authorizeExchange { exchanges ->
                exchanges
                    .pathMatchers(
                        "/api/users/register",
                        "/api/users/login",
                        "/actuator/**"
                    ).permitAll()
                    .pathMatchers("/api/users/{userId}/friends/**",
                        "/api/users/{userId}/friends",
                        "/api/users/search",
                        "/api/users/*/friends/**",
                        "/api/users/*/friends",
                        "/api/events/**",
                        "/api/chats",
                        "/api/chats/**")
                    .authenticated()
                    .anyExchange().authenticated()
            }
            .securityContextRepository(securityContextRepository())
            .exceptionHandling {
                it.authenticationEntryPoint { exchange, ex ->
                    logger.error("Authentication Entry Point: ${ex?.message}")
                    exchange.response.apply {
                        statusCode = HttpStatus.UNAUTHORIZED
                        headers.remove(HttpHeaders.WWW_AUTHENTICATE)
                    }.setComplete()
                }
            }
            .build()
    }

    @Bean
    fun loggingWebFilter(): WebFilter {
        return WebFilter { exchange, chain ->
            val request = exchange.request
            logger.info("SECURITY FILTER DEBUG:")
            logger.info("Path: ${request.path}")
            logger.info("Method: ${request.method}")
            logger.info("Headers: ${request.headers}")

            val authHeader = request.headers.getFirst(HttpHeaders.AUTHORIZATION)
            logger.info("Authorization Header: $authHeader")

            chain.filter(exchange)
        }
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    fun corsWebFilter(): CorsWebFilter {
        val corsConfig = CorsConfiguration()

        val allowedOriginsEnv = System.getenv("CORS_ALLOWED_ORIGINS")
        val allowedOrigins = if (allowedOriginsEnv != null) {
            allowedOriginsEnv.split(",").map { it.trim() }
        } else {
            listOf("http://localhost:3001", "http://client:3001")
        }

        corsConfig.allowedOrigins = allowedOrigins
        corsConfig.allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
        corsConfig.allowedHeaders = listOf("Authorization", "Content-Type", "X-Requested-With", "X-User-Id")
        corsConfig.exposedHeaders = listOf("Authorization")
        corsConfig.allowCredentials = true
        corsConfig.maxAge = 3600L

        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", corsConfig)

        return CorsWebFilter(source)
    }
}