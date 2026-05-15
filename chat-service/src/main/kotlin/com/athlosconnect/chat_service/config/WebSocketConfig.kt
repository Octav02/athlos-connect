package com.athlosconnect.chat_service.config

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Configuration
import org.springframework.messaging.Message
import org.springframework.messaging.MessageChannel
import org.springframework.messaging.simp.SimpMessageType
import org.springframework.messaging.simp.config.ChannelRegistration
import org.springframework.messaging.simp.config.MessageBrokerRegistry
import org.springframework.messaging.simp.stomp.StompHeaderAccessor
import org.springframework.messaging.support.ChannelInterceptor
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker
import org.springframework.web.socket.config.annotation.StompEndpointRegistry
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer
import java.util.Base64

@Configuration
@EnableWebSocketMessageBroker
class WebSocketConfig(
    private val objectMapper: ObjectMapper
) : WebSocketMessageBrokerConfigurer {
    private val log = LoggerFactory.getLogger(WebSocketConfig::class.java)

    override fun configureMessageBroker(registry: MessageBrokerRegistry) {
        registry.enableSimpleBroker("/topic", "/queue")
        registry.setApplicationDestinationPrefixes("/app")
        registry.setUserDestinationPrefix("/user")
    }

    override fun registerStompEndpoints(registry: StompEndpointRegistry) {
        registry.addEndpoint("/ws/chat")
            .setAllowedOriginPatterns("*")
            .withSockJS()
    }

    override fun configureClientInboundChannel(registration: ChannelRegistration) {
        registration.interceptors(object : ChannelInterceptor {
            override fun preSend(message: Message<*>, channel: MessageChannel): Message<*>? {
                val accessor = StompHeaderAccessor.wrap(message)
                if (accessor.messageType == SimpMessageType.CONNECT) {
                    val authHeader = accessor.getFirstNativeHeader("Authorization")
                    if (authHeader != null && authHeader.startsWith("Bearer ")) {
                        val token = authHeader.removePrefix("Bearer ").trim()
                        try {
                            val userId = extractUserIdFromToken(token)
                            accessor.sessionAttributes?.put("USER_ID", userId)
                            log.debug("WebSocket CONNECT: stored USER_ID=$userId in session")
                        } catch (ex: Exception) {
                            log.error("Failed to extract USER_ID from token", ex)
                        }
                    }
                }
                return message
            }
        })
        super.configureClientInboundChannel(registration)
    }

    private fun extractUserIdFromToken(token: String): Long {
        val parts = token.split('.')
        if (parts.size < 2) throw IllegalStateException("Invalid JWT token format")
        val payloadJson = String(Base64.getUrlDecoder().decode(parts[1]))

        val payloadMap: Map<String, Any> = objectMapper.readValue(
            payloadJson,
            object : TypeReference<Map<String, Any>>() {}
        )

        val idClaim = payloadMap["id"] ?: throw IllegalStateException("Token payload missing 'id' claim")
        return when (idClaim) {
            is Number -> idClaim.toLong()
            is String -> idClaim.toLongOrNull()
                ?: throw IllegalStateException("Cannot parse 'id' claim as Long: $idClaim")
            else -> throw IllegalStateException("Unexpected 'id' claim type: ${idClaim::class}")
        }
    }
}
