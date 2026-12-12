package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.HealthDiaryEntity
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HealthLogSheet(
    usePounds: Boolean,
    useMmolL: Boolean,
    onDismiss: () -> Unit,
    onSave: (HealthDiaryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var moodScore by remember { mutableIntStateOf(4) }
    val defaultSymptoms = remember {
        mutableStateListOf(
            "Fatigue",
            "Headache",
            "Nausea",
            "Dizziness",
            "Brain Fog",
            "Joint Pain",
            "Insomnia",
            "Anxiety"
        )
    }
    val selectedSymptoms = remember { mutableStateListOf<String>() }
    var customSymptomText by remember { mutableStateOf("") }
    var severity by remember { mutableIntStateOf(2) }

    var systolicText by remember { mutableStateOf("") }
    var diastolicText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var bloodSugarText by remember { mutableStateOf("") }
    var heartRateText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    val moodLabels = listOf(1 to "Rough", 2 to "Low", 3 to "Neutral", 4 to "Good", 5 to "Great")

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
                    text = "Log Health Check-In",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneGold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmSilverText)
                }
            }

            // Mood Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mood", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moodLabels.forEach { (score, label) ->
                        val sel = moodScore == score
                        FilterChip(
                            selected = sel,
                            onClick = { moodScore = score },
                            label = { Text("$score · $label") },
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }
            }

            // Physical Symptoms
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Physical Symptoms", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    defaultSymptoms.forEach { sym ->
                        val sel = sym in selectedSymptoms
                        FilterChip(
                            selected = sel,
                            onClick = {
                                if (sel) selectedSymptoms.remove(sym) else selectedSymptoms.add(sym)
                            },
                            label = { Text(sym) },
                            colors = goldChipColors(),
                            border = goldChipBorder(sel)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customSymptomText,
                        onValueChange = { customSymptomText = it },
                        label = { Text("Add custom symptom") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = goldFieldColors()
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = customSymptomText.trim()
                            if (trimmed.isNotEmpty()) {
                                if (trimmed !in defaultSymptoms) defaultSymptoms.add(trimmed)
                                if (trimmed !in selectedSymptoms) selectedSymptoms.add(trimmed)
                                customSymptomText = ""
                            }
                        },
                        modifier = Modifier.height(54.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add symptom")
                    }
                }

                if (selectedSymptoms.isNotEmpty()) {
                    Text(
                        text = "Symptom Severity: $severity / 5",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilverText
                    )
                    Slider(
                        value = severity.toFloat(),
                        onValueChange = { severity = it.roundToInt().coerceIn(1, 5) },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = ImperialGold
                        )
                    )
                }
            }

            // Vitals Metrics
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Health Metrics (optional)", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = systolicText,
                        onValueChange = { systolicText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Systolic BP") },
                        placeholder = { Text("120") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = goldFieldColors()
                    )
                    OutlinedTextField(
                        value = diastolicText,
                        onValueChange = { diastolicText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Diastolic BP") },
                        placeholder = { Text("80") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = goldFieldColors()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text(if (usePounds) "Weight (lb)" else "Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = goldFieldColors()
                    )
                    OutlinedTextField(
                        value = bloodSugarText,
                        onValueChange = { bloodSugarText = it },
                        label = { Text(if (useMmolL) "Glucose (mmol/L)" else "Glucose (mg/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = goldFieldColors()
                    )
                }

                OutlinedTextField(
                    value = heartRateText,
                    onValueChange = { heartRateText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Heart Rate (bpm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = goldFieldColors()
                )
            }

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Diary Notes") },
                placeholder = { Text("How are you feeling after today's doses?") },
                modifier = Modifier.fillMaxWidth(),
                colors = goldFieldColors()
            )

            Button(
                onClick = {
                    val weightEntered = weightText.toDoubleOrNull()
                    val weightKg = weightEntered?.let { if (usePounds) it / 2.20462 else it }

                    val sugarEntered = bloodSugarText.toDoubleOrNull()
                    val sugarMgDl = sugarEntered?.let { if (useMmolL) it * 18.0 else it }

                    onSave(
                        HealthDiaryEntity(
                            recordedAtMillis = System.currentTimeMillis(),
                            dateEpochDay = DateTimeUtils.todayEpochDay(),
                            moodScore = moodScore,
                            symptomsCsv = selectedSymptoms.joinToString(","),
                            symptomSeverity = if (selectedSymptoms.isEmpty()) 0 else severity,
                            systolicBp = systolicText.toIntOrNull(),
                            diastolicBp = diastolicText.toIntOrNull(),
                            weightKg = weightKg,
                            bloodSugarMgDl = sugarMgDl,
                            heartRateBpm = heartRateText.toIntOrNull(),
                            notes = notesText.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_health_entry_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Health Entry", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}
