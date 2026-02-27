package com.pharmatrack.shared.dto

import com.pharmatrack.shared.models.UserRole
import com.pharmatrack.shared.models.UserStatus
import kotlinx.serialization.Serializable

// ==================== Request DTOs ====================

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val rememberMe: Boolean = false
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val confirmPassword: String,
    val fullName: String,
    val phone: String? = null
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String
)

@Serializable
data class ForgotPasswordRequest(
    val email: String
)

@Serializable
data class ResetPasswordRequest(
    val token: String,
    val newPassword: String,
    val confirmPassword: String
)

@Serializable
data class VerifyOtpRequest(
    val email: String,
    val otp: String
)

@Serializable
data class ResendOtpRequest(
    val email: String
)

@Serializable
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)

// ==================== Response DTOs ====================

@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val tokenType: String = "Bearer",
    val user: UserDto
)

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val role: UserRole,
    val status: UserStatus,
    val avatarUrl: String? = null,
    val createdAt: Long,
    val lastLoginAt: Long? = null
)

@Serializable
data class TokenValidationResponse(
    val valid: Boolean,
    val userId: String? = null,
    val role: UserRole? = null,
    val expiresAt: Long? = null
)

@Serializable
data class PasswordResetResponse(
    val message: String,
    val emailSent: Boolean
)

@Serializable
data class OtpResponse(
    val message: String,
    val expiresInSeconds: Int = 300
)

// ==================== Validation ====================

object AuthValidation {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 128
    const val MAX_EMAIL_LENGTH = 255
    const val MAX_NAME_LENGTH = 100
    const val OTP_LENGTH = 6
    const val OTP_EXPIRY_SECONDS = 300

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PASSWORD_REGEX = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@\$!%*?&])[A-Za-z\\d@\$!%*?&]{8,}$")
    private val PHONE_REGEX = Regex("^\\+?[1-9]\\d{1,14}$")

    fun validateEmail(email: String): ValidationResult {
        return when {
            email.isBlank() -> ValidationResult.Invalid("Email is required")
            email.length > MAX_EMAIL_LENGTH -> ValidationResult.Invalid("Email too long")
            !EMAIL_REGEX.matches(email) -> ValidationResult.Invalid("Invalid email format")
            else -> ValidationResult.Valid
        }
    }

    fun validatePassword(password: String): ValidationResult {
        return when {
            password.isBlank() -> ValidationResult.Invalid("Password is required")
            password.length < MIN_PASSWORD_LENGTH -> ValidationResult.Invalid("Password must be at least $MIN_PASSWORD_LENGTH characters")
            password.length > MAX_PASSWORD_LENGTH -> ValidationResult.Invalid("Password too long")
            !PASSWORD_REGEX.matches(password) -> ValidationResult.Invalid("Password must contain uppercase, lowercase, number, and special character")
            else -> ValidationResult.Valid
        }
    }

    fun validatePhone(phone: String?): ValidationResult {
        if (phone.isNullOrBlank()) return ValidationResult.Valid // Optional field
        return if (PHONE_REGEX.matches(phone)) ValidationResult.Valid
        else ValidationResult.Invalid("Invalid phone number format")
    }

    fun validateName(name: String): ValidationResult {
        return when {
            name.isBlank() -> ValidationResult.Invalid("Name is required")
            name.length > MAX_NAME_LENGTH -> ValidationResult.Invalid("Name too long")
            else -> ValidationResult.Valid
        }
    }

    fun validateOtp(otp: String): ValidationResult {
        return when {
            otp.isBlank() -> ValidationResult.Invalid("OTP is required")
            otp.length != OTP_LENGTH -> ValidationResult.Invalid("OTP must be $OTP_LENGTH digits")
            !otp.all { it.isDigit() } -> ValidationResult.Invalid("OTP must contain only digits")
            else -> ValidationResult.Valid
        }
    }

    fun validateLoginRequest(request: LoginRequest): List<ValidationResult.Invalid> {
        val errors = mutableListOf<ValidationResult.Invalid>()
        validateEmail(request.email).let { if (it is ValidationResult.Invalid) errors.add(it) }
        if (request.password.isBlank()) errors.add(ValidationResult.Invalid("Password is required"))
        return errors
    }

    fun validateRegisterRequest(request: RegisterRequest): List<ValidationResult.Invalid> {
        val errors = mutableListOf<ValidationResult.Invalid>()
        validateEmail(request.email).let { if (it is ValidationResult.Invalid) errors.add(it) }
        validatePassword(request.password).let { if (it is ValidationResult.Invalid) errors.add(it) }
        validateName(request.fullName).let { if (it is ValidationResult.Invalid) errors.add(it) }
        validatePhone(request.phone).let { if (it is ValidationResult.Invalid) errors.add(it) }
        if (request.password != request.confirmPassword) {
            errors.add(ValidationResult.Invalid("Passwords do not match"))
        }
        return errors
    }
}

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}
