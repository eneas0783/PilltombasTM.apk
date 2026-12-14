package com.example.data.local

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupSettingsDto(
    val persistentLockScreenEnabled: Boolean = true,
    val repeatIntervalMinutes: Int = 5,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val fullScreenAlarmEnabled: Boolean = true,
    val usePounds: Boolean = false,
    val useMmolL: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MedTaskBackupDto(
    val id: Long,
    val name: String,
    val kind: String,
    val unit: String,
    val defaultDosageAmount: Double,
    val intakeInstructions: String,
    val notes: String,
    val scheduleType: String,
    val daysOfWeekMask: Int,
    val intervalValue: Int,
    val durationType: String,
    val durationDays: Int?,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long?,
    val trackStock: Boolean,
    val stockCount: Double,
    val refillThreshold: Double,
    val expiryDateEpochDay: Long?,
    val isActive: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class ScheduleSlotBackupDto(
    val id: Long,
    val itemId: Long,
    val minuteOfDay: Int,
    val dosageAmount: Double,
    val slotLabel: String
)

@JsonClass(generateAdapter = true)
data class DoseEventBackupDto(
    val id: Long,
    val itemId: Long,
    val slotId: Long,
    val scheduledDateEpochDay: Long,
    val scheduledMinuteOfDay: Int,
    val dosageAmount: Double,
    val unitSnapshot: String,
    val status: String,
    val actionTimeMillis: Long,
    val note: String
)

@JsonClass(generateAdapter = true)
data class DosageChangeBackupDto(
    val id: Long,
    val itemId: Long,
    val itemNameSnapshot: String,
    val previousSummary: String,
    val newSummary: String,
    val changeDirection: String,
    val reason: String,
    val changedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class HealthDiaryBackupDto(
    val id: Long,
    val recordedAtMillis: Long,
    val dateEpochDay: Long,
    val moodScore: Int,
    val symptomsCsv: String,
    val symptomSeverity: Int,
    val systolicBp: Int?,
    val diastolicBp: Int?,
    val weightKg: Double?,
    val bloodSugarMgDl: Double?,
    val heartRateBpm: Int?,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class ExcludedOccurrenceBackupDto(
    val id: Long,
    val itemId: Long,
    val excludedEpochDay: Long
)

@JsonClass(generateAdapter = true)
data class PilltombasBackupPayload(
    val schemaVersion: Int = 2,
    val appName: String = "Pilltombas - Tasks and Meds",
    val exportedAtMillis: Long,
    val items: List<MedTaskBackupDto>,
    val slots: List<ScheduleSlotBackupDto>,
    val doseEvents: List<DoseEventBackupDto>,
    val dosageChanges: List<DosageChangeBackupDto>,
    val excludedOccurrences: List<ExcludedOccurrenceBackupDto> = emptyList(),
    val healthLogs: List<HealthDiaryBackupDto>,
    val settings: BackupSettingsDto
)
