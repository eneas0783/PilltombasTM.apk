package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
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
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedDetailSheet(
    details: MedTaskWithDetails,
    contextEpochDay: Long = DateTimeUtils.todayEpochDay(),
    isLowStock: Boolean,
    isExpiringSoon: Boolean,
    effectiveEndDay: Long?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRestock: (Double) -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onRemoveOccurrenceOnContextDay: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val item = details.item
    val slots = details.slots.sortedBy { it.minuteOfDay }
    val changes = details.dosageChanges.sortedByDescending { it.changedAtMillis }

    var showRestockDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var restockAmountText by remember { mutableStateOf("30") }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusPillChip(
                        text = if (item.kind == ItemKind.MEDICATION) "MEDICAMENTO" else "TAREFA PERSONALIZADA",
                        textColor = ChampagneGold,
                        containerColor = MutedGoldTint
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
                    )
                    if (item.intakeInstructions.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.intakeInstructions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChampagneGold
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = WarmSilverText)
                }
            }

            // Barra de ações
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = PureBlack
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Editar e Dose", fontWeight = FontWeight.Bold)
                }

                if (item.kind == ItemKind.MEDICATION && item.trackStock) {
                    OutlinedButton(
                        onClick = { showRestockDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_restock_button"),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Repor")
                    }
                }
            }

            // Resumo de Esquema e Duração
            LuxuryCard(containerColor = ObsidianCardElevated) {
                Text(
                    text = "Esquema e Duração",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(8.dp))
                val freqDesc = when (item.scheduleType) {
                    ScheduleType.ONE_TIME -> "Evento único em ${DateTimeUtils.formatEpochDay(item.startDateEpochDay, "d 'de' MMM 'de' yyyy")}"
                    ScheduleType.DAILY -> if (slots.size > 1) "Todo dia (${slots.size} vezes por dia)" else "Todo dia"
                    ScheduleType.SPECIFIC_DAYS -> {
                        val days = (0..6).filter { (item.daysOfWeekMask and (1 shl it)) != 0 }
                            .joinToString(", ") { DateTimeUtils.dayShortName(it) }
                        "Dias da semana: $days"
                    }
                    ScheduleType.INTERVAL_DAYS -> "A cada ${item.intervalValue} dia(s)"
                    ScheduleType.INTERVAL_HOURS -> "A cada ${item.intervalValue} hora(s)"
                }
                Text(text = freqDesc, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                Spacer(Modifier.height(4.dp))
                val startFormatted = DateTimeUtils.formatEpochDay(item.startDateEpochDay, "d 'de' MMM 'de' yyyy")
                val durationDesc = if (item.scheduleType == ScheduleType.ONE_TIME) {
                    "Somente na data selecionada"
                } else {
                    when (item.durationType) {
                        DurationType.ONGOING -> "Início: $startFormatted • Duração: Contínuo"
                        DurationType.FOR_X_DAYS -> "Início: $startFormatted • ${item.durationDays ?: 1} dias (até ${effectiveEndDay?.let { DateTimeUtils.formatEpochDay(it, "d 'de' MMM 'de' yyyy") } ?: "—"})"
                        DurationType.UNTIL_DATE -> "Início: $startFormatted • Até ${effectiveEndDay?.let { DateTimeUtils.formatEpochDay(it, "d 'de' MMM 'de' yyyy") } ?: "—"}"
                    }
                }
                Text(text = durationDesc, style = MaterialTheme.typography.bodySmall, color = WarmSilverText)

                Spacer(Modifier.height(10.dp))
                slots.forEach { slot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = DateTimeUtils.formatMinuteOfDay(slot.minuteOfDay),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                        Text(
                            text = "${DateTimeUtils.formatDosage(slot.dosageAmount)} ${item.unit}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryText
                        )
                    }
                }
            }

            // Nível de Estoque
            if (item.kind == ItemKind.MEDICATION && item.trackStock) {
                LuxuryCard(
                    containerColor = ObsidianCardElevated,
                    borderColor = if (isLowStock || isExpiringSoon) AmberRefill.copy(alpha = 0.7f) else ObsidianOutline
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estoque e Reposição", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        if (isLowStock) {
                            StatusPillChip("ESTOQUE BAIXO", AmberRefill, AmberContainer)
                        } else if (isExpiringSoon) {
                            StatusPillChip("VENCENDO / FIM", AmberRefill, AmberContainer)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val denom = (item.refillThreshold * 4.0).coerceAtLeast(item.stockCount).coerceAtLeast(1.0)
                    LinearProgressIndicator(
                        progress = { (item.stockCount / denom).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (isLowStock) AmberRefill else ImperialGold,
                        trackColor = ObsidianOutlineSubtle
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Restam ${DateTimeUtils.formatDosage(item.stockCount)} ${item.unit} • Alerta de reposição em ≤ ${DateTimeUtils.formatDosage(item.refillThreshold)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    item.expiryDateEpochDay?.let { exp ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Validade: ${DateTimeUtils.formatEpochDay(exp, "d 'de' MMM 'de' yyyy")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isExpiringSoon) AmberRefill else MutedAshText
                        )
                    }
                }
            }

            // Histórico de Alterações de Dosagem
            LuxuryCard(containerColor = ObsidianCardElevated) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Histórico de Alterações de Dose", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                }
                Spacer(Modifier.height(10.dp))
                if (changes.isEmpty()) {
                    Text(
                        text = "Nenhuma modificação de dosagem registrada ainda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedAshText
                    )
                } else {
                    changes.forEachIndexed { idx, ch ->
                        val (badgeColor, badgeBg) = when (ch.changeDirection) {
                            "INCREASED" -> AmberRefill to AmberContainer
                            "DECREASED" -> EmeraldTaken to EmeraldContainer
                            else -> ChampagneGold to MutedGoldTint
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPillChip(DateTimeUtils.translateChangeDirection(ch.changeDirection), badgeColor, badgeBg)
                                Text(
                                    text = DateTimeUtils.formatMillis(ch.changedAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedAshText
                                )
                            }
                            if (ch.previousSummary != "—") {
                                Text(
                                    text = "De: ${ch.previousSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSilverText
                                )
                            }
                            Text(
                                text = "Para: ${ch.newSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                fontWeight = FontWeight.Medium
                            )
                            if (ch.reason.isNotBlank()) {
                                Text(
                                    text = ch.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (idx < changes.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = ObsidianOutlineSubtle
                            )
                        }
                    }
                }
            }

            // Rodapé Pausar / Excluir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { onToggleActive(!item.isActive) }) {
                    Text(
                        text = if (item.isActive) "Pausar Esquema" else "Retomar Esquema",
                        color = ChampagneGold
                    )
                }
                TextButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CrimsonSkip, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excluir", color = CrimsonSkip)
                }
            }
        }
    }

    if (showRestockDialog) {
        AlertDialog(
            onDismissRequest = { showRestockDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Adicionar Reposição", color = ChampagneGold) },
            text = {
                OutlinedTextField(
                    value = restockAmountText,
                    onValueChange = { restockAmountText = it },
                    label = { Text("Quantidade adicionada (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = goldFieldColors()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = restockAmountText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    if (amt > 0.0) onRestock(amt)
                    showRestockDialog = false
                }) {
                    Text("Adicionar Estoque", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestockDialog = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        val isRecurring = item.scheduleType != ScheduleType.ONE_TIME
        val contextDateLabel = DateTimeUtils.formatEpochDay(contextEpochDay, "d 'de' MMMM 'de' yyyy")
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianCard,
            title = { Text("Remover ${item.name}?", color = CrimsonSkip) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isRecurring) {
                            "Deseja remover apenas a ocorrência de $contextDateLabel ou excluir todas as recorrências deste item?"
                        } else {
                            "Deseja remover este evento único e seus registros do dispositivo?"
                        },
                        color = WarmSilverText
                    )
                    if (isRecurring) {
                        OutlinedButton(
                            onClick = {
                                showDeleteConfirm = false
                                onRemoveOccurrenceOnContextDay()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_remove_only_date_button"),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Remover apenas desta data", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_remove_all_button"),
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
                        showDeleteConfirm = false
                        onDelete()
                    }) {
                        Text("Remover", color = CrimsonSkip, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        )
    }
}
