package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
                    text = "Settings & Backup",
                    style = MaterialTheme.typography.displaySmall,
                    color = ChampagneGold
                )
                Text(
                    text = "Local JSON data backup & lock-screen 5-minute alarm engine",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSilverText
                )
            }

            // Local-Only Privacy Banner
            item {
                LuxuryCard(borderColor = EmeraldTaken.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Local storage only",
                            tint = EmeraldTaken,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Local Device Storage Only",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldTaken
                            )
                            Text(
                                text = "All medications, dosage histories, tasks, and diary entries stay strictly on your phone without cloud accounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                    }
                }
            }

            // Export / Import JSON Backup
            item {
                LuxuryCard {
                    Text(
                        text = "JSON Backup & Restore",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Export your entire Pilltombas database to a portable JSON file or restore from a previous backup anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    preferences.lastBackupAtMillis?.let { ts ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Last backup: ${DateTimeUtils.formatMillis(ts, "MMM d, yyyy h:mm a")}",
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
                            Text("Export Backup", fontWeight = FontWeight.Bold)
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
                            Text("Import Backup")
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

            // Persistent Lock-Screen Notifications & 5-Min Alarm Settings
            item {
                LuxuryCard {
                    Text(
                        text = "Lock-Screen Alarms & Repeat",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(10.dp))

                    // Permission diagnostics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Permission", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                            Text(
                                text = if (notificationsGranted) "Granted — alerts can appear on lock screen" else "Required for high-priority dose alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                        if (notificationsGranted) {
                            StatusPillChip("ACTIVE", EmeraldTaken, EmeraldContainer)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            TextButton(onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Grant", color = ImperialGold, fontWeight = FontWeight.Bold)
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
                                Text("Exact Alarm Timing", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                                Text(
                                    text = if (exactAlarmsAllowed) "Exact 5-minute triggers enabled" else "Allow exact alarms for precise 5-min repeats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSilverText
                                )
                            }
                            if (exactAlarmsAllowed) {
                                StatusPillChip("EXACT", EmeraldTaken, EmeraldContainer)
                            } else {
                                TextButton(onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    )
                                }) {
                                    Text("Allow", color = AmberRefill, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    SettingSwitchRow(
                        title = "Persistent Lock-Screen Alert",
                        subtitle = "Stays pinned on lock screen until Taken or Skipped",
                        checked = preferences.persistentLockScreenEnabled,
                        onCheckedChange = onSetPersistentLockScreen
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    SettingSwitchRow(
                        title = "Full-Screen Lock Overlay",
                        subtitle = "Wake screen with gold Taken / Skip alarm view",
                        checked = preferences.fullScreenAlarmEnabled,
                        onCheckedChange = onSetFullScreenAlarm
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianOutlineSubtle)

                    Text(
                        text = "Unhandled Alert Repeat Interval",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText
                    )
                    Text(
                        text = "Re-triggers alarm automatically until you tap Taken or Skip",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5 to "5 min (Default)", 3 to "3 min", 10 to "10 min", 15 to "15 min", 0 to "Off").forEach { (mins, lbl) ->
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
                        title = "Alarm Sound",
                        subtitle = "Play alarm tone when dose alerts trigger",
                        checked = preferences.soundEnabled,
                        onCheckedChange = onSetSound
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "Haptic Vibration",
                        subtitle = "Vibrate on initial and repeating alerts",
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
                        Text("Send Test Lock-Screen Alert")
                    }
                }
            }

            // Health Diary Units
            item {
                LuxuryCard {
                    Text(
                        text = "Health Diary Measurement Units",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Weight Unit", style = MaterialTheme.typography.titleSmall, color = IvoryText)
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
                        Text("Blood Sugar Unit", style = MaterialTheme.typography.titleSmall, color = IvoryText)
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
            title = { Text("Restore Backup?", color = ChampagneGold) },
            text = {
                Text(
                    text = "Backup from ${DateTimeUtils.formatMillis(pendingRestore.exportedAtMillis, "MMM d, yyyy h:mm a")} contains:\n" +
                        "• ${pendingRestore.items.size} medication(s)/task(s)\n" +
                        "• ${pendingRestore.doseEvents.size} dose log(s)\n" +
                        "• ${pendingRestore.dosageChanges.size} dosage change record(s)\n" +
                        "• ${pendingRestore.healthLogs.size} health diary entry(ies)\n\n" +
                        "Restoring replaces current local device records.",
                    color = IvoryText
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmRestore) {
                    Text("Restore Now", color = ImperialGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestore) {
                    Text("Cancel", color = WarmSilverText)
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
