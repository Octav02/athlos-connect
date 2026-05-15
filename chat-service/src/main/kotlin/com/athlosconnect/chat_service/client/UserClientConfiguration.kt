package com.athlosconnect.chat_service.client

import feign.Logger
import feign.Request
import feign.Retryer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.concurrent.TimeUnit

@Configuration
class UserClientConfiguration {

    @Bean
    fun feignLoggerLevel(): Logger.Level {
        return Logger.Level.BASIC
    }

    @Bean
    fun requestOptions(): Request.Options {
        return Request.Options(
            5000,
            3000
        )
    }

    @Bean
    fun retryer(): Retryer {
        return Retryer.Default(
            100,
            1000,
            2
        )
    }
}