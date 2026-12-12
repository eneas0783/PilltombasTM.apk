package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DurationType
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.ScheduleType
import com.example.data.repository.SlotInput
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonSkip
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

private data class EditableSlot(
    val minuteOfDay: Int,
    val dosageText: String,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedTaskFormSheet(
    editingItem: MedTaskWithDetails?,
    initialKind: ItemKind = ItemKind.MEDICATION,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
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
        dosageChangeReason: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = editingItem?.item

    var kind by remember { mutableStateOf(existing?.kind ?: initialKind) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var unit by remember {
        mutableStateOf(
            existing?.unit ?: if ((existing?.kind ?: initialKind) == ItemKind.TASK) "task" else "pill"
        )
    }
    var intakeInstructions by remember { mutableStateOf(existing?.intakeInstructions ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var scheduleType by remember { mutableStateOf(existing?.scheduleType ?: ScheduleType.DAILY) }
    var daysMask by remember { mutableIntStateOf(existing?.daysOfWeekMask ?: 127) }
    var intervalText by remember { mutableStateOf((existing?.intervalValue ?: 2).toString()) }

    var durationType by remember { mutableStateOf(existing?.durationType ?: DurationType.ONGOING) }
    var durationDaysText by remember { mutableStateOf((existing?.durationDays ?: 14).toString()) }
    val startEpochDay = remember { existing?.startDateEpochDay ?: DateTimeUtils.todayEpochDay() }
    var endDateEpochDay by remember { mutableStateOf(existing?.endDateEpochDay) }

    var trackStock by remember { mutableStateOf(existing?.trackStock ?: true) }
    var stockCountText by remember {
        mutableStateOf(
            existing?.let { DateTimeUtils.formatDosage(it.stockCount) } ?: "30"
        )
    }
    var refillThresholdText by remember {
        mutableStateOf(
            existing?.let { DateTimeUtils.formatDosage(it.refillThreshold) } ?: "5"
        )
    }
    var expiryDateEpochDay by remember { mutableStateOf(existing?.expiryDateEpochDay) }
    var dosageChangeReason by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val slots = remember {
        mutableStateListOf<EditableSlot>().apply {
            val initialSlots = editingItem?.slots?.sortedBy { it.minuteOfDay }
            if (!initialSlots.isNullOrEmpty()) {
                initialSlots.forEach {
                    add(
                        EditableSlot(
                            minuteOfDay = it.minuteOfDay,
                            dosageText = DateTimeUtils.formatDosage(it.dosageAmount),
                            label = it.slotLabel
                        )
                    )
                }
            } else {
                add(EditableSlot(minuteOfDay = 8 * 60, dosageText = "1", label = "Morning"))
            }
        }
    }

    var timePickerSlotIndex by remember { mutableIntStateOf(-1) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showExpiryDatePicker by remember { mutableStateOf(false) }

    val unitPresets = if (kind == ItemKind.MEDICATION) {
        listOf("pill", "capsule", "mL", "mg", "g", "drops", "injections", "puff")
    } else {
        listOf("task", "min", "glasses", "steps", "checks")
    }

    val instructionPresets = listOf(
        "With meals",
        "With water",
        "Before bed",
        "Empty stomach",
        "Morning routine"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard,
        contentColor = IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "New Entry" else "Edit ${existing.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneGold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmSilverText)
                }
            }

            // Kind switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ItemKind.entries.forEach { option ->
                    val selected = kind == option
                    FilterChip(
                        selected = selected,
                        onClick = {
                            kind = option
                            if (existing == null) {
                                unit = if (option == ItemKind.TASK) "task" else "pill"
                            }
                        },
                        label = {
                            Text(if (option == ItemKind.MEDICATION) "Medication" else "Custom Task")
                        },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MutedGoldTint,
                            selectedLabelColor = ChampagneGold,
                            containerColor = ObsidianCardElevated,
                            labelColor = WarmSilverText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = ImperialGold
                        )
                    )
                }
            }

            // Manual Name (No predefined drug database)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = {
                    Text(if (kind == ItemKind.MEDICATION) "Medication Name (custom entry)" else "Task Name")
                },
                placeholder = {
                    Text(if (kind == ItemKind.MEDICATION) "e.g. Magnesium Glycinate" else "e.g. Evening Blood Pressure Check")
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("med_name_input"),
                colors = goldFieldColors()
            )

            // Custom Units
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Dosage / Tracking Unit",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    unitPresets.forEach { preset ->
                        val selected = unit.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { unit = preset },
                            label = { Text(preset) },
                            colors = goldChipColors(),
                            border = goldChipBorder(selected)
                        )
                    }
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Custom Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            // Intake Instructions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Intake Instructions",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    instructionPresets.forEach { preset ->
                        val selected = intakeInstructions.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { intakeInstructions = preset },
                            label = { Text(preset) },
                            colors = goldChipColors(),
                            border = goldChipBorder(selected)
                        )
                    }
                }
                OutlinedTextField(
                    value = intakeInstructions,
                    onValueChange = { intakeInstructions = it },
                    label = { Text("How & when to take / complete") },
                    placeholder = { Text("e.g. Take with food and a full glass of water") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            // Multiple Dosage Time Slots
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (scheduleType == ScheduleType.INTERVAL_HOURS) "Starting Dose & Time" else "Dosage Times & Amounts",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = "Set custom dosage per time slot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText
                        )
                    }
                    if (scheduleType != ScheduleType.INTERVAL_HOURS) {
                        OutlinedButton(
                            onClick = {
                                val nextMin = ((slots.lastOrNull()?.minuteOfDay ?: 480) + 240) % 1440
                                slots.add(EditableSlot(nextMin, slots.lastOrNull()?.dosageText ?: "1", ""))
                            },
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Slot")
                        }
                    }
                }

                val displaySlots = if (scheduleType == ScheduleType.INTERVAL_HOURS) slots.take(1) else slots
                displaySlots.forEachIndexed { index, slot ->
                    LuxuryCard(containerColor = ObsidianCardElevated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { timePickerSlotIndex = index },
                                border = BorderStroke(1.dp, ImperialGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(DateTimeUtils.formatMinuteOfDay(slot.minuteOfDay))
                            }

                            OutlinedTextField(
                                value = slot.dosageText,
                                onValueChange = { txt ->
                                    slots[index] = slot.copy(dosageText = txt)
                                },
                                label = { Text("Amt ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = goldFieldColors()
                            )

                            if (slots.size > 1 && scheduleType != ScheduleType.INTERVAL_HOURS) {
                                IconButton(onClick = { slots.removeAt(index) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove slot",
                                        tint = CrimsonSkip
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Schedule Frequency
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Schedule Frequency",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val freqOptions = listOf(
                        ScheduleType.DAILY to "Daily",
                        ScheduleType.SPECIFIC_DAYS to "Specific Days",
                        ScheduleType.INTERVAL_DAYS to "Every X Days",
                        ScheduleType.INTERVAL_HOURS to "Every X Hours"
                    )
                    freqOptions.forEach { (type, label) ->
                        val sel = scheduleType == type
                        FilterChip(
                            selected = sel,
                            onClick = { scheduleType = type },
                            label = { Text(label) },
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }

                if (scheduleType == ScheduleType.SPECIFIC_DAYS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (dow in 0..6) {
                            val active = (daysMask and (1 shl dow)) != 0
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = daysMask xor (1 shl dow)
                                    if (next != 0) daysMask = next
                                },
                                label = { Text(DateTimeUtils.dayShortName(dow).take(2)) },
                                colors = goldChipColors(),
                                border = goldChipBorder(active)
                            )
                        }
                    }
                } else if (scheduleType == ScheduleType.INTERVAL_DAYS || scheduleType == ScheduleType.INTERVAL_HOURS) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter { ch -> ch.isDigit() } },
                        label = {
                            Text(
                                if (scheduleType == ScheduleType.INTERVAL_DAYS) "Repeat every X days"
                                else "Repeat every X hours"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = goldFieldColors()
                    )
                }
            }

            // Duration
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Treatment Duration",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        DurationType.ONGOING to "Ongoing",
                        DurationType.FOR_X_DAYS to "For X Days",
                        DurationType.UNTIL_DATE to "Until Date"
                    ).forEach { (type, label) ->
                        val sel = durationType == type
                        FilterChip(
                            selected = sel,
                            onClick = { durationType = type },
                            label = { Text(label) },
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }

                if (durationType == DurationType.FOR_X_DAYS) {
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Number of days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = goldFieldColors()
                    )
                } else if (durationType == DurationType.UNTIL_DATE) {
                    OutlinedButton(
                        onClick = { showEndDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            endDateEpochDay?.let { "End Date: ${DateTimeUtils.formatEpochDay(it, "MMM d, yyyy")}" }
                                ?: "Pick End Date"
                        )
                    }
                }
            }

            // Stock & Refill Alerts for Medications
            if (kind == ItemKind.MEDICATION) {
                LuxuryCard(containerColor = ObsidianCardElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stock & Refill Alerts",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "Automatically deduct doses & alert at low stock",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                        Switch(
                            checked = trackStock,
                            onCheckedChange = { trackStock = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureBlack,
                                checkedTrackColor = ImperialGold
                            )
                        )
                    }

                    if (trackStock) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = stockCountText,
                                onValueChange = { stockCountText = it },
                                label = { Text("Current Stock ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = goldFieldColors()
                            )
                            OutlinedTextField(
                                value = refillThresholdText,
                                onValueChange = { refillThresholdText = it },
                                label = { Text("Alert when ≤") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = goldFieldColors()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showExpiryDatePicker = true },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmSilverText)
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    expiryDateEpochDay?.let { "Expires: ${DateTimeUtils.formatEpochDay(it, "MMM d, yyyy")}" }
                                        ?: "Optional Expiry Date"
                                )
                            }
                            if (expiryDateEpochDay != null) {
                                TextButton(onClick = { expiryDateEpochDay = null }) {
                                    Text("Clear", color = CrimsonSkip)
                                }
                            }
                        }
                    }
                }
            }

            if (existing != null) {
                OutlinedTextField(
                    value = dosageChangeReason,
                    onValueChange = { dosageChangeReason = it },
                    label = { Text("Dosage / Schedule Change Note (for history log)") },
                    placeholder = { Text("e.g. Doctor increased evening dose") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = goldFieldColors()
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonSkip
                )
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorText = "Please enter a name."
                        return@Button
                    }
                    val parsedSlots = (if (scheduleType == ScheduleType.INTERVAL_HOURS) slots.take(1) else slots)
                        .map {
                            SlotInput(
                                minuteOfDay = it.minuteOfDay,
                                dosageAmount = it.dosageText.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0,
                                slotLabel = it.label
                            )
                        }
                    val primaryDose = parsedSlots.firstOrNull()?.dosageAmount ?: 1.0
                    val intervalVal = (intervalText.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val durDays = if (durationType == DurationType.FOR_X_DAYS) {
                        (durationDaysText.toIntOrNull() ?: 7).coerceAtLeast(1)
                    } else null
                    val resolvedEnd = if (durationType == DurationType.UNTIL_DATE) {
                        endDateEpochDay ?: (startEpochDay + 30)
                    } else null

                    onSave(
                        existing?.id,
                        trimmedName,
                        kind,
                        unit.trim().ifEmpty { "pill" },
                        primaryDose,
                        intakeInstructions,
                        notes,
                        scheduleType,
                        daysMask,
                        intervalVal,
                        durationType,
                        durDays,
                        startEpochDay,
                        resolvedEnd,
                        trackStock,
                        stockCountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        refillThresholdText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 5.0,
                        expiryDateEpochDay,
                        parsedSlots,
                        dosageChangeReason
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_med_task_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (existing == null) "Save Schedule" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Time Picker Dialog
    if (timePickerSlotIndex in slots.indices) {
        val currentMin = slots[timePickerSlotIndex].minuteOfDay
        val pickerState = rememberTimePickerState(
            initialHour = currentMin / 60,
            initialMinute = currentMin % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { timePickerSlotIndex = -1 },
            containerColor = ObsidianCard,
            title = { Text("Select Reminder Time", color = ChampagneGold) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newMin = pickerState.hour * 60 + pickerState.minute
                        slots[timePickerSlotIndex] = slots[timePickerSlotIndex].copy(minuteOfDay = newMin)
                        timePickerSlotIndex = -1
                    }
                ) {
                    Text("Apply", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { timePickerSlotIndex = -1 }) {
                    Text("Cancel", color = WarmSilverText)
                }
            }
        )
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToStartMillis(endDateEpochDay ?: (startEpochDay + 14))
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        endDateEpochDay = DateTimeUtils.millisToEpochDay(it)
                    }
                    showEndDatePicker = false
                }) {
                    Text("Select", color = ImperialGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Cancel", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showExpiryDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToStartMillis(expiryDateEpochDay ?: (startEpochDay + 90))
        )
        DatePickerDialog(
            onDismissRequest = { showExpiryDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        expiryDateEpochDay = DateTimeUtils.millisToEpochDay(it)
                    }
                    showExpiryDatePicker = false
                }) {
                    Text("Select", color = ImperialGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryDatePicker = false }) {
                    Text("Cancel", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun goldFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ImperialGold,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = ChampagneGold,
    unfocusedLabelColor = WarmSilverText,
    cursorColor = ImperialGold,
    focusedTextColor = IvoryText,
    unfocusedTextColor = IvoryText
)

@Composable
fun goldChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MutedGoldTint,
    selectedLabelColor = ChampagneGold,
    containerColor = ObsidianCardElevated,
    labelColor = WarmSilverText
)

@Composable
fun goldChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = ObsidianOutline,
    selectedBorderColor = ImperialGold
)
