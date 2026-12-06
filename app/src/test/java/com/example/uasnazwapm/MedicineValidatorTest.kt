package com.example.uasnazwapm

import com.example.uasnazwapm.util.MedicineValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicineValidatorTest {

    @Test
    fun `valid input passes validation`() {
        val result = MedicineValidator.validate(
            name = "Paracetamol 500mg",
            dosage = "1 tablet",
            stockText = "12",
            frequency = "3x sehari sesudah makan"
        )
        assertTrue(result.isValid)
        assertNull(result.nameErrorRes)
        assertNull(result.dosageErrorRes)
        assertNull(result.stockErrorRes)
        assertNull(result.frequencyErrorRes)
    }

    @Test
    fun `empty fields fail validation with specific errors`() {
        val result = MedicineValidator.validate(
            name = "   ",
            dosage = "",
            stockText = "",
            frequency = ""
        )
        assertFalse(result.isValid)
        assertEquals(R.string.error_medicine_name_empty, result.nameErrorRes)
        assertEquals(R.string.error_medicine_dosage_empty, result.dosageErrorRes)
        assertEquals(R.string.error_medicine_stock_empty, result.stockErrorRes)
        assertEquals(R.string.error_medicine_frequency_empty, result.frequencyErrorRes)
    }

    @Test
    fun `negative or non numeric stock fails validation`() {
        val negativeResult = MedicineValidator.validate("Vitamin C", "1 tablet", "-3", "1x sehari")
        assertFalse(negativeResult.isValid)
        assertEquals(R.string.error_medicine_stock_invalid, negativeResult.stockErrorRes)

        val nonNumericResult = MedicineValidator.validate("Vitamin C", "1 tablet", "abc", "1x sehari")
        assertFalse(nonNumericResult.isValid)
        assertEquals(R.string.error_medicine_stock_invalid, nonNumericResult.stockErrorRes)
    }
}
