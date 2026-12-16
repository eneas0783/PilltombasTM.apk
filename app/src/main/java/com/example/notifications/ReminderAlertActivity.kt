package com.example.notifications

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppDatabase
import com.example.data.local.DoseStatus
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.PilltombasRepository
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonSkip
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PilltombasTheme
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlertActivity : ComponentActivity() {

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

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
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        ContextCompat.registerReceiver(
            this,
            dismissReceiver,
            IntentFilter(ReminderConstants.ACTION_DISMISS_ALERT_ACTIVITY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val itemId = intent.getLongExtra(ReminderConstants.EXTRA_ITEM_ID, -1L)
        val slotId = intent.getLongExtra(ReminderConstants.EXTRA_SLOT_ID, 0L)
        val epochDay = intent.getLongExtra(ReminderConstants.EXTRA_EPOCH_DAY, DateTimeUtils.todayEpochDay())
        val minuteOfDay = intent.getIntExtra(ReminderConstants.EXTRA_MINUTE_OF_DAY, DateTimeUtils.currentMinuteOfDay())
        val dosageAmount = intent.getDoubleExtra(ReminderConstants.EXTRA_DOSAGE_AMOUNT, 1.0)
        val itemName = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_NAME) ?: "Dose Agendada"
        val unit = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_UNIT) ?: "comprimidos"
        val isMedication = intent.getBooleanExtra(ReminderConstants.EXTRA_IS_MEDICATION, true)
        val instructions = intent.getStringExtra(ReminderConstants.EXTRA_INSTRUCTIONS) ?: ""
        val repeatCount = intent.getIntExtra(ReminderConstants.EXTRA_REPEAT_COUNT, 0)

        setContent {
            PilltombasTheme {
                var showSnoozeDialog by remember { mutableStateOf(false) }
                val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse_scale"
                )

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PureBlack
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(MutedGoldTint, PureBlack)
                                )
                            )
                            .safeDrawingPadding()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                color = MutedGoldTint,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Alarme ativo",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (repeatCount > 0) {
                                            "LEMBRETE #${repeatCount + 1} • REPETIÇÃO DE 5 MIN"
                                        } else {
                                            "AGENDADO AGORA • ALERTA PERSISTENTE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .scale(pulseScale)
                                    .background(MutedGoldTint, CircleShape)
                                    .border(1.5.dp, ImperialGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMedication) Icons.Filled.Medication else Icons.Filled.TaskAlt,
                                    contentDescription = itemName,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(44.dp)
                                )
                            }

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = DateTimeUtils.formatMinuteOfDay(minuteOfDay),
                                style = MaterialTheme.typography.labelMedium,
                                color = ImperialGold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = itemName,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isMedication) {
                                    "${DateTimeUtils.formatDosage(dosageAmount)} $unit"
                                } else {
                                    "Tarefa Diária de Saúde"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = ChampagneGold
                            )

                            if (instructions.isNotBlank()) {
                                Spacer(Modifier.height(16.dp))
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, ObsidianOutline)
                                ) {
                                    Text(
                                        text = instructions,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = WarmSilverText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    handleDose(itemId, slotId, epochDay, minuteOfDay, dosageAmount, DoseStatus.TAKEN)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("lockscreen_taken_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialGold,
                                    contentColor = PureBlack
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "MARCAR COMO CONCLUÍDO",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        handleDose(itemId, slotId, epochDay, minuteOfDay, dosageAmount, DoseStatus.SKIPPED)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("lockscreen_skip_button"),
                                    border = BorderStroke(1.dp, CrimsonSkip.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonSkip)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PULAR")
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (itemId > 0L) {
                                            ReminderScheduler.cancelDoseAlarmOnly(
                                                this@ReminderAlertActivity,
                                                itemId,
                                                slotId,
                                                epochDay,
                                                minuteOfDay
                                            )
                                        }
                                        showSnoozeDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("lockscreen_snooze_button"),
                                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                                ) {
                                    Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ADIAR")
                                }
                            }
                        }
                    }

                    if (showSnoozeDialog) {
                        val doseSummary = if (isMedication) {
                            "${DateTimeUtils.formatDosage(dosageAmount)} $unit"
                        } else {
                            "Tarefa Diária"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(PureBlack.copy(alpha = 0.78f))
                                .safeDrawingPadding()
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            SnoozePickerPanel(
                                itemName = itemName,
                                doseSummary = doseSummary,
                                onSelectPresetMinutes = { minutes ->
                                    val triggerAt = System.currentTimeMillis() + minutes * 60_000L
                                    if (itemId > 0L) {
                                        ReminderScheduler.snoozeDoseAlarmUntil(
                                            context = applicationContext,
                                            triggerAtMillis = triggerAt,
                                            itemId = itemId,
                                            slotId = slotId,
                                            epochDay = epochDay,
                                            minuteOfDay = minuteOfDay,
                                            dosageAmount = dosageAmount
                                        )
                                    }
                                    val formatted = DateTimeUtils.formatMillis(triggerAt, "HH:mm")
                                    Toast.makeText(
                                        this@ReminderAlertActivity,
                                        "Lembrete adiado para $formatted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    showSnoozeDialog = false
                                    finish()
                                },
                                onPickSpecificClockTime = {
                                    showNative24HourTimePicker(this@ReminderAlertActivity) { hour, minute ->
                                        val triggerAt = ReminderScheduler.computeNextTriggerMillisForClockTime(hour, minute)
                                        if (itemId > 0L) {
                                            ReminderScheduler.snoozeDoseAlarmUntil(
                                                context = applicationContext,
                                                triggerAtMillis = triggerAt,
                                                itemId = itemId,
                                                slotId = slotId,
                                                epochDay = epochDay,
                                                minuteOfDay = minuteOfDay,
                                                dosageAmount = dosageAmount
                                            )
                                        }
                                        val formatted = DateTimeUtils.formatMillis(triggerAt, "HH:mm")
                                        Toast.makeText(
                                            this@ReminderAlertActivity,
                                            "Lembrete adiado para $formatted",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        showSnoozeDialog = false
                                        finish()
                                    }
                                },
                                onDismiss = { showSnoozeDialog = false }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(dismissReceiver) }
        super.onDestroy()
    }

    private fun handleDose(
        itemId: Long,
        slotId: Long,
        epochDay: Long,
        minuteOfDay: Int,
        dosageAmount: Double,
        status: DoseStatus
    ) {
        if (itemId > 0L) {
            CoroutineScope(Dispatchers.IO).launch {
                val repo = PilltombasRepository(AppDatabase.getInstance(applicationContext))
                val lowStock = repo.recordDoseAction(
                    itemId = itemId,
                    slotId = slotId,
                    scheduledDateEpochDay = epochDay,
                    scheduledMinuteOfDay = minuteOfDay,
                    dosageAmount = dosageAmount,
                    status = status,
                    note = "Respondido pelo alarme na tela de bloqueio"
                )
                if (status == DoseStatus.TAKEN) {
                    ReminderScheduler.cancelDoseAlarmAndNotification(
                        applicationContext, itemId, slotId, epochDay, minuteOfDay
                    )
                } else if (!ReminderScheduler.hasPendingDoseAlarm(
                        applicationContext, itemId, slotId, epochDay, minuteOfDay
                    )
                ) {
                    val repeatInterval = UserPreferencesRepository(applicationContext)
                        .getPreferencesOnce()
                        .repeatIntervalMinutes
                        .takeIf { it > 0 } ?: 5
                    ReminderScheduler.scheduleRepeatInMinutes(
                        context = applicationContext,
                        repeatMinutes = repeatInterval,
                        itemId = itemId,
                        slotId = slotId,
                        epochDay = epochDay,
                        minuteOfDay = minuteOfDay,
                        dosageAmount = dosageAmount,
                        nextRepeatCount = 1
                    )
                }
                if (lowStock != null) {
                    ReminderNotificationHelper.showRefillAlertNotification(applicationContext, lowStock)
                }
            }
        }
        finish()
    }
}
