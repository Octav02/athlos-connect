package com.athlosconnect.chat_service

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cloud.openfeign.EnableFeignClients
import org.springframework.scheduling.annotation.EnableScheduling
import java.util.TimeZone

@SpringBootApplication
@EnableFeignClients(basePackages = ["com.athlosconnect.chat_service.client"])
@EnableScheduling
class ChatServiceApplication

fun main(args: Array<String>) {
	TimeZone.setDefault(TimeZone.getTimeZone("Europe/Bucharest"))
	runApplication<ChatServiceApplication>(*args)
}
