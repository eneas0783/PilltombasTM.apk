package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.PilltombasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(ReminderConstants.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val slotId = intent.getLongExtra(ReminderConstants.EXTRA_SLOT_ID, 0L)
        val epochDay = intent.getLongExtra(ReminderConstants.EXTRA_EPOCH_DAY, 0L)
        val minuteOfDay = intent.getIntExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, 0)
        val dosageAmount = intent.getDoubleExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, 1.0)
        val repeatCount = intent.getIntExtra(ReminderConstants.EXTRA_REPEAT_COUNT, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repo = PilltombasRepository(db)
                val prefsRepo = UserPreferencesRepository(context)

                val existingEvent = repo.findDoseEvent(itemId, slotId, epochDay, minuteOfDay)
                if (existingEvent != null) {
                    ReminderScheduler.cancelDoseAlarmAndNotification(
                        context, itemId, slotId, epochDay, minuteOfDay
                    )
                    return@launch
                }

                val details = repo.getItemWithDetailsById(itemId)
                if (details == null || !details.item.isActive) {
                    return@launch
                }

                val prefs = prefsRepo.getPreferencesOnce()
                ReminderNotificationHelper.showPersistentDoseNotification(
                    context = context,
                    item = details.item,
                    slotId = slotId,
                    epochDay = epochDay,
                    minuteOfDay = minuteOfDay,
                    dosageAmount = dosageAmount,
                    repeatCount = repeatCount,
                    prefs = prefs
                )

                // Re-trigger every 5 minutes (or user-configured repeat interval) until explicitly Taken or Skipped
                if (prefs.repeatIntervalMinutes > 0 && repeatCount < 72) {
                    ReminderScheduler.scheduleRepeatInMinutes(
                        context = context,
                        repeatMinutes = prefs.repeatIntervalMinutes,
                        itemId = itemId,
                        slotId = slotId,
                        epochDay = epochDay,
                        minuteOfDay = minuteOfDay,
                        dosageAmount = dosageAmount,
                        nextRepeatCount = repeatCount + 1
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
