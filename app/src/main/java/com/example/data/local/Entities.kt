package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ItemKind {
    MEDICATION,
    TASK
}

enum class ScheduleType {
    ONE_TIME,
    DAILY,
    SPECIFIC_DAYS,
    INTERVAL_DAYS,
    INTERVAL_HOURS
}

enum class DurationType {
    ONGOING,
    FOR_X_DAYS,
    UNTIL_DATE
}

enum class DoseStatus {
    TAKEN,
    SKIPPED
}

@Entity(tableName = "med_tasks")
data class MedTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val kind: ItemKind = ItemKind.MEDICATION,
    val unit: String = "comprimidos",
    val defaultDosageAmount: Double = 1.0,
    val intakeInstructions: String = "",
    val notes: String = "",
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val daysOfWeekMask: Int = 127,
    val intervalValue: Int = 1,
    val durationType: DurationType = DurationType.ONGOING,
    val durationDays: Int? = null,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val trackStock: Boolean = true,
    val stockCount: Double = 0.0,
    val refillThreshold: Double = 5.0,
    val expiryDateEpochDay: Long? = null,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "schedule_slots",
    foreignKeys = [
        ForeignKey(
            entity = MedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val minuteOfDay: Int,
    val dosageAmount: Double,
    val slotLabel: String = ""
)

@Entity(
    tableName = "dose_events",
    foreignKeys = [
        ForeignKey(
            entity = MedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId"), Index("scheduledDateEpochDay")]
)
data class DoseEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val slotId: Long,
    val scheduledDateEpochDay: Long,
    val scheduledMinuteOfDay: Int,
    val dosageAmount: Double,
    val unitSnapshot: String,
    val status: DoseStatus,
    val actionTimeMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "dosage_changes",
    foreignKeys = [
        ForeignKey(
            entity = MedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class DosageChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val itemNameSnapshot: String,
    val previousSummary: String,
    val newSummary: String,
    val changeDirection: String,
    val reason: String = "",
    val changedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "excluded_occurrences",
    foreignKeys = [
        ForeignKey(
            entity = MedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("itemId"),
        Index("excludedEpochDay"),
        Index(value = ["itemId", "excludedEpochDay"], unique = true)
    ]
)
data class ExcludedOccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val excludedEpochDay: Long
)

@Entity(
    tableName = "health_diary",
    indices = [Index("dateEpochDay"), Index("recordedAtMillis")]
)
data class HealthDiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val dateEpochDay: Long,
    val moodScore: Int = 3,
    val symptomsCsv: String = "",
    val symptomSeverity: Int = 0,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val weightKg: Double? = null,
    val bloodSugarMgDl: Double? = null,
    val heartRateBpm: Int? = null,
    val notes: String = ""
)
