package com.example.uasnazwapm.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.uasnazwapm.R

/**
 * Worker latar belakang untuk menampilkan notifikasi pengingat jadwal minum obat.
 */
class MedicineReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val medicineId = inputData.getString(MedicineNotificationHelper.KEY_MEDICINE_ID).orEmpty()
        val medicineName = inputData.getString(MedicineNotificationHelper.KEY_MEDICINE_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: applicationContext.getString(R.string.app_name)
        val dosage = inputData.getString(MedicineNotificationHelper.KEY_MEDICINE_DOSAGE).orEmpty()

        MedicineNotificationHelper.showReminderNotification(
            context = applicationContext,
            medicineId = medicineId,
            medicineName = medicineName,
            dosage = dosage
        )
        return Result.success()
    }
}
