package com.pharmatrack.backend

import com.pharmatrack.backend.config.AppConfig
import com.pharmatrack.backend.config.DatabaseConfig
import com.pharmatrack.backend.plugins.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("Application")

fun main() {
    val config = AppConfig.load()
    logger.info("Starting PharmaTrack Backend on port ${config.port}")

    embeddedServer(Netty, port = config.port, host = config.host) {
        module(config)
    }.start(wait = true)
}

fun Application.module(config: AppConfig = AppConfig.load()) {
    // Initialize database
    DatabaseConfig.init(config.database)
    logger.info("Database initialized")

    // Install plugins
    configureSerialization()
    configureSecurity(config.jwt)
    configureStatusPages()
    configureCors()
    configureCallLogging()
    configureRateLimit()
    configureRouting(config)

    logger.info("PharmaTrack Backend started successfully")
}
