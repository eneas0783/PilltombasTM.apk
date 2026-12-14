package com.example

import com.example.ai.DoctorReportInput
import com.example.ai.PlaceholderDoctorReportGenerator
import com.example.data.local.BackupSettingsDto
import com.example.data.local.DosageChangeEntity
import com.example.data.local.DoseEventEntity
import com.example.data.local.DoseStatus
import com.example.data.local.DurationType
import com.example.data.local.ExcludedOccurrenceBackupDto
import com.example.data.local.ExcludedOccurrenceEntity
import com.example.data.local.HealthDiaryEntity
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskBackupDto
import com.example.data.local.MedTaskEntity
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.PilltombasBackupPayload
import com.example.data.local.ScheduleSlotEntity
import com.example.data.local.ScheduleType
import com.example.data.repository.PilltombasRepository
import com.example.util.DateTimeUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        // Antes da data de início não aparece
        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), today).isEmpty())
        // Na data de início aparece
        assertEquals(1, PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart).size)
        // Na data excluída não aparece, mantendo o dia seguinte intacto
        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 1L).isEmpty())
        assertEquals(1, PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 2L).size)
        // Após os 5 dias termina automaticamente
        assertTrue(PilltombasRepository.expandScheduleForDay(listOf(details), emptyList(), futureStart + 5L).isEmpty())
    }

    @Test
    fun doctorReportPlaceholderGeneratesMetrics() = runTest {
        val today = DateTimeUtils.todayEpochDay()
        val med = MedTaskEntity(
            id = 1L,
            name = "Vitamin D3",
            kind = ItemKind.MEDICATION,
            unit = "drops",
            defaultDosageAmount = 4.0,
            intakeInstructions = "With breakfast",
            startDateEpochDay = today - 5,
            stockCount = 3.0,
            refillThreshold = 5.0
        )
        val details = MedTaskWithDetails(
            item = med,
            slots = listOf(ScheduleSlotEntity(id = 10L, itemId = 1L, minuteOfDay = 8 * 60, dosageAmount = 4.0)),
            dosageChanges = listOf(
                DosageChangeEntity(
                    id = 1L,
                    itemId = 1L,
                    itemNameSnapshot = "Vitamin D3",
                    previousSummary = "2 drops/day",
                    newSummary = "4 drops/day",
                    changeDirection = "INCREASED",
                    reason = "Winter boost",
                    changedAtMillis = System.currentTimeMillis()
                )
            )
        )
        val events = listOf(
            DoseEventEntity(1L, 1L, 10L, today, 8 * 60, 4.0, "drops", DoseStatus.TAKEN),
            DoseEventEntity(2L, 1L, 10L, today - 1, 8 * 60, 4.0, "drops", DoseStatus.SKIPPED)
        )
        val health = listOf(
            HealthDiaryEntity(
                id = 1L,
                dateEpochDay = today,
                moodScore = 4,
                symptomsCsv = "Fatigue",
                symptomSeverity = 2,
                systolicBp = 122,
                diastolicBp = 78,
                weightKg = 70.0,
                bloodSugarMgDl = 95.0
            )
        )

        val report = PlaceholderDoctorReportGenerator().generateReport(
            DoctorReportInput(
                daysWindow = 30,
                startEpochDay = today - 29,
                endEpochDay = today,
                items = listOf(details),
                events = events,
                dosageChanges = details.dosageChanges,
                healthEntries = health,
                usePounds = false,
                useMmolL = false
            )
        )
        assertTrue(report.isPlaceholderMode)
        assertEquals(50, report.adherencePercent)
        assertEquals(1, report.totalTaken)
        assertEquals(1, report.totalSkipped)
        assertTrue(report.markdownExport.contains("Vitamin D3"))
        assertTrue(report.markdownExport.contains("122/78"))
        assertTrue(report.markdownExport.contains("Relatório Médico Pilltombas"))
        assertTrue(report.markdownExport.contains("[AUMENTO]"))
        assertEquals("INICIAL", DateTimeUtils.translateChangeDirection("INITIAL"))
        assertEquals("REDUÇÃO", DateTimeUtils.translateChangeDirection("DECREASED"))
    }
}
