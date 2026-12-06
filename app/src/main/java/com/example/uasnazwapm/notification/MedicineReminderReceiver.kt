package com.example.uasnazwapm.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.Medicine

/**
 * Receiver untuk memicu notifikasi pengingat obat tepat waktu serta menangani aksi Tunda/Tutup.
 */
class MedicineReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val medicineId = intent.getStringExtra(MedicineNotificationHelper.KEY_MEDICINE_ID).orEmpty()
        val medicineName = intent.getStringExtra(MedicineNotificationHelper.KEY_MEDICINE_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.app_name)
        val dosage = intent.getStringExtra(MedicineNotificationHelper.KEY_MEDICINE_DOSAGE).orEmpty()
        val hour = intent.getIntExtra(MedicineNotificationHelper.KEY_REMINDER_HOUR, 8)
        val minute = intent.getIntExtra(MedicineNotificationHelper.KEY_REMINDER_MINUTE, 0)

        when (action) {
            NotificationConstants.ACTION_REMINDER_ALARM -> {
                MedicineNotificationHelper.showReminderNotification(
                    context = context,
                    medicineId = medicineId,
                    medicineName = medicineName,
                    dosage = dosage,
                    hour = hour,
                    minute = minute
                )
                // Jadwalkan ulang alarm harian untuk hari berikutnya
                if (medicineId.isNotBlank()) {
                    MedicineNotificationHelper.scheduleMedicineReminder(
                        context = context,
                        medicine = Medicine(
                            id = medicineId,
                            name = medicineName,
                            dosage = dosage,
                            reminderHour = hour,
                            reminderMinute = minute,
                            reminderEnabled = true
                        )
                    )
                }
            }

            NotificationConstants.ACTION_SNOOZE -> {
                if (medicineId.isNotBlank()) {
                    NotificationManagerCompat.from(context).cancel(medicineId.hashCode())
                    MedicineNotificationHelper.scheduleSnoozeReminder(
                        context = context,
                        medicineId = medicineId,
                        medicineName = medicineName,
                        dosage = dosage,
                        hour = hour,
                        minute = minute
                    )
                }
            }

            NotificationConstants.ACTION_DISMISS -> {
                if (medicineId.isNotBlank()) {
                    NotificationManagerCompat.from(context).cancel(medicineId.hashCode())
                }
            }
        }
    }
}
