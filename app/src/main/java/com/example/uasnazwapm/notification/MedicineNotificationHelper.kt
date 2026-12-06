package com.example.uasnazwapm.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import com.example.uasnazwapm.MainActivity
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.Medicine
import java.util.Calendar

/**
 * Helper untuk membuat kanal notifikasi bersuara nyaring, menjadwalkan alarm tepat waktu
 * melalui AlarmManager, dan menampilkan notifikasi pengingat minum obat & stok menipis.
 */
object MedicineNotificationHelper {

    const val KEY_MEDICINE_ID = "medicine_id"
    const val KEY_MEDICINE_NAME = "medicine_name"
    const val KEY_MEDICINE_DOSAGE = "medicine_dosage"
    const val KEY_REMINDER_HOUR = "reminder_hour"
    const val KEY_REMINDER_MINUTE = "reminder_minute"

    private const val PREFS_REMINDERS = "obatku_reminders_prefs"
    private val VIBRATION_PATTERN = longArrayOf(0L, 350L, 180L, 350L, 180L, 500L)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    private fun reminderSoundUri(context: Context): Uri {
        return Uri.parse(
            "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.obatku_reminder_chime}"
        )
    }

    fun ensureNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // Bersihkan kanal versi lama agar suara baru yang lebih nyaring langsung aktif
        manager.deleteNotificationChannel(NotificationConstants.CHANNEL_ID_REMINDER_LEGACY)
        manager.deleteNotificationChannel(NotificationConstants.CHANNEL_ID_STOCK_ALERT_LEGACY)

