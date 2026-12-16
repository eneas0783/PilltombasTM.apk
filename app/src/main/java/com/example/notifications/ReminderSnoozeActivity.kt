package com.example.notifications

import android.app.KeyguardManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PilltombasTheme
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.Locale

class ReminderSnoozeActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val ptBr = Locale("pt", "BR")
        Locale.setDefault(ptBr)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(ptBr)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Locale.setDefault(Locale("pt", "BR"))
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val itemId = intent.getLongExtra(ReminderConstants.EXTRA_ITEM_ID, -1L)
        val slotId = intent.getLongExtra(ReminderConstants.EXTRA_SLOT_ID, 0L)
        val epochDay = intent.getLongExtra(ReminderConstants.EXTRA_EPOCH_DAY, DateTimeUtils.todayEpochDay())
        val minuteOfDay = intent.getIntExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, DateTimeUtils.currentMinuteOfDay())
        val dosageAmount = intent.getDoubleExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, 1.0)
        val itemName = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_NAME) ?: "Lembrete"
        val unit = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_UNIT) ?: "comprimidos"
        val isMedication = intent.getBooleanExtra(ReminderConstants.EXTRA_IS_MEDICATION, true)

        if (itemId > 0L) {
            ReminderScheduler.cancelDoseAlarmOnly(this, itemId, slotId, epochDay, minuteOfDay)
        }

        val doseSummary = if (isMedication) {
            "${DateTimeUtils.formatDosage(dosageAmount)} $unit"
        } else {
            "Tarefa Diária"
        }

        setContent {
            PilltombasTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureBlack.copy(alpha = 0.72f))
                        .safeDrawingPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SnoozePickerPanel(
                        itemName = itemName,
                        doseSummary = doseSummary,
                        onSelectPresetMinutes = { minutes ->
                            val triggerAt = System.currentTimeMillis() + minutes * 60_000L
                            applySnoozeAndFinish(
                                triggerAtMillis = triggerAt,
                                itemId = itemId,
                                slotId = slotId,
                                epochDay = epochDay,
                                minuteOfDay = minuteOfDay,
                                dosageAmount = dosageAmount
                            )
                        },
                        onPickSpecificClockTime = {
                            showNative24HourTimePicker(this@ReminderSnoozeActivity) { hour, minute ->
                                val triggerAt = ReminderScheduler.computeNextTriggerMillisForClockTime(hour, minute)
                                applySnoozeAndFinish(
                                    triggerAtMillis = triggerAt,
                                    itemId = itemId,
                                    slotId = slotId,
                                    epochDay = epochDay,
                                    minuteOfDay = minuteOfDay,
                                    dosageAmount = dosageAmount
                                )
                            }
                        },
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    private fun applySnoozeAndFinish(
        triggerAtMillis: Long,
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double
    ) {
        if (itemId > 0L) {
            ReminderScheduler.snoozeDoseAlarmUntil(
                context = applicationContext,
                triggerAtMillis = triggerAtMillis,
                itemId = itemId,
                slotId = slotId,
                epochDay = epochDay,
                minuteOfDay = minuteOfDay,
                dosageAmount = dosageAmount
            )
            applicationContext.sendBroadcast(
                Intent(ReminderConstants.ACTION_DISMISS_ALERT_ACTIVITY).setPackage(packageName)
            )
        }
        val formattedTime = DateTimeUtils.formatMillis(triggerAtMillis, "HH:mm")
        Toast.makeText(this, "Lembrete adiado para $formattedTime", Toast.LENGTH_SHORT).show()
        finish()
    }
}

fun showNative24HourTimePicker(
    context: Context,
    onTimeChosen: (hourOfDay: Int, minute: Int) -> Unit
) {
    val defaultCal = Calendar.getInstance().apply {
        add(Calendar.MINUTE, 10)
    }
    val initialHour = defaultCal.get(Calendar.HOUR_OF_DAY)
    val initialMinute = defaultCal.get(Calendar.MINUTE)

    val dialog = TimePickerDialog(
        context,
        R.style.Theme_Pilltombas_TimePickerDialog,
        { _, selectedHour, selectedMinute ->
            onTimeChosen(selectedHour, selectedMinute)
        },
        initialHour,
        initialMinute,
        true
    )
    dialog.setTitle("Escolher hora específica")
    dialog.setButton(DialogInterface.BUTTON_NEGATIVE, "Cancelar") { d, _ -> d.dismiss() }
    dialog.show()
}

@Composable
fun SnoozePickerPanel(
    itemName: String,
    doseSummary: String,
    onSelectPresetMinutes: (Int) -> Unit,
    onPickSpecificClockTime: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .testTag("snooze_picker_dialog"),
        color = ObsidianCardElevated,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, ImperialGold.copy(alpha = 0.7f)),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MutedGoldTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Snooze,
                        contentDescription = "Adiar lembrete",
                        tint = ChampagneGold,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Adiar Lembrete",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$itemName · $doseSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "O alarme de repetição a cada 5 min foi pausado. Escolha quando deseja ser notificado novamente:",
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSilverText
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SnoozePresetButton(
                        label = "10 minutos",
                        tag = "snooze_10_min_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPresetMinutes(10) }
                    )
                    SnoozePresetButton(
                        label = "15 minutos",
                        tag = "snooze_15_min_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPresetMinutes(15) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SnoozePresetButton(
                        label = "30 minutos",
                        tag = "snooze_30_min_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPresetMinutes(30) }
                    )
                    SnoozePresetButton(
                        label = "1 hora",
                        tag = "snooze_1_hour_button",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectPresetMinutes(60) }
                    )
                }
            }

            Button(
                onClick = onPickSpecificClockTime,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("snooze_specific_hour_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Escolher hora específica", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp).testTag("snooze_cancel_button")
                ) {
                    Text("Cancelar", color = WarmSilverText)
                }
            }
        }
    }
}

@Composable
private fun SnoozePresetButton(
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag(tag),
        border = BorderStroke(1.dp, ObsidianOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PureBlack.copy(alpha = 0.65f),
            contentColor = ChampagneGold
        ),
        contentPadding = PaddingValues(horizontal = 10.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
