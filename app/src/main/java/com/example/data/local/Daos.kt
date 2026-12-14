package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class MedTaskWithDetails(
    @Embedded val item: MedTaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "itemId"
    )
    val slots: List<ScheduleSlotEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "itemId"
    )
    val dosageChanges: List<DosageChangeEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "itemId"
    )
    val excludedDates: List<ExcludedOccurrenceEntity> = emptyList()
)

@Dao
interface MedTaskDao {
    @Transaction
    @Query("SELECT * FROM med_tasks ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeAllWithDetails(): Flow<List<MedTaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM med_tasks WHERE isActive = 1")
    suspend fun getAllActiveWithDetailsOnce(): List<MedTaskWithDetails>

    @Query("SELECT * FROM med_tasks ORDER BY id ASC")
    suspend fun getAllItemsOnce(): List<MedTaskEntity>

    @Query("SELECT * FROM med_tasks WHERE id = :id")
    suspend fun getItemById(id: Long): MedTaskEntity?

    @Transaction
    @Query("SELECT * FROM med_tasks WHERE id = :id")
    suspend fun getItemWithDetailsById(id: Long): MedTaskWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: MedTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<MedTaskEntity>)

    @Update
    suspend fun updateItem(item: MedTaskEntity)

    @Query("DELETE FROM med_tasks WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM med_tasks")
    suspend fun clearAllItems()

    @Query("SELECT * FROM schedule_slots ORDER BY itemId ASC, minuteOfDay ASC")
    suspend fun getAllSlotsOnce(): List<ScheduleSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<ScheduleSlotEntity>)

    @Query("DELETE FROM schedule_slots WHERE itemId = :itemId")
    suspend fun deleteSlotsForItem(itemId: Long)

    @Query("SELECT * FROM dosage_changes ORDER BY changedAtMillis DESC")
    fun observeAllDosageChanges(): Flow<List<DosageChangeEntity>>

    @Query("SELECT * FROM dosage_changes ORDER BY changedAtMillis DESC")
    suspend fun getAllDosageChangesOnce(): List<DosageChangeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDosageChange(change: DosageChangeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDosageChanges(changes: List<DosageChangeEntity>)

    @Query("SELECT * FROM excluded_occurrences ORDER BY id ASC")
    suspend fun getAllExcludedOccurrencesOnce(): List<ExcludedOccurrenceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExcludedOccurrence(entry: ExcludedOccurrenceEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExcludedOccurrences(entries: List<ExcludedOccurrenceEntity>)
}

@Dao
interface DoseEventDao {
    @Query("SELECT * FROM dose_events ORDER BY actionTimeMillis DESC")
    fun observeAllEvents(): Flow<List<DoseEventEntity>>

    @Query("SELECT * FROM dose_events WHERE scheduledDateEpochDay = :epochDay")
    fun observeEventsForDay(epochDay: Long): Flow<List<DoseEventEntity>>

    @Query("SELECT * FROM dose_events WHERE scheduledDateEpochDay BETWEEN :startDay AND :endDay")
    suspend fun getEventsInRange(startDay: Long, endDay: Long): List<DoseEventEntity>

    @Query("SELECT * FROM dose_events WHERE itemId = :itemId AND scheduledDateEpochDay = :epochDay")
    suspend fun getEventsForItemOnDay(itemId: Long, epochDay: Long): List<DoseEventEntity>

    @Query("SELECT * FROM dose_events ORDER BY id ASC")
    suspend fun getAllEventsOnce(): List<DoseEventEntity>

    @Query(
        "SELECT * FROM dose_events WHERE itemId = :itemId AND slotId = :slotId " +
            "AND scheduledDateEpochDay = :epochDay AND scheduledMinuteOfDay = :minuteOfDay LIMIT 1"
    )
    suspend fun findEvent(
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int
    ): DoseEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: DoseEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<DoseEventEntity>)

    @Query("DELETE FROM dose_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)

    @Query("DELETE FROM dose_events WHERE itemId = :itemId AND scheduledDateEpochDay = :epochDay")
    suspend fun deleteEventsForItemOnDay(itemId: Long, epochDay: Long)

    @Query("DELETE FROM dose_events")
    suspend fun clearAllEvents()
}

@Dao
interface HealthDiaryDao {
    @Query("SELECT * FROM health_diary ORDER BY recordedAtMillis DESC")
    fun observeAllEntries(): Flow<List<HealthDiaryEntity>>

    @Query("SELECT * FROM health_diary WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY recordedAtMillis ASC")
    suspend fun getEntriesInRange(startDay: Long, endDay: Long): List<HealthDiaryEntity>

    @Query("SELECT * FROM health_diary ORDER BY recordedAtMillis DESC")
    suspend fun getAllEntriesOnce(): List<HealthDiaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: HealthDiaryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<HealthDiaryEntity>)

    @Query("DELETE FROM health_diary WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM health_diary")
    suspend fun clearAllEntries()
}