        val soundUri = reminderSoundUri(context)
        val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val reminderChannel = NotificationChannel(
            NotificationConstants.CHANNEL_ID_REMINDER,
            context.getString(R.string.notif_channel_reminder_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_reminder_desc)
            setSound(soundUri, alarmAudioAttributes)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            enableLights(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val stockChannel = NotificationChannel(
            NotificationConstants.CHANNEL_ID_STOCK_ALERT,
            context.getString(R.string.notif_channel_stock_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_stock_desc)
            setSound(soundUri, alarmAudioAttributes)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(stockChannel)
    }

    /**
     * Menjadwalkan pengingat tepat waktu menggunakan AlarmManager.
     */
    fun scheduleMedicineReminder(context: Context, medicine: Medicine) {
        if (medicine.id.isBlank()) return
        ensureNotificationChannels(context)

        // Hentikan penjadwalan WorkManager lama agar tidak duplikat
        WorkManager.getInstance(context).cancelUniqueWork("obatku_reminder_${medicine.id}")

        if (!medicine.reminderEnabled) {
            cancelMedicineReminder(context, medicine.id)
            return
        }

        val hour = medicine.reminderHour.coerceIn(0, 23)
        val minute = medicine.reminderMinute.coerceIn(0, 59)
        saveReminderToPrefs(context, medicine.id, hour, minute, medicine.name, medicine.dosage)

        val triggerAtMillis = computeNextTriggerMillis(hour, minute)
        scheduleAlarmAt(
            context = context,
            triggerAtMillis = triggerAtMillis,
            medicineId = medicine.id,
            medicineName = medicine.name,
            dosage = medicine.dosage,
            hour = hour,
            minute = minute,
            requestCode = medicine.id.hashCode()
        )
    }

    /**
     * Menyinkronkan seluruh pengingat aktif dari daftar obat pengguna.
     */
    fun syncMedicineReminders(context: Context, medicines: List<Medicine>) {
        medicines.forEach { medicine ->
            if (medicine.reminderEnabled) {
                scheduleMedicineReminder(context, medicine)
            } else {
                cancelMedicineReminder(context, medicine.id)
            }
        }
    }

    /**
     * Menjadwalkan ulang pengingat setelah perangkat melakukan restart.
     */
    fun rescheduleAllSavedReminders(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
        prefs.all.forEach { (medId, raw) ->
            val value = raw as? String ?: return@forEach
            val parts = value.split("|", limit = 4)
            if (parts.size < 4) return@forEach
            val hour = parts[0].toIntOrNull() ?: return@forEach
            val minute = parts[1].toIntOrNull() ?: return@forEach
            val name = parts[2]
            val dosage = parts[3]
            val triggerAtMillis = computeNextTriggerMillis(hour, minute)
            scheduleAlarmAt(
                context = context,
                triggerAtMillis = triggerAtMillis,
                medicineId = medId,
                medicineName = name,
                dosage = dosage,
                hour = hour,
                minute = minute,
                requestCode = medId.hashCode()
            )
        }
    }

    /**
     * Menjadwalkan pengingat tunda (snooze) beberapa menit dari sekarang.
     */
    fun scheduleSnoozeReminder(
        context: Context,
        medicineId: String,
        medicineName: String,
        dosage: String,
        hour: Int,
        minute: Int
    ) {
        val triggerAtMillis =
            System.currentTimeMillis() + NotificationConstants.SNOOZE_MINUTES * 60_000L
        scheduleAlarmAt(
            context = context,
            triggerAtMillis = triggerAtMillis,
            medicineId = medicineId,
            medicineName = medicineName,
            dosage = dosage,
            hour = hour,
            minute = minute,
            requestCode = ("snooze_$medicineId").hashCode()
        )
    }

    fun cancelMedicineReminder(context: Context, medicineId: String) {
        if (medicineId.isBlank()) return
        WorkManager.getInstance(context).cancelUniqueWork("obatku_reminder_$medicineId")
        removeReminderFromPrefs(context, medicineId)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        alarmManager.cancel(
            buildAlarmPendingIntent(
                context = context,
                medicineId = medicineId,
                medicineName = "",
                dosage = "",
                hour = 0,
                minute = 0,
                requestCode = medicineId.hashCode()
            )
        )
        alarmManager.cancel(
            buildAlarmPendingIntent(
                context = context,
                medicineId = medicineId,
                medicineName = "",
                dosage = "",
                hour = 0,
                minute = 0,
                requestCode = ("snooze_$medicineId").hashCode()
            )
        )
    }

    fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    private fun scheduleAlarmAt(
        context: Context,
        triggerAtMillis: Long,
        medicineId: String,
        medicineName: String,
        dosage: String,
        hour: Int,
        minute: Int,
        requestCode: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        val alarmPendingIntent = buildAlarmPendingIntent(
            context = context,
            medicineId = medicineId,
            medicineName = medicineName,
            dosage = dosage,
            hour = hour,
            minute = minute,
            requestCode = requestCode
        )

        val showAppIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showAppIntent),
                    alarmPendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmPendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                alarmPendingIntent
            )
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        medicineId: String,
        medicineName: String,
        dosage: String,
        hour: Int,
        minute: Int,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MedicineReminderReceiver::class.java).apply {
            action = NotificationConstants.ACTION_REMINDER_ALARM
            putExtra(KEY_MEDICINE_ID, medicineId)
            putExtra(KEY_MEDICINE_NAME, medicineName)
            putExtra(KEY_MEDICINE_DOSAGE, dosage)
            putExtra(KEY_REMINDER_HOUR, hour)
            putExtra(KEY_REMINDER_MINUTE, minute)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(
        context: Context,
        medicineId: String,
        medicineName: String,
        dosage: String,
        hour: Int = 8,
        minute: Int = 0
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannels(context)

        val notifId = medicineId.hashCode()
        val openAppIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            ("action_snooze_$medicineId").hashCode(),
            Intent(context, MedicineReminderReceiver::class.java).apply {
                action = NotificationConstants.ACTION_SNOOZE
                putExtra(KEY_MEDICINE_ID, medicineId)
                putExtra(KEY_MEDICINE_NAME, medicineName)
                putExtra(KEY_MEDICINE_DOSAGE, dosage)
                putExtra(KEY_REMINDER_HOUR, hour)
                putExtra(KEY_REMINDER_MINUTE, minute)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = PendingIntent.getBroadcast(
            context,
            ("action_dismiss_$medicineId").hashCode(),
            Intent(context, MedicineReminderReceiver::class.java).apply {
                action = NotificationConstants.ACTION_DISMISS
                putExtra(KEY_MEDICINE_ID, medicineId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(R.string.notif_reminder_title, medicineName)
        val body = context.getString(R.string.notif_reminder_body, dosage)
        val catBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_obatku_cat)
        }.getOrNull()

        val notification = NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ID_REMINDER)
            .setSmallIcon(R.drawable.ic_notifications)
            .setLargeIcon(catBitmap)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(reminderSoundUri(context))
            .setVibrate(VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(
                R.drawable.ic_schedule,
                context.getString(R.string.notif_action_snooze),
                snoozeIntent
            )
            .addAction(
                R.drawable.ic_check_circle,
                context.getString(R.string.notif_action_dismiss),
                dismissIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Aplikasi tetap berjalan normal jika izin notifikasi dicabut saat runtime
        }
    }

    fun showLowStockAlertIfNeeded(context: Context, medicine: Medicine) {
        if (medicine.stock > 5 || !hasNotificationPermission(context)) return
        ensureNotificationChannels(context)

        val title = context.getString(R.string.notif_low_stock_title, medicine.name)
        val body = if (medicine.stock <= 0) {
            context.getString(R.string.notif_empty_stock_body)
        } else {
            context.getString(R.string.notif_low_stock_body, medicine.stock)
        }

        val notification = NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ID_STOCK_ALERT)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(reminderSoundUri(context))
            .setVibrate(VIBRATION_PATTERN)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(("stock_${medicine.id}").hashCode(), notification)
        } catch (_: SecurityException) {
            // Aplikasi tetap berjalan normal jika izin ditolak
        }
    }

    private fun saveReminderToPrefs(
        context: Context,
        medicineId: String,
        hour: Int,
        minute: Int,
        name: String,
        dosage: String
    ) {
        val safeName = name.replace("|", " ")
        val safeDosage = dosage.replace("|", " ")
        context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .edit()
            .putString(medicineId, "$hour|$minute|$safeName|$safeDosage")
            .apply()
    }

    private fun removeReminderFromPrefs(context: Context, medicineId: String) {
        context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .edit()
            .remove(medicineId)
            .apply()
    }
}
