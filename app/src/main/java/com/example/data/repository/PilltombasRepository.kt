package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.DosageChangeEntity
import com.example.data.local.DoseEventEntity
import com.example.data.local.DoseStatus
import com.example.data.local.DurationType
import com.example.data.local.ExcludedOccurrenceEntity
import com.example.data.local.HealthDiaryEntity
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskEntity
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.ScheduleSlotEntity
import com.example.data.local.ScheduleType
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

data class ScheduledDoseInstance(
    val item: MedTaskEntity,
    val slotId: Long,
    val scheduledDateEpochDay: Long,
    val scheduledMinuteOfDay: Int,
    val dosageAmount: Double,
    val slotLabel: String,
    val event: DoseEventEntity?
) {
    val isHandled: Boolean get() = event != null
    val isTaken: Boolean get() = event?.status == DoseStatus.TAKEN
    val isSkipped: Boolean get() = event?.status == DoseStatus.SKIPPED
}

data class SlotInput(
    val minuteOfDay: Int,
    val dosageAmount: Double,
    val slotLabel: String = ""
)

class PilltombasRepository(private val database: AppDatabase) {
    private val medDao = database.medTaskDao()
    private val doseDao = database.doseEventDao()
    private val healthDao = database.healthDiaryDao()

    val allItemsWithDetails: Flow<List<MedTaskWithDetails>> = medDao.observeAllWithDetails()
    val allDoseEvents: Flow<List<DoseEventEntity>> = doseDao.observeAllEvents()
    val allDosageChanges: Flow<List<DosageChangeEntity>> = medDao.observeAllDosageChanges()
    val allHealthEntries: Flow<List<HealthDiaryEntity>> = healthDao.observeAllEntries()

    fun observeEventsForDay(epochDay: Long): Flow<List<DoseEventEntity>> =
        doseDao.observeEventsForDay(epochDay)

    suspend fun getAllActiveWithDetailsOnce(): List<MedTaskWithDetails> =
        medDao.getAllActiveWithDetailsOnce()

    suspend fun getItemWithDetailsById(id: Long): MedTaskWithDetails? =
        medDao.getItemWithDetailsById(id)

    suspend fun findDoseEvent(
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int
    ): DoseEventEntity? = doseDao.findEvent(itemId, slotId, epochDay, minuteOfDay)

    suspend fun getEventsInRange(startDay: Long, endDay: Long): List<DoseEventEntity> =
        doseDao.getEventsInRange(startDay, endDay)

    suspend fun getHealthEntriesInRange(startDay: Long, endDay: Long): List<HealthDiaryEntity> =
        healthDao.getEntriesInRange(startDay, endDay)

