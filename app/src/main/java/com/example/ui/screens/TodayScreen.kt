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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.repository.ScheduledDoseInstance
import com.example.ui.components.AdherenceGoldRing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldCapsuleBadge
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
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

@Composable
fun TodayScreen(
    selectedEpochDay: Long,
    timeline: List<ScheduledDoseInstance>,
    adherencePercent: Int,
    takenCount: Int,
    totalCount: Int,
    alertItems: List<MedTaskEntity>,
    onSelectDay: (Long) -> Unit,
    onMarkStatus: (ScheduledDoseInstance, DoseStatus) -> Unit,
    onUndo: (ScheduledDoseInstance) -> Unit,
    onOpenNewForm: () -> Unit,
    onOpenAlertsTab: () -> Unit
) {
    val today = remember { DateTimeUtils.todayEpochDay() }
    val dayStrip = remember(today) { (-3L..3L).map { today + it } }
    val skippedCount = timeline.count { it.isSkipped }
    val pendingCount = timeline.count { !it.isHandled }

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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (selectedEpochDay == today) "Hoje" else DateTimeUtils.formatEpochDay(selectedEpochDay, "EEEE").replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.displaySmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = DateTimeUtils.formatEpochDay(selectedEpochDay, "d 'de' MMMM 'de' yyyy"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSilverText
                        )
                    }
                    GoldCapsuleBadge(size = 42.dp)
                }
            }

            // Faixa de 7 dias
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dayStrip) { day ->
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isToday) "HOJE" else DateTimeUtils.formatEpochDay(day, "EEE").replace(".", "").uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ChampagneGold else MutedAshText
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = DateTimeUtils.formatEpochDay(day, "d"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) IvoryText else WarmSilverText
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
                                text = "Adesão Diária",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    totalCount == 0 -> "Nenhuma dose ou tarefa agendada para esta data."
                                    pendingCount == 0 && takenCount == totalCount -> "Todos os itens agendados foram concluídos."
                                    else -> "$pendingCount pendente(s) · $takenCount tomado(s) · $skippedCount pulado(s)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSilverText
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPillChip(
                                    text = "TOMADOS: $takenCount",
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
                        title = "Sua Rotina Diária Está Livre",
                        subtitle = "Adicione seus medicamentos personalizados, dosagens flexíveis ou tarefas diárias de saúde para acompanhar sua adesão.",
                        ctaLabel = "+ Adicionar Remédio ou Tarefa",
                        ctaTestTag = "empty_today_add_button",
                        onCtaClick = onOpenNewForm
                    )
                }
            } else {
                item {
                    Text(
                        text = "Linha do Tempo de Hoje",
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
}

@Composable
private fun TimelineDoseCard(
    instance: ScheduledDoseInstance,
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

    LuxuryCard(borderColor = borderColor) {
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

            if (instance.isTaken) {
                StatusPillChip(
                    if (item.kind == ItemKind.MEDICATION) "TOMADO" else "CONCLUÍDO",
                    EmeraldTaken,
                    EmeraldContainer
                )
            } else if (instance.isSkipped) {
                StatusPillChip("PULADO", CrimsonSkip, CrimsonContainer)
            } else {
                StatusPillChip("PENDENTE", ChampagneGold, MutedGoldTint)
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText
        )

        Spacer(Modifier.height(4.dp))

        val doseText = "${DateTimeUtils.formatDosage(instance.dosageAmount)} ${item.unit}"
        val instrText = if (item.intakeInstructions.isNotBlank()) " · ${item.intakeInstructions}" else ""
        Text(
            text = "$doseText$instrText",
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
                        text = if (item.kind == ItemKind.MEDICATION) "Tomado" else "Concluído",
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
