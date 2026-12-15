package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.BackupManager
import com.example.data.local.DosageChangeEntity
import com.example.data.local.DoseStatus
import com.example.data.local.DurationType
import com.example.data.local.HealthDiaryEntity
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskEntity
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.PilltombasBackupPayload
import com.example.data.local.ScheduleType
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.PilltombasRepository
import com.example.data.repository.ScheduledDoseInstance
import com.example.data.repository.SlotInput
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val repository = PilltombasRepository(database)
    private val prefsRepo = UserPreferencesRepository(appContext)
    private val backupManager = BackupManager(appContext, database, prefsRepo)

    private val _selectedDateEpochDay = MutableStateFlow(DateTimeUtils.todayEpochDay())
    val selectedDateEpochDay: StateFlow<Long> = _selectedDateEpochDay.asStateFlow()

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences()
    )

    val allItemsWithDetails: StateFlow<List<MedTaskWithDetails>> =
        repository.allItemsWithDetails.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allDosageChanges: StateFlow<List<DosageChangeEntity>> =
        repository.allDosageChanges.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allHealthEntries: StateFlow<List<HealthDiaryEntity>> =
        repository.allHealthEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val timelineInstances: StateFlow<List<ScheduledDoseInstance>> = combine(
        allItemsWithDetails,
        repository.allDoseEvents,
        _selectedDateEpochDay
    ) { items, allEvents, day ->
        val dayEvents = allEvents.filter { it.scheduledDateEpochDay == day }
        repository.expandScheduleForDay(items, dayEvents, day)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val selectedDayAdherence: StateFlow<Pair<Int, Pair<Int, Int>>> = combine(timelineInstances) { arr ->
        val list = arr[0]
        val total = list.size
        val taken = list.count { it.isTaken }
        val pct = if (total > 0) ((taken.toDouble() / total) * 100.0).roundToInt() else 0
        pct to (taken to total)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0 to (0 to 0)
    )

    val alertItems: StateFlow<List<MedTaskEntity>> = combine(allItemsWithDetails) { arr ->
        val today = DateTimeUtils.todayEpochDay()
        arr[0].map { it.item }.filter {
            repository.isLowStock(it) || repository.isExpiringOrEndingSoon(it, today)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val overdueAlertInstances: StateFlow<List<ScheduledDoseInstance>> = combine(
        allItemsWithDetails,
        repository.allDoseEvents
    ) { items, allEvents ->
        PilltombasRepository.collectOverdueInstances(
            itemsWithDetails = items,
            allEvents = allEvents,
            todayEpochDay = DateTimeUtils.todayEpochDay()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()

    private val _pendingRestorePayload = MutableStateFlow<PilltombasBackupPayload?>(null)
    val pendingRestorePayload: StateFlow<PilltombasBackupPayload?> = _pendingRestorePayload.asStateFlow()

    init {
        viewModelScope.launch {
            ReminderNotificationHelper.ensureChannels(appContext)
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun selectDay(epochDay: Long) {
        _selectedDateEpochDay.value = epochDay
    }

    fun clearBackupMessage() {
        _backupMessage.value = null
    }

    fun saveMedTask(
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
    ) {
        viewModelScope.launch {
            repository.saveMedTask(
                existingId = existingId,
                name = name,
                kind = kind,
                unit = unit,
                defaultDosageAmount = defaultDosageAmount,
                intakeInstructions = intakeInstructions,
                notes = notes,
                scheduleType = scheduleType,
                daysOfWeekMask = daysOfWeekMask,
                intervalValue = intervalValue,
                durationType = durationType,
                durationDays = durationDays,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = endDateEpochDay,
                trackStock = trackStock,
                stockCount = stockCount,
                refillThreshold = refillThreshold,
                expiryDateEpochDay = expiryDateEpochDay,
                slots = slots,
                dosageChangeReason = dosageChangeReason
            )
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun markDoseStatus(instance: ScheduledDoseInstance, status: DoseStatus, note: String = "") {
        viewModelScope.launch {
            val lowStockItem = repository.recordDoseAction(
                itemId = instance.item.id,
                slotId = instance.slotId,
                scheduledDateEpochDay = instance.scheduledDateEpochDay,
                scheduledMinuteOfDay = instance.scheduledMinuteOfDay,
                dosageAmount = instance.dosageAmount,
                status = status,
                note = note
            )
            if (status == DoseStatus.TAKEN) {
                ReminderScheduler.cancelDoseAlarmAndNotification(
                    context = appContext,
                    itemId = instance.item.id,
                    slotId = instance.slotId,
                    epochDay = instance.scheduledDateEpochDay,
                    minuteOfDay = instance.scheduledMinuteOfDay
                )
            } else {
                val today = DateTimeUtils.todayEpochDay()
                val nowMinute = DateTimeUtils.currentMinuteOfDay()
                if (instance.scheduledDateEpochDay == today &&
                    instance.scheduledMinuteOfDay <= nowMinute &&
                    !ReminderScheduler.hasPendingDoseAlarm(
                        context = appContext,
                        itemId = instance.item.id,
                        slotId = instance.slotId,
                        epochDay = instance.scheduledDateEpochDay,
                        minuteOfDay = instance.scheduledMinuteOfDay
                    )
                ) {
                    val repeatInterval = preferences.value.repeatIntervalMinutes.takeIf { it > 0 } ?: 5
                    ReminderScheduler.scheduleRepeatInMinutes(
                        context = appContext,
                        repeatMinutes = repeatInterval,
                        itemId = instance.item.id,
                        slotId = instance.slotId,
                        epochDay = instance.scheduledDateEpochDay,
                        minuteOfDay = instance.scheduledMinuteOfDay,
                        dosageAmount = instance.dosageAmount,
                        nextRepeatCount = 1
                    )
                }
            }
            if (lowStockItem != null) {
                ReminderNotificationHelper.showRefillAlertNotification(appContext, lowStockItem)
            }
        }
    }

    fun excludeOverdueInstance(instance: ScheduledDoseInstance) {
        viewModelScope.launch {
            if (instance.item.scheduleType == ScheduleType.ONE_TIME) {
                deleteItem(instance.item.id)
            } else {
                removeOccurrenceFromDate(instance.item.id, instance.scheduledDateEpochDay)
            }
        }
    }

    fun undoDose(instance: ScheduledDoseInstance) {
        val eventId = instance.event?.id ?: return
        viewModelScope.launch {
            repository.undoDoseEvent(eventId)
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun restockMedication(itemId: Long, addedAmount: Double, newExpiryEpochDay: Long? = null) {
        viewModelScope.launch {
            repository.restockMedication(itemId, addedAmount, newExpiryEpochDay)
        }
    }

    fun toggleItemActive(itemId: Long, active: Boolean) {
        viewModelScope.launch {
            repository.toggleActive(itemId, active)
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun removeOccurrenceFromDate(itemId: Long, epochDay: Long) {
        viewModelScope.launch {
            repository.getItemWithDetailsById(itemId)?.let { details ->
                ReminderScheduler.cancelAlarmsForItemOnDay(appContext, details, epochDay)
            }
            repository.excludeItemOnDate(itemId, epochDay)
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            val today = DateTimeUtils.todayEpochDay()
            repository.getItemWithDetailsById(itemId)?.let { details ->
                ReminderScheduler.cancelUpcomingAlarmsForItem(appContext, details, today - 1L, today + 14L)
            }
            repository.deleteMedTask(itemId)
            ReminderScheduler.rescheduleAllUpcoming(appContext)
        }
    }

    fun saveHealthEntry(entry: HealthDiaryEntity) {
        viewModelScope.launch {
            repository.saveHealthEntry(entry)
        }
    }

    fun deleteHealthEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteHealthEntry(id)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportToUri(uri)
            _backupMessage.value = result.fold(
                onSuccess = {
                    "Backup exportado: ${it.itemCount} remédios/tarefas, ${it.doseEventCount} registros de doses, ${it.healthLogCount} registros do diário."
                },
                onFailure = { "Falha ao exportar backup: ${it.localizedMessage ?: "Erro desconhecido"}" }
            )
        }
    }

    fun inspectBackupForRestore(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.parseBackupFromUri(uri)
            result.fold(
                onSuccess = { _pendingRestorePayload.value = it },
                onFailure = { _backupMessage.value = "Arquivo de backup inválido: ${it.localizedMessage ?: "Erro desconhecido"}" }
            )
        }
    }

    fun dismissPendingRestore() {
        _pendingRestorePayload.value = null
    }

    fun confirmRestoreBackup() {
        val payload = _pendingRestorePayload.value ?: return
        viewModelScope.launch {
            val result = backupManager.restorePayload(payload)
            _pendingRestorePayload.value = null
            ReminderScheduler.rescheduleAllUpcoming(appContext)
            _backupMessage.value = result.fold(
                onSuccess = {
                    "Restaurado com sucesso: ${it.itemCount} remédios/tarefas, ${it.doseEventCount} registros de doses e ${it.healthLogCount} registros de saúde."
                },
                onFailure = { "Falha ao restaurar backup: ${it.localizedMessage ?: "Erro desconhecido"}" }
            )
        }
    }

    fun setPersistentLockScreen(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPersistentLockScreen(enabled) }
    }

    fun setRepeatIntervalMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.setRepeatIntervalMinutes(minutes) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVibrationEnabled(enabled) }
    }

    fun setFullScreenAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFullScreenAlarmEnabled(enabled) }
    }

    fun setUsePounds(usePounds: Boolean) {
        viewModelScope.launch { prefsRepo.setUsePounds(usePounds) }
    }

    fun setUseMmolL(useMmolL: Boolean) {
        viewModelScope.launch { prefsRepo.setUseMmolL(useMmolL) }
    }

    fun triggerTestLockScreenAlert() {
        viewModelScope.launch {
            val prefs = preferences.value
            val sampleItem = allItemsWithDetails.value.firstOrNull { it.item.isActive }?.item
                ?: MedTaskEntity(
                    id = 999999L,
                    name = "Alerta de Teste",
                    kind = ItemKind.MEDICATION,
                    unit = "cápsula",
                    defaultDosageAmount = 1.0,
                    intakeInstructions = "Com um copo cheio de água (Teste na Tela de Bloqueio)",
                    startDateEpochDay = DateTimeUtils.todayEpochDay()
                )
            ReminderNotificationHelper.showPersistentDoseNotification(
                context = appContext,
                item = sampleItem,
                slotId = -999L,
                epochDay = DateTimeUtils.todayEpochDay(),
                minuteOfDay = DateTimeUtils.currentMinuteOfDay(),
                dosageAmount = sampleItem.defaultDosageAmount,
                repeatCount = 0,
                prefs = prefs
            )
            _backupMessage.value = "Notificação persistente na tela de bloqueio enviada! Toque em Concluído no alerta para encerrar."
        }
    }

    fun isLowStock(item: MedTaskEntity): Boolean = repository.isLowStock(item)

    fun isExpiringOrEndingSoon(item: MedTaskEntity): Boolean =
        repository.isExpiringOrEndingSoon(item, DateTimeUtils.todayEpochDay())

    fun effectiveEndDay(item: MedTaskEntity): Long? = repository.effectiveEndDay(item)
}
