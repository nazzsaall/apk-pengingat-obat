package com.example.uasnazwapm.util

import androidx.annotation.StringRes
import com.example.uasnazwapm.R

/**
 * Hasil validasi form tambah/ubah data obat.
 */
data class MedicineValidationResult(
    @param:StringRes val nameErrorRes: Int? = null,
    @param:StringRes val dosageErrorRes: Int? = null,
    @param:StringRes val stockErrorRes: Int? = null,
    @param:StringRes val frequencyErrorRes: Int? = null
) {
    val isValid: Boolean
        get() = nameErrorRes == null &&
            dosageErrorRes == null &&
            stockErrorRes == null &&
            frequencyErrorRes == null
}

/**
 * Validator input form data obat.
 */
object MedicineValidator {

    fun validate(
        name: String,
        dosage: String,
        stockText: String,
        frequency: String
    ): MedicineValidationResult {
        val trimmedName = name.trim()
        val trimmedDosage = dosage.trim()
        val trimmedStock = stockText.trim()
        val trimmedFrequency = frequency.trim()

        val nameError = if (trimmedName.isEmpty()) R.string.error_medicine_name_empty else null
        val dosageError = if (trimmedDosage.isEmpty()) R.string.error_medicine_dosage_empty else null
        val stockValue = trimmedStock.toIntOrNull()
        val stockError = when {
            trimmedStock.isEmpty() -> R.string.error_medicine_stock_empty
            stockValue == null || stockValue < 0 -> R.string.error_medicine_stock_invalid
            else -> null
        }
        val frequencyError =
            if (trimmedFrequency.isEmpty()) R.string.error_medicine_frequency_empty else null

        return MedicineValidationResult(
            nameErrorRes = nameError,
            dosageErrorRes = dosageError,
            stockErrorRes = stockError,
            frequencyErrorRes = frequencyError
        )
    }
}
