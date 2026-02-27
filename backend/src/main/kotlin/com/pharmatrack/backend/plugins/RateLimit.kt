package com.pharmatrack.backend.plugins

import io.ktor.server.application.*
import io.ktor.server.plugins.ratelimit.*
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

fun Application.configureRateLimit() {
    install(RateLimit) {
        // Global rate limit
        global {
            rateLimiter(limit = 1000, refillPeriod = 1.minutes)
        }

        // Auth endpoints - stricter limits
        register(RateLimitName("auth")) {
            rateLimiter(limit = 10, refillPeriod = 1.minutes)
        }

        // Login specifically - very strict
        register(RateLimitName("login")) {
            rateLimiter(limit = 5, refillPeriod = 1.minutes)
        }

        // Password reset - strict
        register(RateLimitName("password-reset")) {
            rateLimiter(limit = 3, refillPeriod = 15.minutes)
        }

        // OTP resend - strict
        register(RateLimitName("otp")) {
            rateLimiter(limit = 3, refillPeriod = 5.minutes)
        }

        // API endpoints - moderate
        register(RateLimitName("api")) {
            rateLimiter(limit = 100, refillPeriod = 1.minutes)
        }
    }
}
