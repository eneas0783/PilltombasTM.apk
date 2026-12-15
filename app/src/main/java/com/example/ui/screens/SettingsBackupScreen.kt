package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppPreferences
import com.example.data.local.PilltombasBackupPayload
import com.example.notifications.ReminderScheduler
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.goldChipBorder
import com.example.ui.components.goldChipColors
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTaken
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupScreen(
    preferences: AppPreferences,
    backupMessage: String?,
    pendingRestore: PilltombasBackupPayload?,
    onClearBackupMessage: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onSelectImportUri: (android.net.Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    onSetPersistentLockScreen: (Boolean) -> Unit,
    onSetRepeatInterval: (Int) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetFullScreenAlarm: (Boolean) -> Unit,
    onSetUsePounds: (Boolean) -> Unit,
    onSetUseMmolL: (Boolean) -> Unit,
    onTestAlert: () -> Unit
) {
    val context = LocalContext.current

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSelectImportUri(uri)
    }

    val exactAlarmsAllowed = ReminderScheduler.canScheduleExactAlarms(context)
    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var ignoringBatteryOptimizations by remember {
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Configurações e Backup",
                    style = MaterialTheme.typography.displaySmall,
                    color = ChampagneGold
                )
                Text(
                    text = "Backup local em JSON e motor de alarmes de 5 min na tela de bloqueio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSilverText
                )
            }

            // Aviso de Privacidade 100% Local
            item {
                LuxuryCard(borderColor = EmeraldTaken.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Somente armazenamento local",
                            tint = EmeraldTaken,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Armazenamento 100% Local",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldTaken
                            )
                            Text(
                                text = "Todos os medicamentos, históricos de doses, tarefas e registros do diário permanecem apenas no seu aparelho, sem contas na nuvem.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                    }
                }
            }

            // Exportar / Importar Backup JSON
            item {
                LuxuryCard {
                    Text(
                        text = "Backup e Restauração (JSON)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Exporte todo o seu banco de dados local para um arquivo JSON portátil ou restaure de um backup anterior quando quiser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    preferences.lastBackupAtMillis?.let { ts ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Último backup: ${DateTimeUtils.formatMillis(ts, "d 'de' MMM 'de' yyyy, HH:mm")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val stamp = DateTimeUtils.formatMillis(System.currentTimeMillis(), "yyyyMMdd_HHmm")
                                exportLauncher.launch("pilltombas_backup_$stamp.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_backup_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialGold,
                                contentColor = PureBlack
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar Backup", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("import_backup_button"),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Importar Backup")
                        }
                    }

                    if (backupMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        LuxuryCard(containerColor = ObsidianCardElevated) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = backupMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearBackupMessage) {
                                    Text("OK", color = ImperialGold)
                                }
                            }
                        }
                    }
                }
            }

            // Notificações Persistentes na Tela de Bloqueio e Alarme a cada 5 Min
            item {
                LuxuryCard {
                    Text(
                        text = "Alarmes na Tela de Bloqueio e Repetição",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(10.dp))

                    // Diagnóstico de permissões
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Permissão de Notificações", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                            Text(
                                text = if (notificationsGranted) "Concedida — alertas podem aparecer na tela de bloqueio" else "Necessária para alertas prioritários de doses",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                        if (notificationsGranted) {
                            StatusPillChip("ATIVO", EmeraldTaken, EmeraldContainer)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            TextButton(onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Permitir", color = ImperialGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Alarmes com Horário Exato", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                                Text(
                                    text = if (exactAlarmsAllowed) "Disparos exatos a cada 5 minutos ativados" else "Permita alarmes exatos para repetições precisas de 5 min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSilverText
                                )
                            }
                            if (exactAlarmsAllowed) {
                                StatusPillChip("EXATO", EmeraldTaken, EmeraldContainer)
                            } else {
                                TextButton(onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    )
                                }) {
                                    Text("Permitir", color = AmberRefill, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Otimização de Bateria em Segundo Plano", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                            Text(
                                text = if (ignoringBatteryOptimizations) {
                                    "Sem restrições — alarmes disparam mesmo com o app fechado"
                                } else {
                                    "Desative a otimização de bateria para garantir alarmes com o app fechado"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                        if (ignoringBatteryOptimizations) {
                            StatusPillChip("LIBERADO", EmeraldTaken, EmeraldContainer)
                        } else {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        )
                                    }
                                    ignoringBatteryOptimizations = powerManager.isIgnoringBatteryOptimizations(context.packageName)
                                },
                                border = BorderStroke(1.dp, AmberRefill.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberRefill),
                                modifier = Modifier.testTag("battery_optimization_button")
                            ) {
                                Text("Verificar")
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    SettingSwitchRow(
                        title = "Alerta Persistente na Tela de Bloqueio",
                        subtitle = "Permanece fixado na tela de bloqueio até você marcar Concluído",
                        checked = preferences.persistentLockScreenEnabled,
                        onCheckedChange = onSetPersistentLockScreen
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    SettingSwitchRow(
                        title = "Sobreposição em Tela Cheia",
                        subtitle = "Acorda a tela com o alarme dourado para marcar Concluído ou Pular",
                        checked = preferences.fullScreenAlarmEnabled,
                        onCheckedChange = onSetFullScreenAlarm
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    Text(
                        text = "Intervalo de Repetição sem Resposta",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText
                    )
                    Text(
                        text = "Reativa o alarme automaticamente a cada 5 min até você marcar como Concluído",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5 to "5 min (Padrão)", 3 to "3 min", 10 to "10 min", 15 to "15 min", 0 to "Desativado").forEach { (mins, lbl) ->
                            val sel = preferences.repeatIntervalMinutes == mins
                            FilterChip(
                                selected = sel,
                                onClick = { onSetRepeatInterval(mins) },
                                label = { Text(lbl) },
                                colors = goldChipColors(),
                                border = goldChipBorder(sel)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    SettingSwitchRow(
                        title = "Som do Alarme",
                        subtitle = "Tocar som de alarme quando um lembrete disparar",
                        checked = preferences.soundEnabled,
                        onCheckedChange = onSetSound
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "Vibração",
                        subtitle = "Vibrar nos alertas iniciais e nas repetições",
                        checked = preferences.vibrationEnabled,
                        onCheckedChange = onSetVibration
                    )

                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onTestAlert,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_lockscreen_alert_button"),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar Alerta de Teste na Tela de Bloqueio")
                    }
                }
            }

            // Unidades do Diário de Saúde
            item {
                LuxuryCard {
                    Text(
                        text = "Unidades do Diário de Saúde",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unidade de Peso", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !preferences.usePounds,
                                onClick = { onSetUsePounds(false) },
                                label = { Text("kg") },
                                colors = goldChipColors(),
                                border = goldChipBorder(!preferences.usePounds)
                            )
                            FilterChip(
                                selected = preferences.usePounds,
                                onClick = { onSetUsePounds(true) },
                                label = { Text("lb") },
                                colors = goldChipColors(),
                                border = goldChipBorder(preferences.usePounds)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unidade de Glicemia", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !preferences.useMmolL,
                                onClick = { onSetUseMmolL(false) },
                                label = { Text("mg/dL") },
                                colors = goldChipColors(),
                                border = goldChipBorder(!preferences.useMmolL)
                            )
                            FilterChip(
                                selected = preferences.useMmolL,
                                onClick = { onSetUseMmolL(true) },
                                label = { Text("mmol/L") },
                                colors = goldChipColors(),
                                border = goldChipBorder(preferences.useMmolL)
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onDismissRestore,
            containerColor = ObsidianCardElevated,
            title = { Text("Restaurar Backup?", color = ChampagneGold) },
            text = {
                Text(
                    text = "O backup de ${DateTimeUtils.formatMillis(pendingRestore.exportedAtMillis, "d 'de' MMM 'de' yyyy, HH:mm")} contém:\n" +
                        "• ${pendingRestore.items.size} medicamento(s)/tarefa(s)\n" +
                        "• ${pendingRestore.doseEvents.size} registro(s) de dose\n" +
                        "• ${pendingRestore.dosageChanges.size} alteração(ões) de dosagem\n" +
                        "• ${pendingRestore.healthLogs.size} registro(s) no diário de saúde\n\n" +
                        "Restaurar substituirá os registros locais atuais do dispositivo.",
                    color = IvoryText
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmRestore) {
                    Text("Restaurar Agora", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestore) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WarmSilverText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureBlack,
                checkedTrackColor = ImperialGold,
                uncheckedThumbColor = WarmSilverText,
                uncheckedTrackColor = ObsidianOutlineSubtle
            )
        )
    }
}
