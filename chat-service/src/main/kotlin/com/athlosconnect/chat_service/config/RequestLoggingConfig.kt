package com.athlosconnect.chat_service.config

import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.server.WebFilter

@Configuration
class RequestLoggingConfig {
    private val log = LoggerFactory.getLogger("ChatServiceRequestLogger")

    @Bean
    fun logIncomingHeaders(): WebFilter = WebFilter { exchange, chain ->
        log.info("→ [Chat‐Service] ${exchange.request.method} ${exchange.request.path}")
        exchange.request.headers.forEach { name, values ->
            log.info("    Header → $name = ${values.joinToString()}")
        }
        chain.filter(exchange)
    }
}
