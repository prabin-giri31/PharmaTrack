package com.pharmatrack.backend.auth

import com.pharmatrack.shared.dto.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.authRoutes(authService: AuthService) {

    route("/api/auth") {

        // ==================== Public Routes ====================

        post("/login") {
            val request = call.receive<LoginRequest>()
            val ipAddress = call.request.origin.remoteHost
            val userAgent = call.request.userAgent()

            authService.login(request, ipAddress, userAgent).fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = response))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        is ValidationException -> ErrorCodes.VALIDATION_ERROR to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    val statusCode = when (code) {
                        ErrorCodes.INVALID_CREDENTIALS -> HttpStatusCode.Unauthorized
                        ErrorCodes.USER_SUSPENDED, ErrorCodes.USER_NOT_VERIFIED -> HttpStatusCode.Forbidden
                        ErrorCodes.VALIDATION_ERROR -> HttpStatusCode.BadRequest
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/register") {
            val request = call.receive<RegisterRequest>()
            val ipAddress = call.request.origin.remoteHost
            val userAgent = call.request.userAgent()

            authService.register(request, ipAddress, userAgent).fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.Created, ApiResponse(success = true, data = response))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        is ValidationException -> ErrorCodes.VALIDATION_ERROR to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    val statusCode = when (code) {
                        ErrorCodes.EMAIL_ALREADY_EXISTS -> HttpStatusCode.Conflict
                        ErrorCodes.VALIDATION_ERROR -> HttpStatusCode.BadRequest
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/refresh") {
            val request = call.receive<RefreshTokenRequest>()
            val ipAddress = call.request.origin.remoteHost
            val userAgent = call.request.userAgent()

            authService.refreshToken(request.refreshToken, ipAddress, userAgent).fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = response))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    call.respond(HttpStatusCode.Unauthorized, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/forgot-password") {
            val request = call.receive<ForgotPasswordRequest>()

            authService.forgotPassword(request).fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = response))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is ValidationException -> ErrorCodes.VALIDATION_ERROR to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    call.respond(HttpStatusCode.BadRequest, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/reset-password") {
            val request = call.receive<ResetPasswordRequest>()

            authService.resetPassword(request).fold(
                onSuccess = {
                    call.respond(HttpStatusCode.OK, ApiResponse(
                        success = true,
                        data = mapOf("message" to "Password reset successfully")
                    ))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        is ValidationException -> ErrorCodes.VALIDATION_ERROR to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    val statusCode = when (code) {
                        ErrorCodes.TOKEN_INVALID, ErrorCodes.TOKEN_EXPIRED -> HttpStatusCode.BadRequest
                        ErrorCodes.VALIDATION_ERROR -> HttpStatusCode.BadRequest
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/verify-email") {
            val request = call.receive<VerifyOtpRequest>()

            authService.verifyOtp(request, OtpType.EMAIL_VERIFICATION).fold(
                onSuccess = {
                    call.respond(HttpStatusCode.OK, ApiResponse(
                        success = true,
                        data = mapOf("message" to "Email verified successfully")
                    ))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        is ValidationException -> ErrorCodes.VALIDATION_ERROR to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    val statusCode = when (code) {
                        ErrorCodes.OTP_INVALID, ErrorCodes.OTP_EXPIRED -> HttpStatusCode.BadRequest
                        ErrorCodes.NOT_FOUND -> HttpStatusCode.NotFound
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        post("/resend-otp") {
            val request = call.receive<ResendOtpRequest>()

            authService.resendOtp(request, OtpType.EMAIL_VERIFICATION).fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = response))
                },
                onFailure = { error ->
                    val (code, message) = when (error) {
                        is AuthException -> error.code to error.message
                        else -> ErrorCodes.INTERNAL_ERROR to "An error occurred"
                    }
                    val statusCode = when (code) {
                        ErrorCodes.RATE_LIMITED -> HttpStatusCode.TooManyRequests
                        ErrorCodes.NOT_FOUND -> HttpStatusCode.NotFound
                        else -> HttpStatusCode.InternalServerError
                    }
                    call.respond(statusCode, ApiResponse<Unit>(
                        success = false,
                        error = ApiError(code = code, message = message ?: "Unknown error")
                    ))
                }
            )
        }

        // ==================== Protected Routes ====================

        authenticate("auth-jwt") {

            get("/me") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                authService.getCurrentUser(userId).fold(
                    onSuccess = { user ->
                        call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = user))
                    },
                    onFailure = {
                        call.respond(HttpStatusCode.NotFound, ApiResponse<Unit>(
                            success = false,
                            error = ApiError(code = ErrorCodes.NOT_FOUND, message = "User not found")
                        ))
                    }
                )
            }

            post("/logout") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()
                val request = call.receiveOrNull<RefreshTokenRequest>()

                if (request != null) {
                    authService.logout(request.refreshToken, userId)
                }

                call.respond(HttpStatusCode.OK, ApiResponse(
                    success = true,
                    data = mapOf("message" to "Logged out successfully")
                ))
            }

            post("/logout-all") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                authService.logoutAll(userId)

                call.respond(HttpStatusCode.OK, ApiResponse(
                    success = true,
                    data = mapOf("message" to "Logged out from all devices")
                ))
            }

            post("/change-password") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()
                val request = call.receive<ChangePasswordRequest>()

                // TODO: Implement change password
                call.respond(HttpStatusCode.NotImplemented, ApiResponse<Unit>(
                    success = false,
                    error = ApiError(code = "NOT_IMPLEMENTED", message = "Coming soon")
                ))
            }
        }
    }
}
