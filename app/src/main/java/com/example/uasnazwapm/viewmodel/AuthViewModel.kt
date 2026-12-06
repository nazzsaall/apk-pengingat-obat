package com.example.uasnazwapm.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.UserSession
import com.example.uasnazwapm.data.repository.AuthRepository
import com.example.uasnazwapm.data.repository.AuthResult
import com.example.uasnazwapm.util.AuthValidationResult
import com.example.uasnazwapm.util.AuthValidator
import com.example.uasnazwapm.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Representasi state UI untuk alur Login, Registrasi, dan status sesi pengguna.
 */
data class AuthUiState(
    val isLoading: Boolean = false,
    val validation: AuthValidationResult = AuthValidationResult(),
    @param:StringRes val generalErrorRes: Int? = null,
    val isAuthenticated: Boolean = false,
    val currentUser: UserSession? = null
)

/**
 * ViewModel autentikasi yang mengelola validasi form, pemanggilan Firebase Auth, dan sesi pengguna.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = authRepository.getCurrentUser() != null,
            currentUser = authRepository.getCurrentUser()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Memeriksa apakah terdapat sesi FirebaseAuth yang masih aktif.
     */
    fun isUserLoggedIn(): Boolean = authRepository.getCurrentUser() != null

    /**
     * Menyegarkan data profil sesi pengguna yang sedang aktif.
     */
    fun refreshCurrentUser() {
        val user = authRepository.getCurrentUser()
        _uiState.update {
            it.copy(
                isAuthenticated = user != null,
                currentUser = user
            )
        }
    }

    /**
     * Memvalidasi input lalu menjalankan proses login Firebase Auth.
     */
    fun login(email: String, password: String) {
        val validation = AuthValidator.validateLogin(email, password)
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    validation = validation,
                    generalErrorRes = null
                )
            }
            return
        }

        // Pastikan perangkat terhubung ke internet sebelum menghubungi Firebase
        if (!NetworkUtils.isInternetAvailable(getApplication())) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    validation = AuthValidationResult(),
                    generalErrorRes = R.string.error_no_internet
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                validation = AuthValidationResult(),
                generalErrorRes = null
            )
        }

        viewModelScope.launch {
            when (val result = authRepository.login(email, password)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            currentUser = result.data,
                            generalErrorRes = null
                        )
                    }
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            generalErrorRes = result.messageResId
                        )
                    }
                }
            }
        }
    }

    /**
     * Memvalidasi input lalu mendaftarkan akun baru ke Firebase Auth.
     */
    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        val validation = AuthValidator.validateRegister(
            fullName = fullName,
            email = email,
            password = password,
            confirmPassword = confirmPassword
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    validation = validation,
                    generalErrorRes = null
                )
            }
            return
        }

        if (!NetworkUtils.isInternetAvailable(getApplication())) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    validation = AuthValidationResult(),
                    generalErrorRes = R.string.error_no_internet
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                validation = AuthValidationResult(),
                generalErrorRes = null
            )
        }

        viewModelScope.launch {
            when (val result = authRepository.register(fullName, email, password)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            currentUser = result.data,
                            generalErrorRes = null
                        )
                    }
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            generalErrorRes = result.messageResId
                        )
                    }
                }
            }
        }
    }

    /**
     * Menghapus pesan error form dan banner saat pengguna memperbaiki input atau berpindah layar.
     */
    fun clearErrors() {
        _uiState.update {
            it.copy(
                validation = AuthValidationResult(),
                generalErrorRes = null
            )
        }
    }

    /**
     * Melakukan logout pengguna dari Firebase Auth dan membersihkan state sesi.
     */
    fun logout() {
        authRepository.logout()
        _uiState.update {
            AuthUiState(
                isLoading = false,
                isAuthenticated = false,
                currentUser = null
            )
        }
    }
}
