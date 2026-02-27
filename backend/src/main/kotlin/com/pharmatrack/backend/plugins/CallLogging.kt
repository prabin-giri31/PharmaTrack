package com.pharmatrack.backend.plugins

import io.ktor.server.application.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.request.*
import org.slf4j.event.Level

fun Application.configureCallLogging() {
    install(CallLogging) {
        level = Level.INFO

        // Filter out health check and static files
        filter { call ->
            !call.request.path().startsWith("/health") &&
            !call.request.path().startsWith("/static") &&
            !call.request.path().startsWith("/favicon")
        }

        // Format log messages
        format { call ->
            val status = call.response.status()
            val method = call.request.httpMethod.value
            val path = call.request.path()
            val duration = call.processingTimeMillis()
            val userAgent = call.request.userAgent()?.take(50) ?: "Unknown"

            "[$method] $path -> ${status?.value} (${duration}ms) - $userAgent"
        }

        // Include MDC for correlation
        mdc("requestId") { call ->
            call.request.header("X-Request-ID") ?: java.util.UUID.randomUUID().toString()
        }
    }
}
