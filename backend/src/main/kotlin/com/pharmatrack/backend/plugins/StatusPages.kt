package com.pharmatrack.backend.plugins

import com.pharmatrack.backend.auth.AuthException
import com.pharmatrack.backend.auth.ValidationException
import com.pharmatrack.shared.dto.ApiError
import com.pharmatrack.shared.dto.ApiResponse
import com.pharmatrack.shared.dto.ErrorCodes
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("StatusPages")

fun Application.configureStatusPages() {
    install(StatusPages) {
        // Handle validation exceptions
        exception<ValidationException> { call, cause ->
            logger.warn("Validation error: ${cause.message}")
            call.respond(
                HttpStatusCode.BadRequest,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.VALIDATION_ERROR,
                        message = cause.message ?: "Validation failed"
                    )
                )
            )
        }

        // Handle auth exceptions
        exception<AuthException> { call, cause ->
            logger.warn("Auth error: ${cause.message}")
            val statusCode = when (cause.code) {
                ErrorCodes.UNAUTHORIZED, ErrorCodes.INVALID_CREDENTIALS -> HttpStatusCode.Unauthorized
                ErrorCodes.FORBIDDEN, ErrorCodes.USER_SUSPENDED -> HttpStatusCode.Forbidden
                ErrorCodes.NOT_FOUND -> HttpStatusCode.NotFound
                ErrorCodes.TOKEN_EXPIRED, ErrorCodes.TOKEN_INVALID -> HttpStatusCode.Unauthorized
                ErrorCodes.EMAIL_ALREADY_EXISTS -> HttpStatusCode.Conflict
                ErrorCodes.RATE_LIMITED -> HttpStatusCode.TooManyRequests
                else -> HttpStatusCode.BadRequest
            }
            call.respond(
                statusCode,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(code = cause.code, message = cause.message ?: "Authentication error")
                )
            )
        }

        // Handle serialization errors
        exception<SerializationException> { call, cause ->
            logger.warn("Serialization error: ${cause.message}")
            call.respond(
                HttpStatusCode.BadRequest,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.VALIDATION_ERROR,
                        message = "Invalid request format: ${cause.message}"
                    )
                )
            )
        }

        // Handle bad request
        exception<BadRequestException> { call, cause ->
            logger.warn("Bad request: ${cause.message}")
            call.respond(
                HttpStatusCode.BadRequest,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.VALIDATION_ERROR,
                        message = cause.message ?: "Bad request"
                    )
                )
            )
        }

        // Handle content transformation exceptions
        exception<ContentTransformationException> { call, cause ->
            logger.warn("Content transformation error: ${cause.message}")
            call.respond(
                HttpStatusCode.BadRequest,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.VALIDATION_ERROR,
                        message = "Invalid request body"
                    )
                )
            )
        }

        // Handle not found
        status(HttpStatusCode.NotFound) { call, _ ->
            call.respond(
                HttpStatusCode.NotFound,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.NOT_FOUND,
                        message = "Resource not found"
                    )
                )
            )
        }

        // Handle method not allowed
        status(HttpStatusCode.MethodNotAllowed) { call, _ ->
            call.respond(
                HttpStatusCode.MethodNotAllowed,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = "METHOD_NOT_ALLOWED",
                        message = "HTTP method not allowed"
                    )
                )
            )
        }

        // Handle all other exceptions
        exception<Throwable> { call, cause ->
            logger.error("Unhandled exception", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiResponse<Unit>(
                    success = false,
                    error = ApiError(
                        code = ErrorCodes.INTERNAL_ERROR,
                        message = "An unexpected error occurred"
                    )
                )
            )
        }
    }
}
