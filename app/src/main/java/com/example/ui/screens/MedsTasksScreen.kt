package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DosageChangeEntity
import com.example.data.local.DurationType
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskEntity
import com.example.data.local.MedTaskWithDetails
import com.example.data.local.ScheduleType
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.goldChipBorder
import com.example.ui.components.goldChipColors
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

private enum class MedsFilter {
    ALL, MEDS, TASKS, ALERTS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedsTasksScreen(
    items: List<MedTaskWithDetails>,
    dosageChanges: List<DosageChangeEntity>,
    isLowStock: (MedTaskEntity) -> Boolean,
    isExpiringSoon: (MedTaskEntity) -> Boolean,
    effectiveEndDay: (MedTaskEntity) -> Long?,
    onAddNew: (ItemKind) -> Unit,
    onOpenDetails: (MedTaskWithDetails) -> Unit,
    onQuickRestock: (Long, Double) -> Unit
) {
    var filter by remember { mutableStateOf(MedsFilter.ALL) }
    val today = remember { DateTimeUtils.todayEpochDay() }

    val filteredItems = remember(items, filter) {
        when (filter) {
            MedsFilter.ALL -> items
            MedsFilter.MEDS -> items.filter { it.item.kind == ItemKind.MEDICATION }
            MedsFilter.TASKS -> items.filter { it.item.kind == ItemKind.TASK }
            MedsFilter.ALERTS -> items.filter { isLowStock(it.item) || isExpiringSoon(it.item) }
        }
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
            item(key = "meds_header") {
                Text(
                    text = "Remédios e Tarefas",
                    style = MaterialTheme.typography.displaySmall,
                    color = ChampagneGold
                )
                Text(
                    text = "Prescrições personalizadas, múltiplos horários, alertas de estoque e histórico",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSilverText
                )
            }

            // Chips de Filtro
            item(key = "meds_filters") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        MedsFilter.ALL to "Todos (${items.size})",
                        MedsFilter.MEDS to "Remédios (${items.count { it.item.kind == ItemKind.MEDICATION }})",
                        MedsFilter.TASKS to "Tarefas (${items.count { it.item.kind == ItemKind.TASK }})",
                        MedsFilter.ALERTS to "Alertas (${items.count { isLowStock(it.item) || isExpiringSoon(it.item) }})"
                    )
                    options.forEach { (opt, label) ->
                        val sel = filter == opt
                        FilterChip(
                            selected = sel,
                            onClick = { filter = opt },
                            label = { Text(label) },
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }
            }

            // Botões Rápidos de Adição
            item(key = "meds_quick_add") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddNew(ItemKind.MEDICATION) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_medication_button"),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Medication, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ Medicamento")
                    }
                    OutlinedButton(
                        onClick = { onAddNew(ItemKind.TASK) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_task_button"),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryText),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ Tarefa")
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "meds_empty") {
                    EmptyStatePanel(
                        title = if (filter == MedsFilter.ALERTS) "Sem Alertas de Reposição" else "Nenhum Cadastro Ainda",
                        subtitle = if (filter == MedsFilter.ALERTS) {
                            "Todos os medicamentos monitorados estão com estoque acima do limite de alerta."
                        } else {
                            "Digite manualmente qualquer nome de medicamento, unidade personalizada (comprimidos, mL, mg, gotas), horários de dose ou tarefa diária de saúde."
                        },
                        ctaLabel = "+ Criar Primeiro Cadastro",
                        ctaTestTag = "empty_meds_add_button",
                        onCtaClick = { onAddNew(ItemKind.MEDICATION) }
                    )
                }
            } else {
                items(filteredItems, key = { "med_${it.item.id}" }) { details ->
                    val item = details.item
                    val lowStock = isLowStock(item)
                    val expSoon = isExpiringSoon(item)
                    val endDay = effectiveEndDay(item)
                    val slots = details.slots.sortedBy { it.minuteOfDay }

                    LuxuryCard(
                        borderColor = if (lowStock || expSoon) AmberRefill.copy(alpha = 0.7f) else ObsidianOutline,
                        onClick = { onOpenDetails(details) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPillChip(
                                    text = if (item.kind == ItemKind.MEDICATION) "MEDICAMENTO" else "TAREFA",
                                    textColor = ChampagneGold,
                                    containerColor = MutedGoldTint
                                )
                                if (!item.isActive) {
                                    Spacer(Modifier.width(6.dp))
                                    StatusPillChip("PAUSADO", WarmSilverText, ObsidianCardElevated)
                                }
                            }
                            if (lowStock) {
                                StatusPillChip("ESTOQUE BAIXO", AmberRefill, AmberContainer)
                            } else if (expSoon) {
                                StatusPillChip("VENCE / TERMINA EM BREVE", AmberRefill, AmberContainer)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )

                        if (item.intakeInstructions.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.intakeInstructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // Resumo de múltiplos horários/doses
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            slots.forEach { slot ->
                                Surface(
                                    color = ObsidianCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.7.dp, ObsidianOutline)
                                ) {
                                    Text(
                                        text = "${DateTimeUtils.formatMinuteOfDay(slot.minuteOfDay)} · ${DateTimeUtils.formatDosage(slot.dosageAmount)} ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Indicador de duração
                        val durLabel = if (item.scheduleType == ScheduleType.ONE_TIME) {
                            "Evento único em ${DateTimeUtils.formatEpochDay(item.startDateEpochDay, "d 'de' MMM 'de' yyyy")}"
                        } else {
                            val baseDur = when (item.durationType) {
                                DurationType.ONGOING -> "Contínuo"
                                DurationType.FOR_X_DAYS -> {
                                    if (item.startDateEpochDay > today) {
                                        "Por ${item.durationDays ?: 1} dia(s)"
                                    } else {
                                        val elapsed = (today - item.startDateEpochDay + 1).coerceAtLeast(1)
                                        "Dia $elapsed de ${item.durationDays ?: 1}"
                                    }
                                }
                                DurationType.UNTIL_DATE -> "Até ${endDay?.let { DateTimeUtils.formatEpochDay(it, "d 'de' MMM") } ?: "—"}"
                            }
                            if (item.startDateEpochDay > today) {
                                "Inicia em ${DateTimeUtils.formatEpochDay(item.startDateEpochDay, "d 'de' MMM")} · $baseDur"
                            } else {
                                baseDur
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (item.scheduleType == ScheduleType.ONE_TIME) {
                                "$durLabel • Toque para detalhes e edição"
                            } else {
                                "Duração: $durLabel • Toque para histórico e edição"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText
                        )

                        // Barra de Estoque
                        if (item.kind == ItemKind.MEDICATION && item.trackStock) {
                            Spacer(Modifier.height(12.dp))
                            val denom = (item.refillThreshold * 4.0).coerceAtLeast(item.stockCount).coerceAtLeast(1.0)
                            val stockFraction = if (denom.isFinite() && item.stockCount.isFinite()) {
                                (item.stockCount / denom).toFloat().coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { stockFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = if (lowStock) AmberRefill else ImperialGold,
                                trackColor = ObsidianOutlineSubtle
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Estoque: ${DateTimeUtils.formatDosage(item.stockCount)} ${item.unit} (alerta ≤ ${DateTimeUtils.formatDosage(item.refillThreshold)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lowStock) AmberRefill else WarmSilverText
                                )
                                OutlinedButton(
                                    onClick = { onQuickRestock(item.id, 30.0) },
                                    border = BorderStroke(0.8.dp, ImperialGold.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+30", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Seção de Histórico Recente de Alterações de Dosagem
            if (dosageChanges.isNotEmpty()) {
                item(key = "meds_history_header") {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Histórico Recente de Dosagens",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold
                        )
                    }
                }
                items(dosageChanges.take(8), key = { "chg_${it.id}" }) { ch ->
                    LuxuryCard(containerColor = ObsidianCardElevated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ch.itemNameSnapshot,
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryText
                            )
                            StatusPillChip(
                                text = DateTimeUtils.translateChangeDirection(ch.changeDirection),
                                textColor = ChampagneGold,
                                containerColor = MutedGoldTint
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (ch.previousSummary == "—") ch.newSummary else "${ch.previousSummary}  →  ${ch.newSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilverText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${DateTimeUtils.formatMillis(ch.changedAtMillis)} · ${ch.reason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedAshText
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { onAddNew(ItemKind.MEDICATION) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("meds_fab_add"),
            containerColor = ImperialGold,
            contentColor = PureBlack
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Adicionar medicamento")
        }
    }
}
