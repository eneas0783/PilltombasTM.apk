package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.DoseStatus
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.PilltombasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = when (intent.action) {
            ReminderConstants.ACTION_MARK_TAKEN -> DoseStatus.TAKEN
            ReminderConstants.ACTION_MARK_SKIPPED -> DoseStatus.SKIPPED
            else -> return
        }

        val itemId = intent.getLongExtra(ReminderConstants.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val slotId = intent.getLongExtra(ReminderConstants.EXTRA_SLOT_ID, 0L)
        val epochDay = intent.getLongExtra(ReminderConstants.EXTRA_EPOCH_DAY, 0L)
        val minuteOfDay = intent.getIntExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, 0)
        val dosageAmount = intent.getDoubleExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, 1.0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repo = PilltombasRepository(db)

                val lowStockItem = repo.recordDoseAction(
                    itemId = itemId,
                    slotId = slotId,
                    scheduledDateEpochDay = epochDay,
                    scheduledMinuteOfDay = minuteOfDay,
                    dosageAmount = dosageAmount,
                    status = status,
                    note = "Respondido pela notificação na tela de bloqueio"
                )

                if (status == DoseStatus.TAKEN) {
                    ReminderScheduler.cancelDoseAlarmAndNotification(
                        context = context,
                        itemId = itemId,
                        slotId = slotId,
                        epochDay = epochDay,
                        minuteOfDay = minuteOfDay
                    )
                } else if (!ReminderScheduler.hasPendingDoseAlarm(
                        context = context,
                        itemId = itemId,
                        slotId = slotId,
                        epochDay = epochDay,
                        minuteOfDay = minuteOfDay
                    )
                ) {
                    val repeatInterval = UserPreferencesRepository(context)
                        .getPreferencesOnce()
                        .repeatIntervalMinutes
                        .takeIf { it > 0 } ?: 5
                    ReminderScheduler.scheduleRepeatInMinutes(
                        context = context,
                        repeatMinutes = repeatInterval,
                        itemId = itemId,
                        slotId = slotId,
                        epochDay = epochDay,
                        minuteOfDay = minuteOfDay,
                        dosageAmount = dosageAmount,
                        nextRepeatCount = 1
                    )
                }

                if (lowStockItem != null) {
                    ReminderNotificationHelper.showRefillAlertNotification(context, lowStockItem)
                }

                context.sendBroadcast(
                    Intent(ReminderConstants.ACTION_DISMISS_ALERT_ACTIVITY).setPackage(context.packageName)
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
