package com.example.uasnazwapm.data.model

import androidx.annotation.StringRes
import com.example.uasnazwapm.R

/**
 * Daftar kategori obat yang tersedia di formulir tambah/ubah obat.
 */
enum class MedicineCategory(@param:StringRes val labelResId: Int) {
    GENERAL(R.string.category_general),
    ANTIBIOTIC(R.string.category_antibiotic),
    VITAMIN(R.string.category_vitamin),
    CHRONIC(R.string.category_chronic),
    PAIN_RELIEF(R.string.category_pain_relief),
    ALLERGY(R.string.category_allergy)
}

/**
 * Daftar bentuk sediaan obat.
 */
enum class MedicineForm(@param:StringRes val labelResId: Int) {
    TABLET(R.string.form_tablet),
    CAPSULE(R.string.form_capsule),
    SYRUP(R.string.form_syrup),
    DROPS(R.string.form_drops),
    OINTMENT(R.string.form_ointment),
    INHALER(R.string.form_inhaler)
}

/**
 * Status pencatatan konsumsi obat pada riwayat.
 */
enum class IntakeStatus(@param:StringRes val labelResId: Int) {
    TAKEN(R.string.status_taken),
    SKIPPED(R.string.status_skipped),
    MISSED(R.string.status_missed)
}
