package com.example

import com.example.data.local.AppPreferences
import com.example.data.local.BackupSettingsDto
import com.example.data.local.DoseEventEntity
import com.example.data.local.DoseStatus
import com.example.data.local.DurationType
import com.example.data.local.ExcludedOccurrenceBackupDto
import com.example.data.local.ExcludedOccurrenceEntity
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskBackupDto
import com.example.data.local.MedTaskEntity
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.PilltombasBackupPayload
import com.example.data.local.ScheduleSlotEntity
import com.example.data.local.ScheduleType
import com.example.data.repository.PilltombasRepository
import com.example.notifications.ReminderScheduler
import com.example.util.DateTimeUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PilltombasUnitTest {

    @Test
    fun backupPayloadMoshiRoundTripWorks() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(PilltombasBackupPayload::class.java)
        val payload = PilltombasBackupPayload(
            schemaVersion = 2,
            exportedAtMillis = 1_700_000_000_000L,
            items = listOf(
                MedTaskBackupDto(
                    id = 1L,
                    name = "Magnesium",
                    kind = ItemKind.MEDICATION.name,
                    unit = "mg",
                    defaultDosageAmount = 200.0,
                    intakeInstructions = "Antes de dormir",
                    notes = "",
                    scheduleType = ScheduleType.DAILY.name,
                    daysOfWeekMask = 127,
                    intervalValue = 1,
                    durationType = DurationType.ONGOING.name,
                    durationDays = null,
                    startDateEpochDay = 20000L,
                    endDateEpochDay = null,
                    trackStock = true,
                    stockCount = 24.0,
                    refillThreshold = 5.0,
                    expiryDateEpochDay = null,
                    isActive = true,
                    createdAtMillis = 1_700_000_000_000L,
                    updatedAtMillis = 1_700_000_000_000L
                )
            ),
            slots = emptyList(),
            doseEvents = emptyList(),
            dosageChanges = emptyList(),
            excludedOccurrences = listOf(
                ExcludedOccurrenceBackupDto(id = 1L, itemId = 1L, excludedEpochDay = 20005L)
            ),
            healthLogs = emptyList(),
            settings = BackupSettingsDto(repeatIntervalMinutes = 5)
        )

        val json = adapter.toJson(payload)
        val decoded = adapter.fromJson(json)!!
        assertEquals("Magnesium", decoded.items.first().name)
        assertEquals(5, decoded.settings.repeatIntervalMinutes)
        assertEquals(1, decoded.excludedOccurrences.size)
        assertEquals(20005L, decoded.excludedOccurrences.first().excludedEpochDay)
    }

    @Test
    fun oneTimeScheduleMatchesOnlyChosenFutureDate() {
        val today = DateTimeUtils.todayEpochDay()
        val targetFutureDay = today + 5L
        val oneTimeItem = MedTaskEntity(
            id = 10L,
            name = "Exame de Sangue",
            kind = ItemKind.TASK,
            unit = "tarefa",
            defaultDosageAmount = 1.0,
            scheduleType = ScheduleType.ONE_TIME,
            durationType = DurationType.FOR_X_DAYS,
            durationDays = 1,
            startDateEpochDay = targetFutureDay,
            endDateEpochDay = targetFutureDay
        )

        assertFalse(PilltombasRepository.isScheduledOnDay(oneTimeItem, today))
        assertFalse(PilltombasRepository.isScheduledOnDay(oneTimeItem, targetFutureDay - 1L))
        assertTrue(PilltombasRepository.isScheduledOnDay(oneTimeItem, targetFutureDay))
        assertFalse(PilltombasRepository.isScheduledOnDay(oneTimeItem, targetFutureDay + 1L))
        assertEquals(targetFutureDay, PilltombasRepository.effectiveEndDay(oneTimeItem))
    }

    @Test
    fun recurringFutureSchedulePopulatesMatchingDatesAndRespectsSingleDateExclusion() {
        val today = DateTimeUtils.todayEpochDay()
        val futureStart = today + 3L
        val recurringItem = MedTaskEntity(
            id = 20L,
            name = "Vitamina C",
            kind = ItemKind.MEDICATION,
            unit = "comprimidos",
            defaultDosageAmount = 1.0,
            scheduleType = ScheduleType.DAILY,
            durationType = DurationType.FOR_X_DAYS,
            durationDays = 5,
            startDateEpochDay = futureStart
        )
        val details = MedTaskWithDetails(
            item = recurringItem,
            slots = listOf(ScheduleSlotEntity(id = 100L, itemId = 20L, minuteOfDay = 9 * 60, dosageAmount = 1.0)),
            dosageChanges = emptyList(),
            excludedDates = listOf(ExcludedOccurrenceEntity(id = 1L, itemId = 20L, excludedEpochDay = futureStart + 1L))
        )

        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), today).isEmpty())
        assertEquals(1, PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart).size)
        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 1L).isEmpty())
        assertEquals(1, PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 2L).size)
        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 5L).isEmpty())
    }

    @Test
    fun weekdayLabelsAndDefaultRepeatAlarmSettingsArePtBrAndFiveMinutes() {
        val shortDays = (0..6).map { DateTimeUtils.dayShortName(it) }
        assertEquals(listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"), shortDays)

        val fullDays = (0..6).map { DateTimeUtils.dayFullName(it) }
        assertEquals(listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"), fullDays)

        val defaults = AppPreferences()
        assertEquals(5, defaults.repeatIntervalMinutes)
        assertTrue(defaults.persistentLockScreenEnabled)

        val codeA = ReminderScheduler.requestCodeFor(1L, 10L, 20000L, 480)
        val codeB = ReminderScheduler.requestCodeFor(1L, 10L, 20001L, 480)
        assertNotEquals(codeA, codeB)
    }

    @Test
    fun collectOverdueInstancesIncludesPendingAndSkippedFromPreviousDaysOnly() {
        val today = DateTimeUtils.todayEpochDay()
        val item = MedTaskEntity(
            id = 50L,
            name = "Ômega 3",
            kind = ItemKind.MEDICATION,
            unit = "cápsulas",
            defaultDosageAmount = 1.0,
            scheduleType = ScheduleType.DAILY,
            durationType = DurationType.ONGOING,
            startDateEpochDay = today - 4L
        )
        val slot = ScheduleSlotEntity(id = 501L, itemId = 50L, minuteOfDay = 8 * 60, dosageAmount = 1.0)
        val details = MedTaskWithDetails(
            item = item,
            slots = listOf(slot),
            dosageChanges = emptyList(),
            // today - 3 excluded
            excludedDates = listOf(ExcludedOccurrenceEntity(id = 1L, itemId = 50L, excludedEpochDay = today - 3L))
        )

        val events = listOf(
            // today - 4: TAKEN -> should NOT appear
            DoseEventEntity(
                id = 1L,
                itemId = 50L,
                slotId = 501L,
                scheduledDateEpochDay = today - 4L,
                scheduledMinuteOfDay = 8 * 60,
                dosageAmount = 1.0,
                unitSnapshot = "cápsulas",
                status = DoseStatus.TAKEN,
                actionTimeMillis = 1000L
            ),
            // today - 2: SKIPPED -> SHOULD appear
            DoseEventEntity(
                id = 2L,
                itemId = 50L,
                slotId = 501L,
                scheduledDateEpochDay = today - 2L,
                scheduledMinuteOfDay = 8 * 60,
                dosageAmount = 1.0,
                unitSnapshot = "cápsulas",
                status = DoseStatus.SKIPPED,
                actionTimeMillis = 2000L
            )
            // today - 1: PENDING (no event) -> SHOULD appear
            // today: PENDING (no event) -> should NOT appear in previous-day overdue
        )

        val overdue = PilltombasRepository.collectOverdueInstances(
            itemsWithDetails = listOf(details),
            allEvents = events,
            todayEpochDay = today
        )

        assertEquals(2, overdue.size)
        assertEquals(today - 1L, overdue[0].scheduledDateEpochDay)
        assertFalse(overdue[0].isHandled)
        assertEquals(today - 2L, overdue[1].scheduledDateEpochDay)
        assertTrue(overdue[1].isSkipped)
    }

    @Test
    fun computeNextTriggerMillisForClockTimePicksTodayOrTomorrowCorrectly() {
        val baseCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 16, 14, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nowMillis = baseCal.timeInMillis

        // 16:45 same day -> should remain Dec 16 16:45
        val laterTodayMillis = ReminderScheduler.computeNextTriggerMillisForClockTime(16, 45, nowMillis)
        val laterCal = java.util.Calendar.getInstance().apply { timeInMillis = laterTodayMillis }
        assertEquals(16, laterCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(16, laterCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(45, laterCal.get(java.util.Calendar.MINUTE))

        // 09:15 already passed on Dec 16 -> should roll to Dec 17 09:15
        val tomorrowMillis = ReminderScheduler.computeNextTriggerMillisForClockTime(9, 15, nowMillis)
        val tomorrowCal = java.util.Calendar.getInstance().apply { timeInMillis = tomorrowMillis }
        assertEquals(17, tomorrowCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(9, tomorrowCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(15, tomorrowCal.get(java.util.Calendar.MINUTE))
    }
}
