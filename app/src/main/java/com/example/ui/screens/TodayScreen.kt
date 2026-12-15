package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DoseStatus
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskEntity
import com.example.data.local.ScheduleType
import com.example.data.repository.ScheduledDoseInstance
import com.example.ui.components.AdherenceGoldRing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPillChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonSkip
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTaken
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    selectedEpochDay: Long,
    timeline: List<ScheduledDoseInstance>,
    adherencePercent: Int,
    takenCount: Int,
    totalCount: Int,
    alertItems: List<MedTaskEntity>,
    overdueItems: List<ScheduledDoseInstance>,
    onSelectDay: (Long) -> Unit,
    onMarkStatus: (ScheduledDoseInstance, DoseStatus) -> Unit,
    onCompleteOverdue: (ScheduledDoseInstance) -> Unit,
    onExcludeOverdue: (ScheduledDoseInstance) -> Unit,
    onUndo: (ScheduledDoseInstance) -> Unit,
    onOpenNewForm: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onRemoveOccurrence: (Long, Long) -> Unit,
    onDeleteSeries: (Long) -> Unit,
    onOpenAlertsTab: () -> Unit
) {
    val today = remember { DateTimeUtils.todayEpochDay() }
    val dayStrip = remember(today, selectedEpochDay) {
        val stripStart = minOf(today - 3L, selectedEpochDay - 3L)
        val stripEnd = maxOf(today + 21L, selectedEpochDay + 7L)
        (stripStart..stripEnd).toList()
    }
    val dayListState = rememberLazyListState()
    LaunchedEffect(selectedEpochDay, dayStrip) {
        val idx = dayStrip.indexOf(selectedEpochDay)
        if (idx >= 0) {
            dayListState.animateScrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    var showCalendarPicker by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<MedTaskEntity?>(null) }

    val skippedCount = timeline.count { it.isSkipped }
    val pendingCount = timeline.count { !it.isHandled }
    val isFutureDay = selectedEpochDay > today

    val headingText = when (selectedEpochDay) {
        today -> "Hoje"
        today + 1L -> "Amanhã"
        today - 1L -> "Ontem"
        else -> DateTimeUtils.dayFullName(DateTimeUtils.dayOfWeekIndex(selectedEpochDay))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabeçalho com data e botão de Calendário
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChampagneGold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateTimeUtils.formatEpochDay(selectedEpochDay, "d 'de' MMMM 'de' yyyy"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSilverText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedEpochDay != today) {
                            OutlinedButton(
                                onClick = { onSelectDay(today) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("jump_to_today_button"),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hoje")
                            }
                        }
                        OutlinedButton(
                            onClick = { showCalendarPicker = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("today_calendar_button"),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Selecionar data no calendário",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Calendário")
                        }
                    }
                }
            }

            // Alerta persistente no topo para itens pendentes ou pulados de dias anteriores
            if (overdueItems.isNotEmpty()) {
                item(key = "today_overdue_alert") {
                    OverdueItemsAlertCard(
                        overdueItems = overdueItems,
                        onComplete = onCompleteOverdue,
                        onExclude = onExcludeOverdue
                    )
                }
            }

            // Faixa contínua de datas (inclui próximas semanas automaticamente)
            item {
                LazyRow(
                    state = dayListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dayStrip, key = { it }) { day ->
                        val isSelected = day == selectedEpochDay
                        val isToday = day == today
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectDay(day) }
                                .testTag("day_chip_$day"),
                            color = if (isSelected) MutedGoldTint else ObsidianCard,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ImperialGold else ObsidianOutline
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 56.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isToday) "HOJE" else DateTimeUtils.dayShortName(DateTimeUtils.dayOfWeekIndex(day)).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ChampagneGold else MutedAshText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = DateTimeUtils.formatEpochDay(day, "d"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) IvoryText else WarmSilverText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Cartão de Adesão Diária
            item {
                LuxuryCard(borderColor = ImperialGold.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFutureDay) "Planejamento da Data" else "Adesão Diária",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    totalCount == 0 -> "Nenhuma dose ou tarefa agendada para esta data."
                                    pendingCount == 0 && takenCount == totalCount -> "Todos os itens agendados foram concluídos."
                                    isFutureDay -> "$totalCount item(ns) programado(s) para esta data."
                                    else -> "$pendingCount pendente(s) · $takenCount concluído(s) · $skippedCount pulado(s)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSilverText
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPillChip(
                                    text = "CONCLUÍDOS: $takenCount",
                                    textColor = EmeraldTaken,
                                    containerColor = EmeraldContainer
                                )
                                if (skippedCount > 0) {
                                    StatusPillChip(
                                        text = "PULADOS: $skippedCount",
                                        textColor = CrimsonSkip,
                                        containerColor = CrimsonContainer
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        AdherenceGoldRing(
                            percentage = adherencePercent,
                            takenCount = takenCount,
                            totalCount = totalCount
                        )
                    }
                }
            }

            // Faixa de Alerta de Reposição / Validade
            item {
                AnimatedVisibility(visible = alertItems.isNotEmpty()) {
                    LuxuryCard(
                        borderColor = AmberRefill.copy(alpha = 0.65f),
                        containerColor = AmberContainer.copy(alpha = 0.65f),
                        onClick = onOpenAlertsTab
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = "Alerta de reposição",
                                    tint = AmberRefill
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${alertItems.size} Alerta(s) de Reposição / Validade",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AmberRefill
                                    )
                                    Text(
                                        text = alertItems.take(2).joinToString(", ") { it.name },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Ver",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold
                            )
                        }
                    }
                }
            }

            // Linha do Tempo ou Estado Vazio
            if (timeline.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = if (selectedEpochDay == today) "Sua Rotina Diária Está Livre" else "Nenhum Item Nesta Data",
                        subtitle = if (isFutureDay) {
                            "Adicione um medicamento ou tarefa para esta data futura, seja como evento único ou esquema recorrente."
                        } else {
                            "Adicione seus medicamentos personalizados, dosagens flexíveis ou tarefas diárias de saúde para acompanhar sua adesão."
                        },
                        ctaLabel = "+ Adicionar Remédio ou Tarefa",
                        ctaTestTag = "empty_today_add_button",
                        onCtaClick = onOpenNewForm
                    )
                }
            } else {
                item {
                    Text(
                        text = if (selectedEpochDay == today) {
                            "Linha do Tempo de Hoje"
                        } else {
                            "Programação de ${DateTimeUtils.formatEpochDay(selectedEpochDay, "d 'de' MMM")}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(
                    items = timeline,
                    key = { "${it.item.id}_${it.slotId}_${it.scheduledMinuteOfDay}" }
                ) { instance ->
                    TimelineDoseCard(
                        instance = instance,
                        isFutureDate = isFutureDay,
                        onOpenDetails = { onOpenDetails(instance.item.id) },
                        onRequestDelete = { itemToDelete = instance.item },
                        onTaken = { onMarkStatus(instance, DoseStatus.TAKEN) },
                        onSkip = { onMarkStatus(instance, DoseStatus.SKIPPED) },
                        onUndo = { onUndo(instance) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenNewForm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("today_fab_add"),
            containerColor = ImperialGold,
            contentColor = PureBlack
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Adicionar medicamento ou tarefa")
        }
    }

    if (showCalendarPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToStartMillis(selectedEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showCalendarPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onSelectDay(DateTimeUtils.millisToEpochDay(millis))
                    }
                    showCalendarPicker = false
                }) {
                    Text("Selecionar", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarPicker = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        text = "Selecionar data",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                }
            )
        }
    }

    itemToDelete?.let { target ->
        val isRecurring = target.scheduleType != ScheduleType.ONE_TIME
        val dateLabel = DateTimeUtils.formatEpochDay(selectedEpochDay, "d 'de' MMMM 'de' yyyy")
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = ObsidianCard,
            title = { Text("Remover ${target.name}?", color = CrimsonSkip) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isRecurring) {
                            "Deseja remover apenas a ocorrência de $dateLabel ou excluir todas as recorrências?"
                        } else {
                            "Deseja remover este evento único agendado para $dateLabel?"
                        },
                        color = WarmSilverText
                    )
                    if (isRecurring) {
                        OutlinedButton(
                            onClick = {
                                val id = target.id
                                itemToDelete = null
                                onRemoveOccurrence(id, selectedEpochDay)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("remove_only_this_date_button"),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Remover apenas desta data", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val id = target.id
                                itemToDelete = null
                                onDeleteSeries(id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("remove_all_recurrences_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonSkip,
                                contentColor = IvoryText
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Remover todas as recorrências", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                if (!isRecurring) {
                    TextButton(onClick = {
                        val id = target.id
                        itemToDelete = null
                        onDeleteSeries(id)
                    }) {
                        Text("Remover", color = CrimsonSkip, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        )
    }
}

@Composable
private fun TimelineDoseCard(
    instance: ScheduledDoseInstance,
    isFutureDate: Boolean,
    onOpenDetails: () -> Unit,
    onRequestDelete: () -> Unit,
    onTaken: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit
) {
    val item = instance.item
    val borderColor = when {
        instance.isTaken -> EmeraldTaken.copy(alpha = 0.45f)
        instance.isSkipped -> CrimsonSkip.copy(alpha = 0.45f)
        else -> ObsidianOutline
    }

    LuxuryCard(
        borderColor = borderColor,
        onClick = onOpenDetails
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MutedGoldTint,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, ImperialGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = DateTimeUtils.formatMinuteOfDay(instance.scheduledMinuteOfDay),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (item.kind == ItemKind.MEDICATION) Icons.Filled.Medication else Icons.Filled.TaskAlt,
                    contentDescription = null,
                    tint = WarmSilverText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (item.kind == ItemKind.MEDICATION) "REMÉDIO" else "TAREFA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAshText
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (instance.isTaken) {
                    StatusPillChip(
                        "CONCLUÍDO",
                        EmeraldTaken,
                        EmeraldContainer
                    )
                } else if (instance.isSkipped) {
                    StatusPillChip("PULADO", CrimsonSkip, CrimsonContainer)
                } else {
                    StatusPillChip(
                        if (isFutureDate) "AGENDADO" else "PENDENTE",
                        ChampagneGold,
                        MutedGoldTint
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_dose_${item.id}_${instance.scheduledMinuteOfDay}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remover ${item.name}",
                        tint = CrimsonSkip.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText
        )

        Spacer(Modifier.height(4.dp))

        val doseText = "${DateTimeUtils.formatDosage(instance.dosageAmount)} ${item.unit}"
        val instrText = if (item.intakeInstructions.isNotBlank()) " · ${item.intakeInstructions}" else ""
        val oneTimeBadge = if (item.scheduleType == ScheduleType.ONE_TIME) " · Evento único" else ""
        Text(
            text = "$doseText$instrText$oneTimeBadge",
            style = MaterialTheme.typography.bodyMedium,
            color = ChampagneGold.copy(alpha = 0.9f)
        )

        Spacer(Modifier.height(14.dp))

        if (!instance.isHandled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTaken,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("take_dose_${item.id}_${instance.scheduledMinuteOfDay}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = PureBlack
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Concluído",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                        .testTag("skip_dose_${item.id}_${instance.scheduledMinuteOfDay}"),
                    border = BorderStroke(1.dp, CrimsonSkip.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonSkip),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pular")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = instance.event?.let {
                        "Registrado às ${DateTimeUtils.formatMillis(it.actionTimeMillis, "HH:mm")}"
                    } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilverText
                )
                TextButton(
                    onClick = onUndo,
                    modifier = Modifier.testTag("undo_dose_${item.id}_${instance.scheduledMinuteOfDay}")
                ) {
                    Icon(Icons.Filled.Undo, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Desfazer", color = ChampagneGold)
                }
            }
        }
    }
}

@Composable
private fun OverdueItemsAlertCard(
    overdueItems: List<ScheduledDoseInstance>,
    onComplete: (ScheduledDoseInstance) -> Unit,
    onExclude: (ScheduledDoseInstance) -> Unit
) {
    LuxuryCard(
        borderColor = CrimsonSkip.copy(alpha = 0.75f),
        containerColor = CrimsonContainer.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overdue_alert_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = "Alerta de pendências anteriores",
                    tint = CrimsonSkip
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pendências de Dias Anteriores (${overdueItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Itens pendentes ou pulados permanecem visíveis até você concluir ou excluir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                }
            }

            overdueItems.forEach { instance ->
                val item = instance.item
                val dateTimeLabel = "${DateTimeUtils.formatEpochDay(instance.scheduledDateEpochDay, "dd/MM")} às ${DateTimeUtils.formatMinuteOfDay(instance.scheduledMinuteOfDay)}"
                val doseInfo = if (item.kind == ItemKind.MEDICATION) {
                    "${DateTimeUtils.formatDosage(instance.dosageAmount)} ${item.unit}"
                } else {
                    "Tarefa"
                }

                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overdue_item_${item.id}_${instance.scheduledDateEpochDay}_${instance.scheduledMinuteOfDay}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IvoryText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$dateTimeLabel · $doseInfo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold.copy(alpha = 0.9f)
                                )
                            }
                            StatusPillChip(
                                text = if (instance.isSkipped) "PULADO" else "PENDENTE",
                                textColor = if (instance.isSkipped) CrimsonSkip else AmberRefill,
                                containerColor = if (instance.isSkipped) CrimsonContainer else AmberContainer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onComplete(instance) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("overdue_complete_${item.id}_${instance.scheduledDateEpochDay}_${instance.scheduledMinuteOfDay}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialGold,
                                    contentColor = PureBlack
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Concluir", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onExclude(instance) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("overdue_exclude_${item.id}_${instance.scheduledDateEpochDay}_${instance.scheduledMinuteOfDay}"),
                                border = BorderStroke(1.dp, CrimsonSkip.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonSkip),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Excluir")
                            }
                        }
                    }
                }
            }
        }
    }
}
