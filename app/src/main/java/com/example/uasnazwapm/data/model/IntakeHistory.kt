package com.example.uasnazwapm.data.model

/**
 * Model catatan riwayat konsumsi obat harian pengguna di Cloud Firestore.
 */
data class IntakeHistory(
    val id: String = "",
    val userId: String = "",
    val medicineId: String = "",
    val medicineName: String = "",
    val dosage: String = "",
    val status: String = IntakeStatus.TAKEN.name,
    val timestamp: Long = System.currentTimeMillis()
)
