package com.pharmatrack.backend.plugins

import com.pharmatrack.backend.auth.AuthRoutes
import com.pharmatrack.backend.auth.AuthService
import com.pharmatrack.backend.auth.JwtService
import com.pharmatrack.backend.config.AppConfig
import com.pharmatrack.backend.dashboard.DashboardRoutes
import com.pharmatrack.backend.dashboard.DashboardService
import com.pharmatrack.shared.dto.ApiResponse
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting(config: AppConfig) {
    // Initialize services
    val jwtService = JwtService(config.jwt)
    val authService = AuthService(jwtService)
    val dashboardService = DashboardService()

    routing {
        // Health check endpoint
        get("/health") {
            call.respond(HttpStatusCode.OK, ApiResponse(
                success = true,
                data = mapOf(
                    "status" to "healthy",
                    "version" to "1.0.0",
                    "environment" to config.app.environment
                )
            ))
        }

        // API info
        get("/api") {
            call.respond(HttpStatusCode.OK, ApiResponse(
                success = true,
                data = mapOf(
                    "name" to config.app.name,
                    "version" to "1.0.0",
                    "documentation" to "/api/docs"
                )
            ))
        }

        // Auth routes
        authRoutes(authService)

        // Dashboard routes
        dashboardRoutes(dashboardService)
    }
}
