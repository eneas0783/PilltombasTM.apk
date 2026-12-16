package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.ScheduleType
import com.example.data.repository.PilltombasRepository
import com.example.util.DateTimeUtils

object ReminderConstants {
    const val ACTION_FIRE_REMINDER = "com.example.pilltombas.ACTION_FIRE_REMINDER"
    const val ACTION_MARK_TAKEN = "com.example.pilltombas.ACTION_MARK_TAKEN"
    const val ACTION_MARK_SKIPPED = "com.example.pilltombas.ACTION_MARK_SKIPPED"
    const val ACTION_DISMISS_ALERT_ACTIVITY = "com.example.pilltombas.ACTION_DISMISS_ALERT_ACTIVITY"

    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_SLOT_ID = "extra_slot_id"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_MINUTE_OF_DAY = "extra_minute_of_day"
    const val EXTRA_DOSAGE_AMOUNT = "extra_dosage_amount"
    const val EXTRA_REPEAT_COUNT = "extra_repeat_count"
    const val EXTRA_ITEM_NAME = "extra_item_name"
    const val EXTRA_ITEM_UNIT = "extra_item_unit"
    const val EXTRA_IS_MEDICATION = "extra_is_medication"
    const val EXTRA_INSTRUCTIONS = "extra_instructions"
}

object ReminderScheduler {

    fun requestCodeFor(itemId: Long, slotId: Long, epochDay: Long, minuteOfDay: Int): Int {
        val hash = (itemId * 97L + slotId * 53L + epochDay * 31L + minuteOfDay)
        return ((hash and 0x7FFFFFFFL) % 900_000L).toInt() + 50_000
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun hasPendingDoseAlarm(
        context: Context,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int
    ): Boolean {
        val reqCode = requestCodeFor(itemId, slotId, epochDay, minuteOfDay)
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderConstants.ACTION_FIRE_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) != null
    }

    suspend fun rescheduleAllUpcoming(context: Context) {
        val db = AppDatabase.getInstance(context)
        val repo = PilltombasRepository(db)
        val allActive = repo.getAllActiveWithDetailsOnce()
        val today = DateTimeUtils.todayEpochDay()
        val nowMillis = System.currentTimeMillis()

        val days = (0L..14L).map { today + it }
        var scheduledCount = 0
        for (day in days) {
            val events = repo.getEventsInRange(day, day)
            val instances = repo.expandScheduleForDay(allActive, events, day)
            for (instance in instances) {
                if (instance.isTaken) {
                    cancelDoseAlarmAndNotification(
                        context = context,
                        itemId = instance.item.id,
                        slotId = instance.slotId,
                        epochDay = day,
                        minuteOfDay = instance.scheduledMinuteOfDay
                    )
                    continue
                }
                if (scheduledCount >= 180) break
                val triggerAt = DateTimeUtils.epochDayAndMinuteToMillis(day, instance.scheduledMinuteOfDay)
                val alreadyPending = hasPendingDoseAlarm(
                    context = context,
                    itemId = instance.item.id,
                    slotId = instance.slotId,
                    epochDay = day,
                    minuteOfDay = instance.scheduledMinuteOfDay
                )
                // Se um alarme de repetição de 5 min já estiver armado para uma dose pendente/pulada, não sobrescrever repeatCount
                if (alreadyPending && triggerAt <= nowMillis) {
                    scheduledCount++
                    continue
                }
                // Agenda instâncias futuras (ou dentro de 1 min de tolerância) sem disparar enxurrada de horários antigos
                if (triggerAt >= nowMillis - 60_000L) {
                    scheduleDoseAlarmAt(
                        context = context,
                        triggerAtMillis = maxOf(triggerAt, nowMillis + 1_000L),
                        itemId = instance.item.id,
                        slotId = instance.slotId,
                        epochDay = day,
                        minuteOfDay = instance.scheduledMinuteOfDay,
                        dosageAmount = instance.dosageAmount,
                        repeatCount = 0
                    )
                    scheduledCount++
                }
            }
        }
    }

