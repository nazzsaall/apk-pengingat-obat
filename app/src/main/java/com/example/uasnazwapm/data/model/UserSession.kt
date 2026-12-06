package com.example.uasnazwapm.data.model

/**
 * Informasi ringkas akun pengguna yang sedang masuk pada sesi Firebase Auth.
 */
data class UserSession(
    val uid: String,
    val displayName: String,
    val email: String
)
