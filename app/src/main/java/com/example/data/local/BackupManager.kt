package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupRestoreSummary(
    val itemCount: Int,
    val slotCount: Int,
    val doseEventCount: Int,
    val dosageChangeCount: Int,
    val healthLogCount: Int,
    val exportedAtMillis: Long
)

class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val prefsRepo: UserPreferencesRepository
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PilltombasBackupPayload::class.java).indent("  ")

    suspend fun buildBackupJson(): Pair<String, BackupRestoreSummary> = withContext(Dispatchers.IO) {
        val medDao = database.medTaskDao()
        val doseDao = database.doseEventDao()
        val healthDao = database.healthDiaryDao()
        val prefs = prefsRepo.getPreferencesOnce()

        val items = medDao.getAllItemsOnce()
        val slots = medDao.getAllSlotsOnce()
        val events = doseDao.getAllEventsOnce()
        val changes = medDao.getAllDosageChangesOnce()
        val excluded = medDao.getAllExcludedOccurrencesOnce()
        val healthLogs = healthDao.getAllEntriesOnce()
        val now = System.currentTimeMillis()

        val payload = PilltombasBackupPayload(
            schemaVersion = 2,
            exportedAtMillis = now,
            items = items.map {
                MedTaskBackupDto(
                    id = it.id,
                    name = it.name,
                    kind = it.kind.name,
                    unit = it.unit,
                    defaultDosageAmount = it.defaultDosageAmount,
                    intakeInstructions = it.intakeInstructions,
                    notes = it.notes,
                    scheduleType = it.scheduleType.name,
                    daysOfWeekMask = it.daysOfWeekMask,
                    intervalValue = it.intervalValue,
                    durationType = it.durationType.name,
                    durationDays = it.durationDays,
                    startDateEpochDay = it.startDateEpochDay,
                    endDateEpochDay = it.endDateEpochDay,
                    trackStock = it.trackStock,
                    stockCount = it.stockCount,
                    refillThreshold = it.refillThreshold,
                    expiryDateEpochDay = it.expiryDateEpochDay,
                    isActive = it.isActive,
                    createdAtMillis = it.createdAtMillis,
                    updatedAtMillis = it.updatedAtMillis
                )
            },
            slots = slots.map {
                ScheduleSlotBackupDto(
                    id = it.id,
                    itemId = it.itemId,
                    minuteOfDay = it.minuteOfDay,
                    dosageAmount = it.dosageAmount,
                    slotLabel = it.slotLabel
                )
            },
            doseEvents = events.map {
                DoseEventBackupDto(
                    id = it.id,
                    itemId = it.itemId,
                    slotId = it.slotId,
                    scheduledDateEpochDay = it.scheduledDateEpochDay,
                    scheduledMinuteOfDay = it.scheduledMinuteOfDay,
                    dosageAmount = it.dosageAmount,
                    unitSnapshot = it.unitSnapshot,
                    status = it.status.name,
                    actionTimeMillis = it.actionTimeMillis,
                    note = it.note
                )
            },
            dosageChanges = changes.map {
                DosageChangeBackupDto(
                    id = it.id,
                    itemId = it.itemId,
                    itemNameSnapshot = it.itemNameSnapshot,
                    previousSummary = it.previousSummary,
                    newSummary = it.newSummary,
                    changeDirection = it.changeDirection,
                    reason = it.reason,
                    changedAtMillis = it.changedAtMillis
                )
            },
            excludedOccurrences = excluded.map {
                ExcludedOccurrenceBackupDto(
                    id = it.id,
                    itemId = it.itemId,
                    excludedEpochDay = it.excludedEpochDay
                )
            },
            healthLogs = healthLogs.map {
                HealthDiaryBackupDto(
                    id = it.id,
                    recordedAtMillis = it.recordedAtMillis,
                    dateEpochDay = it.dateEpochDay,
                    moodScore = it.moodScore,
                    symptomsCsv = it.symptomsCsv,
                    symptomSeverity = it.symptomSeverity,
                    systolicBp = it.systolicBp,
                    diastolicBp = it.diastolicBp,
                    weightKg = it.weightKg,
                    bloodSugarMgDl = it.bloodSugarMgDl,
                    heartRateBpm = it.heartRateBpm,
                    notes = it.notes
                )
            },
            settings = BackupSettingsDto(
                persistentLockScreenEnabled = prefs.persistentLockScreenEnabled,
                repeatIntervalMinutes = prefs.repeatIntervalMinutes,
                soundEnabled = prefs.soundEnabled,
                vibrationEnabled = prefs.vibrationEnabled,
                fullScreenAlarmEnabled = prefs.fullScreenAlarmEnabled,
                usePounds = prefs.usePounds,
                useMmolL = prefs.useMmolL
            )
        )

        val json = adapter.toJson(payload)
        prefsRepo.recordBackupTimestamp(now)
        json to BackupRestoreSummary(
            itemCount = items.size,
            slotCount = slots.size,
            doseEventCount = events.size,
            dosageChangeCount = changes.size,
            healthLogCount = healthLogs.size,
            exportedAtMillis = now
        )
    }

    suspend fun exportToUri(uri: Uri): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (json, summary) = buildBackupJson()
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Não foi possível abrir o arquivo de destino para gravação.")
            out.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            summary
        }
    }

    suspend fun parseBackupFromUri(uri: Uri): Result<PilltombasBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Não foi possível abrir o arquivo de backup selecionado.")
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            adapter.fromJson(text) ?: error("Formato JSON de backup do Pilltombas inválido.")
        }
    }

    suspend fun restorePayload(payload: PilltombasBackupPayload): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val itemEntities = payload.items.map {
                MedTaskEntity(
                    id = it.id,
                    name = it.name,
                    kind = runCatching { ItemKind.valueOf(it.kind) }.getOrDefault(ItemKind.MEDICATION),
                    unit = it.unit,
                    defaultDosageAmount = it.defaultDosageAmount,
                    intakeInstructions = it.intakeInstructions,
                    notes = it.notes,
                    scheduleType = runCatching { ScheduleType.valueOf(it.scheduleType) }.getOrDefault(ScheduleType.DAILY),
                    daysOfWeekMask = it.daysOfWeekMask,
                    intervalValue = it.intervalValue,
                    durationType = runCatching { DurationType.valueOf(it.durationType) }.getOrDefault(DurationType.ONGOING),
                    durationDays = it.durationDays,
                    startDateEpochDay = it.startDateEpochDay,
                    endDateEpochDay = it.endDateEpochDay,
                    trackStock = it.trackStock,
                    stockCount = it.stockCount,
                    refillThreshold = it.refillThreshold,
                    expiryDateEpochDay = it.expiryDateEpochDay,
                    isActive = it.isActive,
                    createdAtMillis = it.createdAtMillis,
                    updatedAtMillis = it.updatedAtMillis
                )
            }
            val validItemIds = itemEntities.map { it.id }.toSet()

            val slotEntities = payload.slots.filter { it.itemId in validItemIds }.map {
                ScheduleSlotEntity(
                    id = it.id,
                    itemId = it.itemId,
                    minuteOfDay = it.minuteOfDay,
                    dosageAmount = it.dosageAmount,
                    slotLabel = it.slotLabel
                )
            }
            val eventEntities = payload.doseEvents.filter { it.itemId in validItemIds }.map {
                DoseEventEntity(
                    id = it.id,
                    itemId = it.itemId,
                    slotId = it.slotId,
                    scheduledDateEpochDay = it.scheduledDateEpochDay,
                    scheduledMinuteOfDay = it.scheduledMinuteOfDay,
                    dosageAmount = it.dosageAmount,
                    unitSnapshot = it.unitSnapshot,
                    status = runCatching { DoseStatus.valueOf(it.status) }.getOrDefault(DoseStatus.TAKEN),
                    actionTimeMillis = it.actionTimeMillis,
                    note = it.note
                )
            }
            val changeEntities = payload.dosageChanges.filter { it.itemId in validItemIds }.map {
                DosageChangeEntity(
                    id = it.id,
                    itemId = it.itemId,
                    itemNameSnapshot = it.itemNameSnapshot,
                    previousSummary = it.previousSummary,
                    newSummary = it.newSummary,
                    changeDirection = it.changeDirection,
                    reason = it.reason,
                    changedAtMillis = it.changedAtMillis
                )
            }
            val excludedEntities = payload.excludedOccurrences.filter { it.itemId in validItemIds }.map {
                ExcludedOccurrenceEntity(
                    id = it.id,
                    itemId = it.itemId,
                    excludedEpochDay = it.excludedEpochDay
                )
            }
            val healthEntities = payload.healthLogs.map {
                HealthDiaryEntity(
                    id = it.id,
                    recordedAtMillis = it.recordedAtMillis,
                    dateEpochDay = it.dateEpochDay,
                    moodScore = it.moodScore,
                    symptomsCsv = it.symptomsCsv,
                    symptomSeverity = it.symptomSeverity,
                    systolicBp = it.systolicBp,
                    diastolicBp = it.diastolicBp,
                    weightKg = it.weightKg,
                    bloodSugarMgDl = it.bloodSugarMgDl,
                    heartRateBpm = it.heartRateBpm,
                    notes = it.notes
                )
            }

            database.withTransaction {
                val medDao = database.medTaskDao()
                val doseDao = database.doseEventDao()
                val healthDao = database.healthDiaryDao()

                doseDao.clearAllEvents()
                medDao.clearAllItems()
                healthDao.clearAllEntries()

                medDao.insertItems(itemEntities)
                medDao.insertSlots(slotEntities)
                medDao.insertDosageChanges(changeEntities)
                medDao.insertExcludedOccurrences(excludedEntities)
                doseDao.insertEvents(eventEntities)
                healthDao.insertEntries(healthEntities)
            }

            prefsRepo.restoreFromBackup(
                AppPreferences(
                    persistentLockScreenEnabled = payload.settings.persistentLockScreenEnabled,
                    repeatIntervalMinutes = payload.settings.repeatIntervalMinutes,
                    soundEnabled = payload.settings.soundEnabled,
                    vibrationEnabled = payload.settings.vibrationEnabled,
                    fullScreenAlarmEnabled = payload.settings.fullScreenAlarmEnabled,
                    usePounds = payload.settings.usePounds,
                    useMmolL = payload.settings.useMmolL
                )
            )

            BackupRestoreSummary(
                itemCount = itemEntities.size,
                slotCount = slotEntities.size,
                doseEventCount = eventEntities.size,
                dosageChangeCount = changeEntities.size,
                healthLogCount = healthEntities.size,
                exportedAtMillis = payload.exportedAtMillis
            )
        }
    }
}