    suspend fun saveMedTask(
        existingId: Long? = null,
        name: String,
        kind: ItemKind,
        unit: String,
        defaultDosageAmount: Double,
        intakeInstructions: String,
        notes: String,
        scheduleType: ScheduleType,
        daysOfWeekMask: Int,
        intervalValue: Int,
        durationType: DurationType,
        durationDays: Int?,
        startDateEpochDay: Long,
        endDateEpochDay: Long?,
        trackStock: Boolean,
        stockCount: Double,
        refillThreshold: Double,
        expiryDateEpochDay: Long?,
        slots: List<SlotInput>,
        dosageChangeReason: String = ""
    ): Long {
        val now = System.currentTimeMillis()
        val effectiveDurationType = if (scheduleType == ScheduleType.ONE_TIME) {
            DurationType.FOR_X_DAYS
        } else {
            durationType
        }
        val effectiveDurationDays = if (scheduleType == ScheduleType.ONE_TIME) {
            1
        } else if (effectiveDurationType == DurationType.FOR_X_DAYS) {
            durationDays?.coerceAtLeast(1)
        } else {
            null
        }
        val computedEndDay = when {
            scheduleType == ScheduleType.ONE_TIME -> startDateEpochDay
            effectiveDurationType == DurationType.ONGOING -> null
            effectiveDurationType == DurationType.FOR_X_DAYS -> startDateEpochDay + ((effectiveDurationDays ?: 7) - 1)
            else -> endDateEpochDay?.coerceAtLeast(startDateEpochDay) ?: startDateEpochDay
        }
        val effectiveSlots = if (slots.isEmpty()) {
            listOf(SlotInput(minuteOfDay = 8 * 60, dosageAmount = defaultDosageAmount, slotLabel = ""))
        } else {
            slots.sortedBy { it.minuteOfDay }
        }

        return database.withTransaction {
            val previous = if (existingId != null && existingId > 0L) {
                medDao.getItemWithDetailsById(existingId)
            } else {
                null
            }

            val entity = MedTaskEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                kind = kind,
                unit = unit.trim().ifEmpty { if (kind == ItemKind.TASK) "tarefa" else "comprimidos" },
                defaultDosageAmount = defaultDosageAmount,
                intakeInstructions = intakeInstructions.trim(),
                notes = notes.trim(),
                scheduleType = scheduleType,
                daysOfWeekMask = if (daysOfWeekMask == 0) 127 else daysOfWeekMask,
                intervalValue = intervalValue.coerceAtLeast(1),
                durationType = effectiveDurationType,
                durationDays = effectiveDurationDays,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = computedEndDay,
                trackStock = if (kind == ItemKind.TASK) false else trackStock,
                stockCount = stockCount.coerceAtLeast(0.0),
                refillThreshold = refillThreshold.coerceAtLeast(0.0),
                expiryDateEpochDay = expiryDateEpochDay,
                isActive = previous?.item?.isActive ?: true,
                createdAtMillis = previous?.item?.createdAtMillis ?: now,
                updatedAtMillis = now
            )

            val itemId = if (previous == null) {
                medDao.insertItem(entity)
            } else {
                medDao.updateItem(entity)
                entity.id
            }

            medDao.deleteSlotsForItem(itemId)
            medDao.insertSlots(
                effectiveSlots.map { s ->
                    ScheduleSlotEntity(
                        itemId = itemId,
                        minuteOfDay = s.minuteOfDay.coerceIn(0, 1439),
                        dosageAmount = s.dosageAmount.coerceAtLeast(0.01),
                        slotLabel = s.slotLabel.trim()
                    )
                }
            )

            val newSummary = formatDoseSummary(effectiveSlots, entity.unit)
            if (previous == null) {
                medDao.insertDosageChange(
                    DosageChangeEntity(
                        itemId = itemId,
                        itemNameSnapshot = entity.name,
                        previousSummary = "—",
                        newSummary = newSummary,
                        changeDirection = "INITIAL",
                        reason = dosageChangeReason.ifBlank { "Esquema inicial criado" },
                        changedAtMillis = now
                    )
                )
            } else {
                val prevSlotInputs = previous.slots.sortedBy { it.minuteOfDay }.map {
                    SlotInput(it.minuteOfDay, it.dosageAmount, it.slotLabel)
                }
                val prevSummary = formatDoseSummary(prevSlotInputs, previous.item.unit)
                val prevTotal = prevSlotInputs.sumOf { it.dosageAmount }
                val newTotal = effectiveSlots.sumOf { it.dosageAmount }
                val doseChanged = abs(prevTotal - newTotal) > 0.001 ||
                    previous.item.unit != entity.unit ||
                    prevSlotInputs.map { it.dosageAmount } != effectiveSlots.map { it.dosageAmount }

                if (doseChanged) {
                    val direction = when {
                        previous.item.unit != entity.unit -> "ADJUSTED"
                        newTotal > prevTotal + 0.001 -> "INCREASED"
                        newTotal < prevTotal - 0.001 -> "DECREASED"
                        else -> "ADJUSTED"
                    }
                    medDao.insertDosageChange(
                        DosageChangeEntity(
                            itemId = itemId,
                            itemNameSnapshot = entity.name,
                            previousSummary = prevSummary,
                            newSummary = newSummary,
                            changeDirection = direction,
                            reason = dosageChangeReason.ifBlank { "Dosagem atualizada" },
                            changedAtMillis = now
                        )
                    )
                }
            }
            itemId
        }
    }

    private fun formatDoseSummary(slots: List<SlotInput>, unit: String): String {
        val total = slots.sumOf { it.dosageAmount }
        val perSlot = slots.joinToString(", ") {
            "${DateTimeUtils.formatDosage(it.dosageAmount)} $unit às ${DateTimeUtils.formatMinuteOfDay(it.minuteOfDay)}"
        }
        return "${DateTimeUtils.formatDosage(total)} $unit/dia ($perSlot)"
    }

    suspend fun toggleActive(itemId: Long, isActive: Boolean) {
        val item = medDao.getItemById(itemId) ?: return
        medDao.updateItem(item.copy(isActive = isActive, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteMedTask(itemId: Long) {
        medDao.deleteItemById(itemId)
    }

    suspend fun excludeItemOnDate(itemId: Long, epochDay: Long) {
        database.withTransaction {
            val item = medDao.getItemById(itemId) ?: return@withTransaction
            val dayEvents = doseDao.getEventsForItemOnDay(itemId, epochDay)
            val takenTotal = dayEvents.filter { it.status == DoseStatus.TAKEN }.sumOf { it.dosageAmount }
            if (takenTotal > 0.0 && item.trackStock && item.kind == ItemKind.MEDICATION) {
                medDao.updateItem(
                    item.copy(
                        stockCount = item.stockCount + takenTotal,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            doseDao.deleteEventsForItemOnDay(itemId, epochDay)
            medDao.insertExcludedOccurrence(
                ExcludedOccurrenceEntity(itemId = itemId, excludedEpochDay = epochDay)
            )
        }
    }

    suspend fun restockMedication(itemId: Long, addedAmount: Double, newExpiryEpochDay: Long? = null) {
        val item = medDao.getItemById(itemId) ?: return
        medDao.updateItem(
            item.copy(
                stockCount = (item.stockCount + addedAmount).coerceAtLeast(0.0),
                expiryDateEpochDay = newExpiryEpochDay ?: item.expiryDateEpochDay,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordDoseAction(
        itemId: Long,
        slotId: Long,
        scheduledDateEpochDay: Long,
        scheduledMinuteOfDay: Int,
        dosageAmount: Double,
        status: DoseStatus,
        note: String = ""
    ): MedTaskEntity? {
        return database.withTransaction {
            val item = medDao.getItemById(itemId) ?: return@withTransaction null
            val existing = doseDao.findEvent(itemId, slotId, scheduledDateEpochDay, scheduledMinuteOfDay)

            var updatedStock = item.stockCount
            if (item.trackStock && item.kind == ItemKind.MEDICATION) {
                if (existing?.status == DoseStatus.TAKEN && status != DoseStatus.TAKEN) {
                    updatedStock += existing.dosageAmount
                } else if (existing?.status != DoseStatus.TAKEN && status == DoseStatus.TAKEN) {
                    updatedStock = (updatedStock - dosageAmount).coerceAtLeast(0.0)
                }
            }

            if (existing != null) {
                doseDao.insertEvent(
                    existing.copy(
                        status = status,
                        dosageAmount = dosageAmount,
                        unitSnapshot = item.unit,
                        actionTimeMillis = System.currentTimeMillis(),
                        note = note
                    )
                )
            } else {
                doseDao.insertEvent(
                    DoseEventEntity(
                        itemId = itemId,
                        slotId = slotId,
                        scheduledDateEpochDay = scheduledDateEpochDay,
                        scheduledMinuteOfDay = scheduledMinuteOfDay,
                        dosageAmount = dosageAmount,
                        unitSnapshot = item.unit,
                        status = status,
                        actionTimeMillis = System.currentTimeMillis(),
                        note = note
                    )
                )
            }

            val updatedItem = if (updatedStock != item.stockCount) {
                val next = item.copy(stockCount = updatedStock, updatedAtMillis = System.currentTimeMillis())
                medDao.updateItem(next)
                next
            } else {
                item
            }

            if (updatedItem.trackStock &&
                updatedItem.kind == ItemKind.MEDICATION &&
                updatedItem.stockCount <= updatedItem.refillThreshold &&
                status == DoseStatus.TAKEN
            ) {
                updatedItem
            } else {
                null
            }
        }
    }

    suspend fun undoDoseEvent(eventId: Long) {
        database.withTransaction {
            val events = doseDao.getAllEventsOnce()
            val event = events.firstOrNull { it.id == eventId } ?: return@withTransaction
            val item = medDao.getItemById(event.itemId)
            if (item != null && item.trackStock && item.kind == ItemKind.MEDICATION && event.status == DoseStatus.TAKEN) {
                medDao.updateItem(
                    item.copy(
                        stockCount = item.stockCount + event.dosageAmount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            doseDao.deleteEventById(eventId)
        }
    }

    suspend fun saveHealthEntry(entry: HealthDiaryEntity): Long = healthDao.insertEntry(entry)

    suspend fun deleteHealthEntry(id: Long) = healthDao.deleteEntryById(id)

    fun expandScheduleForDay(
        itemsWithDetails: List<MedTaskWithDetails>,
        eventsForDay: List<DoseEventEntity>,
        epochDay: Long
    ): List<ScheduledDoseInstance> =
        Companion.expandScheduleForDay(itemsWithDetails, eventsForDay, epochDay)

    fun isScheduledOnDay(item: MedTaskEntity, epochDay: Long): Boolean =
        Companion.isScheduledOnDay(item, epochDay)

    fun effectiveEndDay(item: MedTaskEntity): Long? =
        Companion.effectiveEndDay(item)

    fun isLowStock(item: MedTaskEntity): Boolean =
        item.isActive && item.kind == ItemKind.MEDICATION && item.trackStock && item.stockCount <= item.refillThreshold

    fun isExpiringOrEndingSoon(item: MedTaskEntity, todayEpochDay: Long): Boolean {
        if (!item.isActive) return false
        val expirySoon = item.expiryDateEpochDay != null && item.expiryDateEpochDay - todayEpochDay <= 14
        val endDay = effectiveEndDay(item)
        val endingSoon = endDay != null && endDay >= todayEpochDay && endDay - todayEpochDay <= 3
        return expirySoon || endingSoon
    }

    companion object {
        fun expandScheduleForDay(
            itemsWithDetails: List<MedTaskWithDetails>,
            eventsForDay: List<DoseEventEntity>,
            epochDay: Long
        ): List<ScheduledDoseInstance> {
            val result = mutableListOf<ScheduledDoseInstance>()
            for (details in itemsWithDetails) {
                val item = details.item
                if (!item.isActive) continue
                if (!isScheduledOnDay(item, epochDay)) continue
                if (details.excludedDates.any { it.excludedEpochDay == epochDay }) continue

                val sortedSlots = details.slots.sortedBy { it.minuteOfDay }
                val expandedSlots: List<Triple<Long, Int, Pair<Double, String>>> = when (item.scheduleType) {
                    ScheduleType.INTERVAL_HOURS -> {
                        val baseSlot = sortedSlots.firstOrNull()
                        val startMin = baseSlot?.minuteOfDay ?: (8 * 60)
                        val doseAmt = baseSlot?.dosageAmount ?: item.defaultDosageAmount
                        val stepMinutes = item.intervalValue.coerceIn(1, 24) * 60
                        val list = mutableListOf<Triple<Long, Int, Pair<Double, String>>>()
                        var currentMin = startMin
                        var idx = 0
                        while (currentMin < 1440 && idx < 24) {
                            val syntheticSlotId = -(item.id * 100L + idx + 1L)
                            list.add(Triple(syntheticSlotId, currentMin, doseAmt to "A cada ${item.intervalValue}h"))
                            currentMin += stepMinutes
                            idx++
                        }
                        list
                    }
                    else -> {
                        if (sortedSlots.isEmpty()) {
                            listOf(Triple(-item.id, 8 * 60, item.defaultDosageAmount to ""))
                        } else {
                            sortedSlots.map { Triple(it.id, it.minuteOfDay, it.dosageAmount to it.slotLabel) }
                        }
                    }
                }

                for ((slotId, minute, dosePair) in expandedSlots) {
                    val matchedEvent = eventsForDay.firstOrNull {
                        it.itemId == item.id &&
                            it.slotId == slotId &&
                            it.scheduledMinuteOfDay == minute
                    }
                    result.add(
                        ScheduledDoseInstance(
                            item = item,
                            slotId = slotId,
                            scheduledDateEpochDay = epochDay,
                            scheduledMinuteOfDay = minute,
                            dosageAmount = dosePair.first,
                            slotLabel = dosePair.second,
                            event = matchedEvent
                        )
                    )
                }
            }
            return result.sortedWith(compareBy<ScheduledDoseInstance> { it.scheduledMinuteOfDay }.thenBy { it.item.name })
        }

        fun isScheduledOnDay(item: MedTaskEntity, epochDay: Long): Boolean {
            if (epochDay < item.startDateEpochDay) return false
            val endDay = effectiveEndDay(item)
            if (endDay != null && epochDay > endDay) return false

            return when (item.scheduleType) {
                ScheduleType.ONE_TIME -> epochDay == item.startDateEpochDay
                ScheduleType.DAILY, ScheduleType.INTERVAL_HOURS -> true
                ScheduleType.SPECIFIC_DAYS -> {
                    val dow = DateTimeUtils.dayOfWeekIndex(epochDay)
                    (item.daysOfWeekMask and (1 shl dow)) != 0
                }
                ScheduleType.INTERVAL_DAYS -> {
                    val step = item.intervalValue.coerceAtLeast(1).toLong()
                    ((epochDay - item.startDateEpochDay) % step) == 0L
                }
            }
        }

        fun effectiveEndDay(item: MedTaskEntity): Long? = when {
            item.scheduleType == ScheduleType.ONE_TIME -> item.startDateEpochDay
            item.durationType == DurationType.ONGOING -> null
            item.durationType == DurationType.FOR_X_DAYS -> item.startDateEpochDay + ((item.durationDays ?: 1).coerceAtLeast(1) - 1)
            else -> item.endDateEpochDay
        }

        fun collectOverdueInstances(
            itemsWithDetails: List<MedTaskWithDetails>,
            allEvents: List<DoseEventEntity>,
            todayEpochDay: Long,
            lookbackDays: Long = 30L
        ): List<ScheduledDoseInstance> {
            val activeItems = itemsWithDetails.filter { it.item.isActive }
            if (activeItems.isEmpty()) return emptyList()
            val earliestStart = activeItems.minOf { it.item.startDateEpochDay }
            val windowStart = maxOf(earliestStart, todayEpochDay - lookbackDays)
            if (windowStart >= todayEpochDay) return emptyList()

            val eventsByDay = allEvents.groupBy { it.scheduledDateEpochDay }
            val overdue = mutableListOf<ScheduledDoseInstance>()
            for (day in (todayEpochDay - 1L) downTo windowStart) {
                val dayEvents = eventsByDay[day].orEmpty()
                val dayInstances = expandScheduleForDay(activeItems, dayEvents, day)
                for (instance in dayInstances) {
                    if (!instance.isTaken) {
                        overdue.add(instance)
                    }
                }
            }
            return overdue
        }
    }
}
