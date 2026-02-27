package com.pharmatrack.shared.dto

import kotlinx.serialization.Serializable

/**
 * Standard API response envelope for all endpoints
 */
@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiError? = null,
    val meta: ResponseMeta? = null
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
    val field: String? = null,
    val details: Map<String, String>? = null
)

@Serializable
data class ResponseMeta(
    val page: Int? = null,
    val pageSize: Int? = null,
    val totalItems: Long? = null,
    val totalPages: Int? = null,
    val timestamp: Long = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
)

/**
 * Paginated response wrapper
 */
@Serializable
data class PaginatedResponse<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalItems: Long,
    val totalPages: Int
)

// Error codes
object ErrorCodes {
    const val VALIDATION_ERROR = "VALIDATION_ERROR"
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val FORBIDDEN = "FORBIDDEN"
    const val NOT_FOUND = "NOT_FOUND"
    const val CONFLICT = "CONFLICT"
    const val INTERNAL_ERROR = "INTERNAL_ERROR"
    const val INVALID_CREDENTIALS = "INVALID_CREDENTIALS"
    const val TOKEN_EXPIRED = "TOKEN_EXPIRED"
    const val TOKEN_INVALID = "TOKEN_INVALID"
    const val USER_NOT_VERIFIED = "USER_NOT_VERIFIED"
    const val USER_SUSPENDED = "USER_SUSPENDED"
    const val OTP_EXPIRED = "OTP_EXPIRED"
    const val OTP_INVALID = "OTP_INVALID"
    const val EMAIL_ALREADY_EXISTS = "EMAIL_ALREADY_EXISTS"
    const val RATE_LIMITED = "RATE_LIMITED"
}