    fun scheduleDoseAlarmAt(
        context: Context,
        triggerAtMillis: Long,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double,
        repeatCount: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = requestCodeFor(itemId, slotId, epochDay, minuteOfDay)

        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderConstants.ACTION_FIRE_REMINDER
            putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
            putExtra(ReminderConstants.EXTRA_SLOT_ID, slotId)
            putExtra(ReminderConstants.EXTRA_EPOCH_DAY, epochDay)
            putExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, minuteOfDay)
            putExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, dosageAmount)
            putExtra(ReminderConstants.EXTRA_REPEAT_COUNT, repeatCount)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppIntent = Intent(context, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            reqCode + 2_000_000,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent),
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                    return
                } catch (_: SecurityException) {
                    // Fallback abaixo
                }
            }
        }
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun scheduleRepeatInMinutes(
        context: Context,
        repeatMinutes: Int,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double,
        nextRepeatCount: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (repeatMinutes <= 0) return
        val triggerAt = nowMillis + repeatMinutes * 60_000L
        scheduleDoseAlarmAt(
            context = context,
            triggerAtMillis = triggerAt,
            itemId = itemId,
            slotId = slotId,
            epochDay = epochDay,
            minuteOfDay = minuteOfDay,
            dosageAmount = dosageAmount,
            repeatCount = nextRepeatCount
        )
    }

    fun computeNextTriggerMillisForClockTime(
        hourOfDay: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(java.util.Calendar.MINUTE, minute.coerceIn(0, 59))
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun snoozeDoseAlarmUntil(
        context: Context,
        triggerAtMillis: Long,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double
    ) {
        cancelDoseAlarmAndNotification(
            context = context,
            itemId = itemId,
            slotId = slotId,
            epochDay = epochDay,
            minuteOfDay = minuteOfDay
        )
        scheduleDoseAlarmAt(
            context = context,
            triggerAtMillis = triggerAtMillis,
            itemId = itemId,
            slotId = slotId,
            epochDay = epochDay,
            minuteOfDay = minuteOfDay,
            dosageAmount = dosageAmount,
            repeatCount = 0
        )
    }

    fun cancelDoseAlarmOnly(
        context: Context,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = requestCodeFor(itemId, slotId, epochDay, minuteOfDay)
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderConstants.ACTION_FIRE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelDoseAlarmAndNotification(
        context: Context,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int
    ) {
        cancelDoseAlarmOnly(context, itemId, slotId, epochDay, minuteOfDay)
        ReminderNotificationHelper.cancelNotification(context, itemId, slotId, epochDay, minuteOfDay)
    }

    fun cancelAlarmsForItemOnDay(
        context: Context,
        details: MedTaskWithDetails,
        epochDay: Long
    ) {
        val item = details.item
        val sortedSlots = details.slots.sortedBy { it.minuteOfDay }
        if (item.scheduleType == ScheduleType.INTERVAL_HOURS) {
            val startMin = sortedSlots.firstOrNull()?.minuteOfDay ?: (8 * 60)
            val stepMinutes = item.intervalValue.coerceIn(1, 24) * 60
            var currentMin = startMin
            var idx = 0
            while (currentMin < 1440 && idx < 24) {
                val syntheticSlotId = -(item.id * 100L + idx + 1L)
                cancelDoseAlarmAndNotification(context, item.id, syntheticSlotId, epochDay, currentMin)
                currentMin += stepMinutes
                idx++
            }
        } else if (sortedSlots.isEmpty()) {
            cancelDoseAlarmAndNotification(context, item.id, -item.id, epochDay, 8 * 60)
        } else {
            sortedSlots.forEach { slot ->
                cancelDoseAlarmAndNotification(context, item.id, slot.id, epochDay, slot.minuteOfDay)
            }
        }
    }

    fun cancelUpcomingAlarmsForItem(
        context: Context,
        details: MedTaskWithDetails,
        startEpochDay: Long,
        endEpochDay: Long
    ) {
        for (day in startEpochDay..endEpochDay) {
            cancelAlarmsForItemOnDay(context, details, day)
        }
    }
}
