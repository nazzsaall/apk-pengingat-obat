package com.example.uasnazwapm

import com.example.uasnazwapm.notification.MedicineNotificationHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NotificationTimingTest {

    @Test
    fun `computeNextTriggerMillis always returns a future time within 24 hours`() {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val target = MedicineNotificationHelper.computeNextTriggerMillis(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE)
        )
        val diff = target - now
        assertTrue(diff > 0L)
        assertTrue(diff <= 24L * 60L * 60L * 1000L + 60_000L)
    }
}
