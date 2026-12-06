package com.example.uasnazwapm.notification

/**
 * Konstanta kanal notifikasi dan pengenal aksi untuk pengingat obat dan peringatan stok.
 */
object NotificationConstants {
    const val CHANNEL_ID_REMINDER_LEGACY = "obatku_reminder_channel"
    const val CHANNEL_ID_REMINDER = "obatku_reminder_channel_v2"
    const val CHANNEL_ID_STOCK_ALERT = "obatku_stock_alert_channel_v2"
    const val CHANNEL_ID_STOCK_ALERT_LEGACY = "obatku_stock_alert_channel"
    const val SNOOZE_MINUTES = 10

    const val ACTION_REMINDER_ALARM = "com.example.uasnazwapm.ACTION_REMINDER_ALARM"
    const val ACTION_SNOOZE = "com.example.uasnazwapm.ACTION_SNOOZE"
    const val ACTION_DISMISS = "com.example.uasnazwapm.ACTION_DISMISS"
}
