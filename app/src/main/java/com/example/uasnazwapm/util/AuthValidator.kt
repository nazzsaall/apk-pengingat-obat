package com.example.uasnazwapm.util

import androidx.annotation.StringRes
import com.example.uasnazwapm.R

/**
 * Hasil validasi form Login dan Registrasi dengan resource pesan berbahasa Indonesia.
 */
data class AuthValidationResult(
    @param:StringRes val nameErrorRes: Int? = null,
    @param:StringRes val emailErrorRes: Int? = null,
    @param:StringRes val passwordErrorRes: Int? = null,
    @param:StringRes val confirmPasswordErrorRes: Int? = null
) {
    val isValid: Boolean
        get() = nameErrorRes == null &&
            emailErrorRes == null &&
            passwordErrorRes == null &&
            confirmPasswordErrorRes == null
}

/**
 * Validator input autentikasi yang dapat diuji langsung secara unit test.
 */
object AuthValidator {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun validateLogin(email: String, password: String): AuthValidationResult {
        val trimmedEmail = email.trim()
        val emailError = when {
            trimmedEmail.isEmpty() -> R.string.error_email_empty
            !EMAIL_REGEX.matches(trimmedEmail) -> R.string.error_email_invalid
            else -> null
        }

        val passwordError = when {
            password.isEmpty() -> R.string.error_password_empty
            password.length < 6 -> R.string.error_password_too_short
            else -> null
        }

        return AuthValidationResult(
            emailErrorRes = emailError,
            passwordErrorRes = passwordError
        )
    }

    fun validateRegister(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): AuthValidationResult {
        val nameError = if (fullName.trim().isEmpty()) R.string.error_name_empty else null
        val loginValidation = validateLogin(email, password)
        val confirmError = when {
            confirmPassword.isEmpty() -> R.string.error_confirm_password_empty
            confirmPassword != password -> R.string.error_password_mismatch
            else -> null
        }

        return AuthValidationResult(
            nameErrorRes = nameError,
            emailErrorRes = loginValidation.emailErrorRes,
            passwordErrorRes = loginValidation.passwordErrorRes,
            confirmPasswordErrorRes = confirmError
        )
    }
}
