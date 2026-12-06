package com.example.uasnazwapm.data.repository

import androidx.annotation.StringRes
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.UserSession
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Hasil operasi autentikasi untuk diproses oleh ViewModel.
 */
sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Error(@param:StringRes val messageResId: Int) : AuthResult<Nothing>
}

/**
 * Repository autentikasi pengguna berbasis Firebase Authentication (Email/Password).
 */
class AuthRepository {

    private fun getFirebaseAuth(): FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (_: IllegalStateException) {
        null
    }

    /**
     * Mengambil sesi pengguna saat ini jika sudah masuk, atau null jika belum masuk.
     */
    fun getCurrentUser(): UserSession? {
        val user = getFirebaseAuth()?.currentUser ?: return null
        return user.toUserSession()
    }

    /**
     * Melakukan proses masuk dengan email dan kata sandi ke Firebase Authentication.
     */
    suspend fun login(email: String, password: String): AuthResult<UserSession> {
        val auth = getFirebaseAuth() ?: return AuthResult.Error(R.string.error_auth_general)
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
            val user = result.user ?: return AuthResult.Error(R.string.error_auth_general)
            AuthResult.Success(user.toUserSession())
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseException(e))
        }
    }

    /**
     * Mendaftarkan akun baru lalu menyimpan nama lengkap ke profil Firebase pengguna.
     */
    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): AuthResult<UserSession> {
        val auth = getFirebaseAuth() ?: return AuthResult.Error(R.string.error_auth_general)
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).awaitResult()
            val user = result.user ?: return AuthResult.Error(R.string.error_auth_general)

            // Menyimpan nama lengkap pengguna ke profil Firebase Auth
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.trim())
                .build()
            try {
                user.updateProfile(profileUpdates).awaitResult()
            } catch (_: Exception) {
                // Jika update nama gagal sementara, akun tetap berhasil dibuat
            }

            val updatedUser = auth.currentUser ?: user
            AuthResult.Success(updatedUser.toUserSession(fallbackName = fullName.trim()))
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseException(e))
        }
    }

    /**
     * Mengakhiri sesi pengguna saat ini.
     */
    fun logout() {
        getFirebaseAuth()?.signOut()
    }

    private fun FirebaseUser.toUserSession(fallbackName: String = ""): UserSession {
        val userEmail = email.orEmpty()
        val name = displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName.takeIf { it.isNotBlank() }
            ?: userEmail.substringBefore("@")
        return UserSession(
            uid = uid,
            displayName = name,
            email = userEmail
        )
    }

    /**
     * Memetakan exception dari Firebase ke pesan error berbahasa Indonesia yang jelas.
     */
    @StringRes
    private fun mapFirebaseException(exception: Exception): Int {
        if (exception is FirebaseNetworkException) {
            return R.string.error_no_internet
        }
        if (exception is FirebaseTooManyRequestsException) {
            return R.string.error_too_many_requests
        }
        if (exception is FirebaseAuthUserCollisionException) {
            return R.string.error_email_already_registered
        }
        if (exception is FirebaseAuthWeakPasswordException) {
            return R.string.error_password_too_short
        }
        if (exception is FirebaseAuthInvalidCredentialsException ||
            exception is FirebaseAuthInvalidUserException
        ) {
            val code = (exception as? FirebaseAuthException)?.errorCode
            return when (code) {
                "ERROR_USER_DISABLED" -> R.string.error_user_disabled
                "ERROR_INVALID_EMAIL" -> R.string.error_email_invalid
                else -> R.string.error_invalid_credentials
            }
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.error_email_already_registered
                "ERROR_INVALID_EMAIL" -> R.string.error_email_invalid
                "ERROR_WEAK_PASSWORD" -> R.string.error_password_too_short
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND",
                "ERROR_INVALID_CREDENTIAL" -> R.string.error_invalid_credentials
                "ERROR_USER_DISABLED" -> R.string.error_user_disabled
                "ERROR_TOO_MANY_REQUESTS" -> R.string.error_too_many_requests
                "ERROR_NETWORK_REQUEST_FAILED" -> R.string.error_no_internet
                else -> R.string.error_auth_general
            }
        }
        return R.string.error_auth_general
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                continuation.resume(task.result as T)
            } else {
                val exception = task.exception
                    ?: IllegalStateException("Firebase task failed without exception")
                continuation.resumeWithException(exception)
            }
        }
    }
}
