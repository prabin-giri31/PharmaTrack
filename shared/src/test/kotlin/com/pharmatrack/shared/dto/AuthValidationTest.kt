package com.pharmatrack.shared.dto

import com.pharmatrack.shared.dto.AuthValidation
import com.pharmatrack.shared.dto.ValidationResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuthValidationTest {
    
    @Test
    fun testValidEmail() {
        val result = AuthValidation.validateEmail("user@example.com")
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testInvalidEmail() {
        val result = AuthValidation.validateEmail("invalid-email")
        assertTrue(result is ValidationResult.Invalid)
    }
    
    @Test
    fun testEmptyEmail() {
        val result = AuthValidation.validateEmail("")
        assertTrue(result is ValidationResult.Invalid)
        assertEquals("Email is required", (result as ValidationResult.Invalid).message)
    }
    
    @Test
    fun testValidPassword() {
        val result = AuthValidation.validatePassword("Test@123abc")
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testShortPassword() {
        val result = AuthValidation.validatePassword("Test@1")
        assertTrue(result is ValidationResult.Invalid)
    }
    
    @Test
    fun testPasswordWithoutSpecialChar() {
        val result = AuthValidation.validatePassword("Test12345")
        assertTrue(result is ValidationResult.Invalid)
    }
    
    @Test
    fun testValidOtp() {
        val result = AuthValidation.validateOtp("123456")
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testInvalidOtpLength() {
        val result = AuthValidation.validateOtp("12345")
        assertTrue(result is ValidationResult.Invalid)
    }
    
    @Test
    fun testOtpWithLetters() {
        val result = AuthValidation.validateOtp("12345a")
        assertTrue(result is ValidationResult.Invalid)
    }
    
    @Test
    fun testValidName() {
        val result = AuthValidation.validateName("John Doe")
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testEmptyName() {
        val result = AuthValidation.validateName("")
        assertTrue(result is ValidationResult.Invalid)
        assertEquals("Name is required", (result as ValidationResult.Invalid).message)
    }
    
    @Test
    fun testValidPhone() {
        val result = AuthValidation.validatePhone("+9779812345678")
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testNullPhone() {
        val result = AuthValidation.validatePhone(null)
        assertTrue(result is ValidationResult.Valid)
    }
    
    @Test
    fun testInvalidPhone() {
        val result = AuthValidation.validatePhone("abc123")
        assertTrue(result is ValidationResult.Invalid)
    }
}
