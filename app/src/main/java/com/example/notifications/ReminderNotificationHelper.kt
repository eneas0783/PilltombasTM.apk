package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskEntity
import com.example.util.DateTimeUtils

object ReminderNotificationHelper {

    const val CHANNEL_DOSE_ALARMS = "pilltombas_dose_alarm_v1"
    const val CHANNEL_REFILL_ALERTS = "pilltombas_refill_alert_v1"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val doseChannel = NotificationChannel(
            CHANNEL_DOSE_ALARMS,
            "Persistent Dose & Task Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority lock screen medication and task alerts that repeat until Taken or Skipped."
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 180, 350)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setBypassDnd(true)
        }

        val refillChannel = NotificationChannel(
            CHANNEL_REFILL_ALERTS,
            "Stock & Expiry Refill Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when medication stock drops to your refill threshold or approaches expiry."
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(doseChannel)
        manager.createNotificationChannel(refillChannel)
    }

    fun notificationId(itemId: Long, slotId: Long, epochDay: Long, minuteOfDay: Int): Int {
        val raw = (itemId * 31L + slotId * 17L + epochDay * 13L + minuteOfDay)
        return ((raw and 0x7FFFFFFFL) % 1_000_000L).toInt() + 10_000
    }

    fun showPersistentDoseNotification(
        context: Context,
        item: MedTaskEntity,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double,
        repeatCount: Int,
        prefs: AppPreferences
    ) {
        ensureChannels(context)
        val notifId = notificationId(item.id, slotId, epochDay, minuteOfDay)
        val doseText = if (item.kind == ItemKind.MEDICATION) {
            "${DateTimeUtils.formatDosage(dosageAmount)} ${item.unit}"
        } else {
            "Daily Task"
        }
        val timeText = DateTimeUtils.formatMinuteOfDay(minuteOfDay)
        val instructions = item.intakeInstructions.ifBlank {
            if (item.kind == ItemKind.MEDICATION) "Scheduled medication dose" else "Scheduled health task"
        }
        val repeatBadge = if (repeatCount > 0 && prefs.repeatIntervalMinutes > 0) {
            " • Reminder #${repeatCount + 1} (repeats every ${prefs.repeatIntervalMinutes}m)"
        } else if (prefs.repeatIntervalMinutes > 0) {
            " • Repeats every ${prefs.repeatIntervalMinutes}m until handled"
        } else {
            ""
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenIntent = Intent(context, ReminderAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(ReminderConstants.EXTRA_ITEM_ID, item.id)
            putExtra(ReminderConstants.EXTRA_SLOT_ID, slotId)
            putExtra(ReminderConstants.EXTRA_EPOCH_DAY, epochDay)
            putExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, minuteOfDay)
            putExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, dosageAmount)
            putExtra(ReminderConstants.EXTRA_ITEM_NAME, item.name)
            putExtra(ReminderConstants.EXTRA_ITEM_UNIT, item.unit)
            putExtra(ReminderConstants.EXTRA_IS_MEDICATION, item.kind == ItemKind.MEDICATION)
            putExtra(ReminderConstants.EXTRA_INSTRUCTIONS, instructions)
            putExtra(ReminderConstants.EXTRA_REPEAT_COUNT, repeatCount)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            notifId + 1_000_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderConstants.ACTION_MARK_TAKEN
            putExtra(ReminderConstants.EXTRA_ITEM_ID, item.id)
            putExtra(ReminderConstants.EXTRA_SLOT_ID, slotId)
            putExtra(ReminderConstants.EXTRA_EPOCH_DAY, epochDay)
            putExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, minuteOfDay)
            putExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, dosageAmount)
        }
        val takenPending = PendingIntent.getBroadcast(
            context,
            notifId + 2_000_000,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderConstants.ACTION_MARK_SKIPPED
            putExtra(ReminderConstants.EXTRA_ITEM_ID, item.id)
            putExtra(ReminderConstants.EXTRA_SLOT_ID, slotId)
            putExtra(ReminderConstants.EXTRA_EPOCH_DAY, epochDay)
            putExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, minuteOfDay)
            putExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, dosageAmount)
        }
        val skipPending = PendingIntent.getBroadcast(
            context,
            notifId + 3_000_000,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_DOSE_ALARMS)
            .setSmallIcon(R.drawable.ic_pill_notification)
            .setColor(0xFFD4AF37.toInt())
            .setContentTitle("${item.name} • $doseText")
            .setContentText("$timeText — $instructions")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$timeText • $doseText\n$instructions$repeatBadge")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(prefs.persistentLockScreenEnabled)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setContentIntent(openPending)
            .addAction(0, "✓ Taken", takenPending)
            .addAction(0, "✕ Skip", skipPending)

        if (prefs.fullScreenAlarmEnabled) {
            builder.setFullScreenIntent(fullScreenPending, true)
        }
        if (prefs.soundEnabled) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(soundUri)
        } else {
            builder.setSilent(true)
        }
        if (prefs.vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 350, 180, 350))
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on API 33+
        }
    }

    fun showRefillAlertNotification(context: Context, item: MedTaskEntity) {
        ensureChannels(context)
        val notifId = 900_000 + (item.id % 50_000).toInt()
        val remaining = DateTimeUtils.formatDosage(item.stockCount)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REFILL_ALERTS)
            .setSmallIcon(R.drawable.ic_pill_notification)
            .setColor(0xFFF59E0B.toInt())
            .setContentTitle("Refill Alert: ${item.name}")
            .setContentText("Only $remaining ${item.unit} remaining (threshold: ${DateTimeUtils.formatDosage(item.refillThreshold)}).")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pending)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    fun cancelNotification(context: Context, itemId: Long, slotId: Long, epochDay: Long, minuteOfDay: Int) {
        val notifId = notificationId(itemId, slotId, epochDay, minuteOfDay)
        NotificationManagerCompat.from(context).cancel(notifId)
    }
}
