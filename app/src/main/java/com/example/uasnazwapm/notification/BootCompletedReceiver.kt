package com.example.uasnazwapm.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receiver untuk menjadwalkan ulang seluruh alarm pengingat obat setelah perangkat di-restart.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            MedicineNotificationHelper.ensureNotificationChannels(context)
            MedicineNotificationHelper.rescheduleAllSavedReminders(context)
        }
    }
}
