package com.pharmatrack.backend.auth

import com.pharmatrack.backend.config.JwtSettings
import com.pharmatrack.shared.models.UserRole
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class JwtServiceTest : DescribeSpec({
    val jwtSettings = JwtSettings(
        secret = "test-secret-key-at-least-32-characters-long",
        issuer = "pharmatrack-test",
        audience = "pharmatrack-test-users",
        realm = "pharmatrack-test",
        accessTokenExpireMinutes = 15,
        refreshTokenExpireDays = 7
    )
    
    val jwtService = JwtService(jwtSettings)
    
    describe("JWT Token Generation") {
        it("should generate valid token pair") {
            val tokenPair = jwtService.generateTokenPair(1L, "test@example.com", UserRole.USER)
            
            tokenPair.accessToken shouldNotBe null
            tokenPair.refreshToken shouldNotBe null
            tokenPair.expiresIn shouldBe (15 * 60 * 1000)
        }
        
        it("should verify valid access token") {
            val tokenPair = jwtService.generateTokenPair(1L, "test@example.com", UserRole.ADMIN)
            
            val result = jwtService.verifyToken(tokenPair.accessToken)
            
            result.isSuccess shouldBe true
            result.getOrNull()?.userId shouldBe 1L
            result.getOrNull()?.email shouldBe "test@example.com"
            result.getOrNull()?.role shouldBe UserRole.ADMIN
        }
        
        it("should identify refresh token") {
            val tokenPair = jwtService.generateTokenPair(1L, "test@example.com", UserRole.USER)
            
            jwtService.isRefreshToken(tokenPair.accessToken) shouldBe false
            jwtService.isRefreshToken(tokenPair.refreshToken) shouldBe true
        }
        
        it("should fail verification for invalid token") {
            val result = jwtService.verifyToken("invalid.token.here")
            
            result.isFailure shouldBe true
        }
    }
    
    describe("Token Expiration") {
        it("should return expiration date for valid token") {
            val tokenPair = jwtService.generateTokenPair(1L, "test@example.com", UserRole.USER)
            
            val expiration = jwtService.getTokenExpiration(tokenPair.accessToken)
            
            expiration shouldNotBe null
        }
        
        it("should return null for invalid token") {
            val expiration = jwtService.getTokenExpiration("invalid.token")
            
            expiration shouldBe null
        }
    }
})
