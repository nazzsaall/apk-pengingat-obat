package com.example.uasnazwapm

import com.example.uasnazwapm.util.AuthValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test untuk memastikan validasi form Login dan Registrasi berjalan sesuai ketentuan.
 */
class AuthValidatorTest {

    @Test
    fun `validateLogin returns error when email is empty`() {
        val result = AuthValidator.validateLogin("", "123456")
        assertFalse(result.isValid)
        assertEquals(R.string.error_email_empty, result.emailErrorRes)
        assertNull(result.passwordErrorRes)
    }

    @Test
    fun `validateLogin returns error when email format is invalid`() {
        val result = AuthValidator.validateLogin("bukan-email", "123456")
        assertFalse(result.isValid)
        assertEquals(R.string.error_email_invalid, result.emailErrorRes)
    }

    @Test
    fun `validateLogin returns error when password is shorter than 6 characters`() {
        val result = AuthValidator.validateLogin("user@obatku.id", "12345")
        assertFalse(result.isValid)
        assertNull(result.emailErrorRes)
        assertEquals(R.string.error_password_too_short, result.passwordErrorRes)
    }

    @Test
    fun `validateLogin succeeds with valid email and password`() {
        val result = AuthValidator.validateLogin("user@obatku.id", "123456")
        assertTrue(result.isValid)
    }

    @Test
    fun `validateRegister returns errors for empty name and mismatched password`() {
        val result = AuthValidator.validateRegister(
            fullName = "   ",
            email = "user@obatku.id",
            password = "password1",
            confirmPassword = "password2"
        )
        assertFalse(result.isValid)
        assertEquals(R.string.error_name_empty, result.nameErrorRes)
        assertEquals(R.string.error_password_mismatch, result.confirmPasswordErrorRes)
    }

    @Test
    fun `validateRegister succeeds when all fields are valid`() {
        val result = AuthValidator.validateRegister(
            fullName = "Nazwa",
            email = "nazwa@obatku.id",
            password = "password123",
            confirmPassword = "password123"
        )
        assertTrue(result.isValid)
    }
}
