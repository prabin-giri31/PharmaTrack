package com.pharmatrack.backend.auth

import com.pharmatrack.backend.db.tables.*
import com.pharmatrack.shared.dto.*
import com.pharmatrack.shared.models.UserRole
import com.pharmatrack.shared.models.UserStatus
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt
import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.ZoneOffset

class AuthService(private val jwtService: JwtService) {
    private val logger = LoggerFactory.getLogger(AuthService::class.java)
    private val secureRandom = SecureRandom()

    // ==================== Login ====================

    fun login(request: LoginRequest, ipAddress: String?, userAgent: String?): Result<AuthResponse> {
        // Validate request
        val validationErrors = AuthValidation.validateLoginRequest(request)
        if (validationErrors.isNotEmpty()) {
            return Result.failure(ValidationException(validationErrors.first().message))
        }

        return transaction {
            // Find user by email
            val user = UserEntity.find { UsersTable.email eq request.email.lowercase() }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("Invalid email or password", ErrorCodes.INVALID_CREDENTIALS))

            // Verify password
            if (!BCrypt.checkpw(request.password, user.passwordHash)) {
                logActivity(user.id.value, "LOGIN_FAILED", "Invalid password attempt", ipAddress, userAgent)
                return@transaction Result.failure(AuthException("Invalid email or password", ErrorCodes.INVALID_CREDENTIALS))
            }

            // Check user status
            when (user.status) {
                UserStatus.SUSPENDED.name -> {
                    return@transaction Result.failure(AuthException("Account is suspended", ErrorCodes.USER_SUSPENDED))
                }
                UserStatus.PENDING_VERIFICATION.name -> {
                    if (!user.emailVerified) {
                        return@transaction Result.failure(AuthException("Please verify your email first", ErrorCodes.USER_NOT_VERIFIED))
                    }
                }
                UserStatus.INACTIVE.name -> {
                    return@transaction Result.failure(AuthException("Account is inactive", ErrorCodes.USER_SUSPENDED))
                }
            }

            // Get user's highest role
            val userRole = getUserHighestRole(user)

            // Generate tokens
            val tokenPair = jwtService.generateTokenPair(user.id.value, user.email, userRole)

            // Store refresh token
            val expiresAt = LocalDateTime.now().plusDays(jwtService.getSettings().refreshTokenExpireDays)
            RefreshTokenEntity.new {
                this.user = user
                this.token = tokenPair.refreshToken
                this.deviceInfo = userAgent?.take(255)
                this.ipAddress = ipAddress
                this.expiresAt = expiresAt
            }

            // Update last login
            user.lastLoginAt = LocalDateTime.now()
            user.updatedAt = LocalDateTime.now()

            // Log activity
            logActivity(user.id.value, "LOGIN_SUCCESS", "User logged in", ipAddress, userAgent)

            Result.success(
                AuthResponse(
                    accessToken = tokenPair.accessToken,
                    refreshToken = tokenPair.refreshToken,
                    expiresIn = tokenPair.expiresIn,
                    user = user.toDto(userRole)
                )
            )
        }
    }

    // ==================== Register ====================

    fun register(request: RegisterRequest, ipAddress: String?, userAgent: String?): Result<AuthResponse> {
        // Validate request
        val validationErrors = AuthValidation.validateRegisterRequest(request)
        if (validationErrors.isNotEmpty()) {
            return Result.failure(ValidationException(validationErrors.joinToString("; ") { it.message }))
        }

        return transaction {
            // Check if email already exists
            val existingUser = UserEntity.find { UsersTable.email eq request.email.lowercase() }.firstOrNull()
            if (existingUser != null) {
                return@transaction Result.failure(AuthException("Email already registered", ErrorCodes.EMAIL_ALREADY_EXISTS))
            }

            // Create user
            val hashedPassword = BCrypt.hashpw(request.password, BCrypt.gensalt(12))
            val user = UserEntity.new {
                email = request.email.lowercase()
                passwordHash = hashedPassword
                fullName = request.fullName.trim()
                phone = request.phone?.trim()
                status = UserStatus.PENDING_VERIFICATION.name
                emailVerified = false
            }

            // Assign default USER role
            val defaultRole = RoleEntity.find { RolesTable.name eq "USER" }.first()
            UserRoleEntity.new {
                this.user = user
                this.role = defaultRole
            }

            // Generate OTP for email verification
            generateOtp(user, OtpType.EMAIL_VERIFICATION)

            // Generate tokens (user can login but limited access until verified)
            val tokenPair = jwtService.generateTokenPair(user.id.value, user.email, UserRole.USER)

            // Store refresh token
            val expiresAt = LocalDateTime.now().plusDays(jwtService.getSettings().refreshTokenExpireDays)
            RefreshTokenEntity.new {
                this.user = user
                this.token = tokenPair.refreshToken
                this.deviceInfo = userAgent?.take(255)
                this.ipAddress = ipAddress
                this.expiresAt = expiresAt
            }

            // Log activity
            logActivity(user.id.value, "USER_REGISTERED", "New user registered", ipAddress, userAgent)

            Result.success(
                AuthResponse(
                    accessToken = tokenPair.accessToken,
                    refreshToken = tokenPair.refreshToken,
                    expiresIn = tokenPair.expiresIn,
                    user = user.toDto(UserRole.USER)
                )
            )
        }
    }

    // ==================== Refresh Token ====================

    fun refreshToken(refreshToken: String, ipAddress: String?, userAgent: String?): Result<AuthResponse> {
        // Verify it's a refresh token
        if (!jwtService.isRefreshToken(refreshToken)) {
            return Result.failure(AuthException("Invalid token type", ErrorCodes.TOKEN_INVALID))
        }

        // Verify token signature
        val claims = jwtService.verifyToken(refreshToken).getOrElse {
            return Result.failure(AuthException("Invalid or expired refresh token", ErrorCodes.TOKEN_EXPIRED))
        }

        return transaction {
            // Find stored refresh token
            val storedToken = RefreshTokenEntity.find {
                (RefreshTokensTable.token eq refreshToken) and
                (RefreshTokensTable.isRevoked eq false)
            }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("Refresh token not found or revoked", ErrorCodes.TOKEN_INVALID))

            // Check expiration
            if (storedToken.expiresAt.isBefore(LocalDateTime.now())) {
                storedToken.isRevoked = true
                return@transaction Result.failure(AuthException("Refresh token expired", ErrorCodes.TOKEN_EXPIRED))
            }

            // Get user
            val user = storedToken.user
            val userRole = getUserHighestRole(user)

            // Revoke old refresh token
            storedToken.isRevoked = true

            // Generate new token pair
            val tokenPair = jwtService.generateTokenPair(user.id.value, user.email, userRole)

            // Store new refresh token
            val expiresAt = LocalDateTime.now().plusDays(jwtService.getSettings().refreshTokenExpireDays)
            RefreshTokenEntity.new {
                this.user = user
                this.token = tokenPair.refreshToken
                this.deviceInfo = userAgent?.take(255)
                this.ipAddress = ipAddress
                this.expiresAt = expiresAt
            }

            Result.success(
                AuthResponse(
                    accessToken = tokenPair.accessToken,
                    refreshToken = tokenPair.refreshToken,
                    expiresIn = tokenPair.expiresIn,
                    user = user.toDto(userRole)
                )
            )
        }
    }

    // ==================== Logout ====================

    fun logout(refreshToken: String, userId: Long): Result<Unit> {
        return transaction {
            // Revoke specific refresh token
            val token = RefreshTokenEntity.find {
                (RefreshTokensTable.token eq refreshToken) and
                (RefreshTokensTable.user eq userId)
            }.firstOrNull()

            if (token != null) {
                token.isRevoked = true
            }

            logActivity(userId, "LOGOUT", "User logged out", null, null)

            Result.success(Unit)
        }
    }

    fun logoutAll(userId: Long): Result<Unit> {
        return transaction {
            // Revoke all refresh tokens for user
            RefreshTokenEntity.find { RefreshTokensTable.user eq userId }
                .forEach { it.isRevoked = true }

            logActivity(userId, "LOGOUT_ALL", "User logged out from all devices", null, null)

            Result.success(Unit)
        }
    }

    // ==================== Forgot Password ====================

    fun forgotPassword(request: ForgotPasswordRequest): Result<PasswordResetResponse> {
        val validationResult = AuthValidation.validateEmail(request.email)
        if (validationResult is ValidationResult.Invalid) {
            return Result.failure(ValidationException(validationResult.message))
        }

        return transaction {
            val user = UserEntity.find { UsersTable.email eq request.email.lowercase() }.firstOrNull()

            // Always return success to prevent email enumeration
            if (user == null) {
                logger.warn("Password reset requested for non-existent email: ${request.email}")
                return@transaction Result.success(
                    PasswordResetResponse(
                        message = "If your email is registered, you will receive a password reset link",
                        emailSent = false
                    )
                )
            }

            // Generate reset token
            val resetToken = generateSecureToken(64)
            val expiresAt = LocalDateTime.now().plusHours(1)

            // Invalidate any existing reset tokens
            PasswordResetTokenEntity.find { PasswordResetTokensTable.user eq user.id }
                .forEach { it.isUsed = true }

            // Create new reset token
            PasswordResetTokenEntity.new {
                this.user = user
                this.token = resetToken
                this.expiresAt = expiresAt
            }

            // TODO: Send email with reset link
            logger.info("Password reset token generated for user: ${user.email}")

            logActivity(user.id.value, "PASSWORD_RESET_REQUESTED", "Password reset requested", null, null)

            Result.success(
                PasswordResetResponse(
                    message = "If your email is registered, you will receive a password reset link",
                    emailSent = true
                )
            )
        }
    }

    // ==================== Reset Password ====================

    fun resetPassword(request: ResetPasswordRequest): Result<Unit> {
        // Validate new password
        val passwordValidation = AuthValidation.validatePassword(request.newPassword)
        if (passwordValidation is ValidationResult.Invalid) {
            return Result.failure(ValidationException(passwordValidation.message))
        }

        if (request.newPassword != request.confirmPassword) {
            return Result.failure(ValidationException("Passwords do not match"))
        }

        return transaction {
            val resetToken = PasswordResetTokenEntity.find {
                (PasswordResetTokensTable.token eq request.token) and
                (PasswordResetTokensTable.isUsed eq false)
            }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("Invalid or expired reset token", ErrorCodes.TOKEN_INVALID))

            if (resetToken.expiresAt.isBefore(LocalDateTime.now())) {
                resetToken.isUsed = true
                return@transaction Result.failure(AuthException("Reset token has expired", ErrorCodes.TOKEN_EXPIRED))
            }

            // Update password
            val user = resetToken.user
            user.passwordHash = BCrypt.hashpw(request.newPassword, BCrypt.gensalt(12))
            user.updatedAt = LocalDateTime.now()

            // Mark token as used
            resetToken.isUsed = true

            // Revoke all refresh tokens (force re-login)
            RefreshTokenEntity.find { RefreshTokensTable.user eq user.id }
                .forEach { it.isRevoked = true }

            logActivity(user.id.value, "PASSWORD_RESET_COMPLETED", "Password was reset", null, null)

            Result.success(Unit)
        }
    }

    // ==================== OTP ====================

    fun generateOtp(user: UserEntity, type: OtpType): String {
        // Generate 6-digit OTP
        val otp = (100000 + secureRandom.nextInt(900000)).toString()
        val expiresAt = LocalDateTime.now().plusMinutes(5)

        // Invalidate existing OTPs of same type
        OtpTokenEntity.find {
            (OtpTokensTable.user eq user.id) and
            (OtpTokensTable.type eq type.name) and
            (OtpTokensTable.isUsed eq false)
        }.forEach { it.isUsed = true }

        // Create new OTP
        OtpTokenEntity.new {
            this.user = user
            this.code = otp
            this.type = type.name
            this.expiresAt = expiresAt
        }

        logger.info("OTP generated for user: ${user.email}, type: $type")
        return otp
    }

    fun verifyOtp(request: VerifyOtpRequest, type: OtpType): Result<Unit> {
        val otpValidation = AuthValidation.validateOtp(request.otp)
        if (otpValidation is ValidationResult.Invalid) {
            return Result.failure(ValidationException(otpValidation.message))
        }

        return transaction {
            val user = UserEntity.find { UsersTable.email eq request.email.lowercase() }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("User not found", ErrorCodes.NOT_FOUND))

            val otpToken = OtpTokenEntity.find {
                (OtpTokensTable.user eq user.id) and
                (OtpTokensTable.type eq type.name) and
                (OtpTokensTable.isUsed eq false)
            }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("No valid OTP found", ErrorCodes.OTP_INVALID))

            // Check expiration
            if (otpToken.expiresAt.isBefore(LocalDateTime.now())) {
                otpToken.isUsed = true
                return@transaction Result.failure(AuthException("OTP has expired", ErrorCodes.OTP_EXPIRED))
            }

            // Check attempts
            if (otpToken.attempts >= 5) {
                otpToken.isUsed = true
                return@transaction Result.failure(AuthException("Too many attempts, please request a new OTP", ErrorCodes.OTP_INVALID))
            }

            // Verify OTP
            if (otpToken.code != request.otp) {
                otpToken.attempts += 1
                return@transaction Result.failure(AuthException("Invalid OTP", ErrorCodes.OTP_INVALID))
            }

            // Mark OTP as used
            otpToken.isUsed = true

            // If email verification, update user
            if (type == OtpType.EMAIL_VERIFICATION) {
                user.emailVerified = true
                user.status = UserStatus.ACTIVE.name
                user.updatedAt = LocalDateTime.now()
                logActivity(user.id.value, "EMAIL_VERIFIED", "Email verified via OTP", null, null)
            }

            Result.success(Unit)
        }
    }

    fun resendOtp(request: ResendOtpRequest, type: OtpType): Result<OtpResponse> {
        return transaction {
            val user = UserEntity.find { UsersTable.email eq request.email.lowercase() }.firstOrNull()
                ?: return@transaction Result.failure(AuthException("User not found", ErrorCodes.NOT_FOUND))

            // Check rate limiting (max 3 OTPs per hour)
            val recentOtps = OtpTokenEntity.find {
                (OtpTokensTable.user eq user.id) and
                (OtpTokensTable.type eq type.name) and
                (OtpTokensTable.createdAt greater LocalDateTime.now().minusHours(1))
            }.count()

            if (recentOtps >= 3) {
                return@transaction Result.failure(AuthException("Too many OTP requests, please try again later", ErrorCodes.RATE_LIMITED))
            }

            val otp = generateOtp(user, type)
            
            // TODO: Send OTP via email
            logger.info("OTP resent for user: ${user.email}, type: $type, otp: $otp")

            Result.success(
                OtpResponse(
                    message = "OTP sent to your email",
                    expiresInSeconds = 300
                )
            )
        }
    }

    // ==================== Get Current User ====================

    fun getCurrentUser(userId: Long): Result<UserDto> {
        return transaction {
            val user = UserEntity.findById(userId)
                ?: return@transaction Result.failure(AuthException("User not found", ErrorCodes.NOT_FOUND))

            val role = getUserHighestRole(user)
            Result.success(user.toDto(role))
        }
    }

    // ==================== Helpers ====================

    private fun getUserHighestRole(user: UserEntity): UserRole {
        val roleNames = user.roles.map { it.role.name }
        return UserRole.entries
            .filter { roleNames.contains(it.name) }
            .maxByOrNull { it.level }
            ?: UserRole.USER
    }

    private fun UserEntity.toDto(role: UserRole): UserDto {
        return UserDto(
            id = this.id.value.toString(),
            email = this.email,
            fullName = this.fullName,
            phone = this.phone,
            role = role,
            status = UserStatus.valueOf(this.status),
            avatarUrl = this.avatarUrl,
            createdAt = this.createdAt.toEpochSecond(ZoneOffset.UTC) * 1000,
            lastLoginAt = this.lastLoginAt?.toEpochSecond(ZoneOffset.UTC)?.times(1000)
        )
    }

    private fun logActivity(
        userId: Long?,
        action: String,
        description: String,
        ipAddress: String?,
        userAgent: String?
    ) {
        ActivityLogEntity.new {
            this.user = userId?.let { UserEntity.findById(it) }
            this.action = action
            this.description = description
            this.ipAddress = ipAddress
            this.userAgent = userAgent?.take(500)
        }
    }

    private fun generateSecureToken(length: Int): String {
        val bytes = ByteArray(length)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

enum class OtpType {
    EMAIL_VERIFICATION,
    LOGIN,
    PASSWORD_RESET
}

class AuthException(message: String, val code: String) : Exception(message)
class ValidationException(message: String) : Exception(message)
