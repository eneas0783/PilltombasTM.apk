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
import androidx.compose.runtime.mutableLongStateOf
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
    initialStartDateEpochDay: Long = DateTimeUtils.todayEpochDay(),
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
            existing?.unit ?: if ((existing?.kind ?: initialKind) == ItemKind.TASK) "tarefa" else "comprimidos"
        )
    }
    var intakeInstructions by remember { mutableStateOf(existing?.intakeInstructions ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var scheduleType by remember { mutableStateOf(existing?.scheduleType ?: ScheduleType.DAILY) }
    var daysMask by remember { mutableIntStateOf(existing?.daysOfWeekMask ?: 127) }
    var intervalText by remember { mutableStateOf((existing?.intervalValue ?: 2).toString()) }

    var durationType by remember { mutableStateOf(existing?.durationType ?: DurationType.ONGOING) }
    var durationDaysText by remember { mutableStateOf((existing?.durationDays ?: 14).toString()) }
    var startEpochDay by remember { mutableLongStateOf(existing?.startDateEpochDay ?: initialStartDateEpochDay) }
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
                add(EditableSlot(minuteOfDay = 8 * 60, dosageText = "1", label = "Manhã"))
            }
        }
    }

    var timePickerSlotIndex by remember { mutableIntStateOf(-1) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showExpiryDatePicker by remember { mutableStateOf(false) }

    val unitPresets = if (kind == ItemKind.MEDICATION) {
        listOf("comprimidos", "cápsulas", "mL", "g", "mg", "gotas", "injeções", "jatos")
    } else {
        listOf("tarefa", "min", "copos", "passos", "medições")
    }

    val instructionPresets = listOf(
        "Com as refeições",
        "Com água",
        "Antes de dormir",
        "Em jejum",
        "Rotina da manhã"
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
                    text = if (existing == null) "Novo Cadastro" else "Editar ${existing.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneGold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = WarmSilverText)
                }
            }

            // Seletor de tipo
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
                                unit = if (option == ItemKind.TASK) "tarefa" else "comprimidos"
                            }
                        },
                        label = {
                            Text(if (option == ItemKind.MEDICATION) "Medicamento" else "Tarefa Personalizada")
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

            // Nome manual (sem banco pré-definido)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = {
                    Text(if (kind == ItemKind.MEDICATION) "Nome do Medicamento (entrada manual)" else "Nome da Tarefa")
                },
                placeholder = {
                    Text(if (kind == ItemKind.MEDICATION) "ex.: Glicinato de Magnésio" else "ex.: Medir pressão arterial à noite")
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("med_name_input"),
                colors = goldFieldColors()
            )

            // Unidades personalizadas
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Unidade de Dosagem / Controle",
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
                    label = { Text("Unidade Personalizada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            // Instruções de Uso
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Instruções de Uso",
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
                    label = { Text("Como e quando tomar / realizar") },
                    placeholder = { Text("ex.: Tomar com alimentos e um copo cheio de água") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            // Múltiplos Horários e Dosagens (Vezes por dia)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (scheduleType == ScheduleType.INTERVAL_HOURS) "Dose e Horário Inicial" else "Vezes por dia • Horários e Doses",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = "Defina a quantidade para cada horário",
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
                            Text("Horário")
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
                                label = { Text("Qtd ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = goldFieldColors()
                            )

                            if (slots.size > 1 && scheduleType != ScheduleType.INTERVAL_HOURS) {
                                IconButton(onClick = { slots.removeAt(index) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remover horário",
                                        tint = CrimsonSkip
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Data de Início ou Data do Evento Único
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (scheduleType == ScheduleType.ONE_TIME) "Data do Evento" else "Data de Início",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                OutlinedButton(
                    onClick = { showStartDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_date_button"),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (scheduleType == ScheduleType.ONE_TIME) {
                            "Evento único em: ${DateTimeUtils.formatEpochDay(startEpochDay, "d 'de' MMM 'de' yyyy")}"
                        } else {
                            "Começar em: ${DateTimeUtils.formatEpochDay(startEpochDay, "d 'de' MMM 'de' yyyy")}"
                        }
                    )
                }
                if (startEpochDay > DateTimeUtils.todayEpochDay()) {
                    Text(
                        text = if (scheduleType == ScheduleType.ONE_TIME) {
                            "Este item será exibido apenas nesta data futura."
                        } else {
                            "As recorrências serão exibidas automaticamente a partir desta data futura."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                }
            }

            // Frequência
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Frequência do Esquema",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val freqOptions = listOf(
                        ScheduleType.ONE_TIME to "Evento único (apenas nesta data)",
                        ScheduleType.DAILY to "Todo dia",
                        ScheduleType.SPECIFIC_DAYS to "Dias da semana",
                        ScheduleType.INTERVAL_DAYS to "A cada X dias",
                        ScheduleType.INTERVAL_HOURS to "A cada X horas"
                    )
                    freqOptions.forEach { (type, label) ->
                        val sel = scheduleType == type
                        FilterChip(
                            selected = sel,
                            onClick = { scheduleType = type },
                            label = { Text(label) },
                            modifier = Modifier.testTag("freq_chip_${type.name.lowercase()}"),
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }

                if (scheduleType == ScheduleType.SPECIFIC_DAYS) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (dow in 0..6) {
                            val active = (daysMask and (1 shl dow)) != 0
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = daysMask xor (1 shl dow)
                                    if (next != 0) daysMask = next
                                },
                                label = {
                                    Text(
                                        text = DateTimeUtils.dayShortName(dow),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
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
                                if (scheduleType == ScheduleType.INTERVAL_DAYS) "Repetir a cada X dias"
                                else "Repetir a cada X horas"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = goldFieldColors()
                    )
                }
            }

            // Duração (apenas para esquemas recorrentes)
            if (scheduleType != ScheduleType.ONE_TIME) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Duração do Tratamento",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DurationType.ONGOING to "Contínuo",
                            DurationType.FOR_X_DAYS to "Por X dias",
                            DurationType.UNTIL_DATE to "Até a data"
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
                            label = { Text("Quantidade de dias") },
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
                                endDateEpochDay?.let { "Data Final: ${DateTimeUtils.formatEpochDay(it, "d 'de' MMM 'de' yyyy")}" }
                                    ?: "Escolher Data Final"
                            )
                        }
                    }
                }
            }

            // Estoque e Alertas de Reposição
            if (kind == ItemKind.MEDICATION) {
                LuxuryCard(containerColor = ObsidianCardElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Estoque e Alertas de Reposição",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "Desconta doses automaticamente e alerta quando estiver acabando",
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
                                label = { Text("Estoque Atual ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = goldFieldColors()
                            )
                            OutlinedTextField(
                                value = refillThresholdText,
                                onValueChange = { refillThresholdText = it },
                                label = { Text("Alertar quando ≤") },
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
                                    expiryDateEpochDay?.let { "Validade: ${DateTimeUtils.formatEpochDay(it, "d 'de' MMM 'de' yyyy")}" }
                                        ?: "Data de Validade (opcional)"
                                )
                            }
                            if (expiryDateEpochDay != null) {
                                TextButton(onClick = { expiryDateEpochDay = null }) {
                                    Text("Limpar", color = CrimsonSkip)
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
                    label = { Text("Motivo da Alteração de Dose/Esquema (histórico)") },
                    placeholder = { Text("ex.: Médico aumentou a dose da noite") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observações Adicionais (opcional)") },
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
                        errorText = "Por favor, informe um nome."
                        return@Button
                    }
                    val parsedSlots = (if (scheduleType == ScheduleType.INTERVAL_HOURS) slots.take(1) else slots)
                        .map {
                            SlotInput(
                                minuteOfDay = it.minuteOfDay,
                                dosageAmount = it.dosageText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0,
                                slotLabel = it.label
                            )
                        }
                    val primaryDose = parsedSlots.firstOrNull()?.dosageAmount ?: 1.0
                    val intervalVal = (intervalText.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val resolvedDurationType = if (scheduleType == ScheduleType.ONE_TIME) DurationType.FOR_X_DAYS else durationType
                    val durDays = when {
                        scheduleType == ScheduleType.ONE_TIME -> 1
                        resolvedDurationType == DurationType.FOR_X_DAYS -> (durationDaysText.toIntOrNull() ?: 7).coerceAtLeast(1)
                        else -> null
                    }
                    val resolvedEnd = when {
                        scheduleType == ScheduleType.ONE_TIME -> startEpochDay
                        resolvedDurationType == DurationType.UNTIL_DATE ->
                            (endDateEpochDay ?: (startEpochDay + 30)).coerceAtLeast(startEpochDay)
                        else -> null
                    }

                    onSave(
                        existing?.id,
                        trimmedName,
                        kind,
                        unit.trim().ifEmpty { if (kind == ItemKind.TASK) "tarefa" else "comprimidos" },
                        primaryDose,
                        intakeInstructions,
                        notes,
                        scheduleType,
                        daysMask,
                        intervalVal,
                        resolvedDurationType,
                        durDays,
                        startEpochDay,
                        resolvedEnd,
                        trackStock,
                        stockCountText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        refillThresholdText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 5.0,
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
                    text = if (existing == null) "Salvar Esquema" else "Salvar Alterações",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (timePickerSlotIndex in slots.indices) {
        val currentMin = slots[timePickerSlotIndex].minuteOfDay
        val pickerState = rememberTimePickerState(
            initialHour = currentMin / 60,
            initialMinute = currentMin % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { timePickerSlotIndex = -1 },
            containerColor = ObsidianCard,
            title = { Text("Selecionar Horário do Lembrete", color = ChampagneGold) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newMin = pickerState.hour * 60 + pickerState.minute
                        slots[timePickerSlotIndex] = slots[timePickerSlotIndex].copy(minuteOfDay = newMin)
                        timePickerSlotIndex = -1
                    }
                ) {
                    Text("Aplicar", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { timePickerSlotIndex = -1 }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        )
    }

    if (showStartDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToStartMillis(startEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = DateTimeUtils.millisToEpochDay(millis)
                        startEpochDay = picked
                        if (endDateEpochDay != null && endDateEpochDay!! < picked) {
                            endDateEpochDay = picked
                        }
                    }
                    showStartDatePicker = false
                }) {
                    Text("Selecionar", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        text = if (scheduleType == ScheduleType.ONE_TIME) "Selecionar data do evento" else "Selecionar data de início",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                }
            )
        }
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
                        endDateEpochDay = DateTimeUtils.millisToEpochDay(it).coerceAtLeast(startEpochDay)
                    }
                    showEndDatePicker = false
                }) {
                    Text("Selecionar", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        text = "Selecionar data final",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                }
            )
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
                    Text("Selecionar", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryDatePicker = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        text = "Selecionar data de validade",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                }
            )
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
