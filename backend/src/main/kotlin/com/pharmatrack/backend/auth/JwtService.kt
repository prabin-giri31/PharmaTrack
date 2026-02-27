package com.pharmatrack.backend.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.pharmatrack.backend.config.JwtSettings
import com.pharmatrack.shared.models.UserRole
import java.util.*

data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long
)

data class JwtClaims(
    val userId: Long,
    val email: String,
    val role: UserRole,
    val exp: Date
)

class JwtService(private val settings: JwtSettings) {
    private val algorithm = Algorithm.HMAC256(settings.secret)

    private val verifier = JWT.require(algorithm)
        .withIssuer(settings.issuer)
        .withAudience(settings.audience)
        .build()

    fun generateTokenPair(userId: Long, email: String, role: UserRole): TokenPair {
        val accessExpireMs = settings.accessTokenExpireMinutes * 60 * 1000
        val refreshExpireMs = settings.refreshTokenExpireDays * 24 * 60 * 60 * 1000

        val accessToken = createToken(
            userId = userId,
            email = email,
            role = role,
            expiresAt = Date(System.currentTimeMillis() + accessExpireMs),
            isRefreshToken = false
        )

        val refreshToken = createToken(
            userId = userId,
            email = email,
            role = role,
            expiresAt = Date(System.currentTimeMillis() + refreshExpireMs),
            isRefreshToken = true
        )

        return TokenPair(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = accessExpireMs
        )
    }

    private fun createToken(
        userId: Long,
        email: String,
        role: UserRole,
        expiresAt: Date,
        isRefreshToken: Boolean
    ): String {
        return JWT.create()
            .withIssuer(settings.issuer)
            .withAudience(settings.audience)
            .withClaim("userId", userId)
            .withClaim("email", email)
            .withClaim("role", role.name)
            .withClaim("type", if (isRefreshToken) "refresh" else "access")
            .withExpiresAt(expiresAt)
            .withIssuedAt(Date())
            .withJWTId(UUID.randomUUID().toString())
            .sign(algorithm)
    }

    fun verifyToken(token: String): Result<JwtClaims> {
        return try {
            val decoded = verifier.verify(token)
            val claims = JwtClaims(
                userId = decoded.getClaim("userId").asLong(),
                email = decoded.getClaim("email").asString(),
                role = UserRole.fromString(decoded.getClaim("role").asString()),
                exp = decoded.expiresAt
            )
            Result.success(claims)
        } catch (e: JWTVerificationException) {
            Result.failure(e)
        }
    }

    fun isRefreshToken(token: String): Boolean {
        return try {
            val decoded = JWT.decode(token)
            decoded.getClaim("type").asString() == "refresh"
        } catch (e: Exception) {
            false
        }
    }

    fun getTokenExpiration(token: String): Date? {
        return try {
            JWT.decode(token).expiresAt
        } catch (e: Exception) {
            null
        }
    }

    fun getSettings() = settings
}
