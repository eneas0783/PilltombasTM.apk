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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HealthDiaryEntity
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InteractiveTrendChart
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.goldChipBorder
import com.example.ui.components.goldChipColors
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonSkip
import com.example.ui.theme.CyanMetric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTaken
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.VioletMetric
import com.example.ui.theme.WarmSilverText
import com.example.util.DateTimeUtils
import java.util.Locale

private enum class MetricChartTab(val label: String) {
    BP("Blood Pressure"),
    WEIGHT("Weight"),
    SUGAR("Blood Sugar"),
    MOOD("Mood")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthDiaryScreen(
    entries: List<HealthDiaryEntity>,
    usePounds: Boolean,
    useMmolL: Boolean,
    onOpenNewEntry: () -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    var selectedMetric by remember { mutableStateOf(MetricChartTab.BP) }
    var daysRange by remember { mutableIntStateOf(30) }

    val filteredEntries = remember(entries, daysRange) {
        if (daysRange <= 0) {
            entries
        } else {
            val cutoff = DateTimeUtils.todayEpochDay() - (daysRange - 1)
            entries.filter { it.dateEpochDay >= cutoff }
        }
    }
    val chronoEntries = remember(filteredEntries) { filteredEntries.sortedBy { it.recordedAtMillis } }

    val chartPoints = remember(chronoEntries, selectedMetric, usePounds, useMmolL) {
        when (selectedMetric) {
            MetricChartTab.BP -> chronoEntries.filter { it.systolicBp != null && it.diastolicBp != null }.map {
                ChartDataPoint(
                    label = DateTimeUtils.formatMillis(it.recordedAtMillis, "MMM d, h:mm a"),
                    primaryValue = it.systolicBp!!.toFloat(),
                    secondaryValue = it.diastolicBp!!.toFloat(),
                    tooltipText = "${it.systolicBp}/${it.diastolicBp} mmHg"
                )
            }
            MetricChartTab.WEIGHT -> chronoEntries.filter { it.weightKg != null }.map {
                val factor = if (usePounds) 2.20462 else 1.0
                val unit = if (usePounds) "lb" else "kg"
                val v = (it.weightKg!! * factor)
                ChartDataPoint(
                    label = DateTimeUtils.formatMillis(it.recordedAtMillis, "MMM d"),
                    primaryValue = v.toFloat(),
                    tooltipText = String.format(Locale.US, "%.1f %s", v, unit)
                )
            }
            MetricChartTab.SUGAR -> chronoEntries.filter { it.bloodSugarMgDl != null }.map {
                val factor = if (useMmolL) 1.0 / 18.0 else 1.0
                val unit = if (useMmolL) "mmol/L" else "mg/dL"
                val v = (it.bloodSugarMgDl!! * factor)
                ChartDataPoint(
                    label = DateTimeUtils.formatMillis(it.recordedAtMillis, "MMM d, h:mm a"),
                    primaryValue = v.toFloat(),
                    tooltipText = String.format(Locale.US, "%.1f %s", v, unit)
                )
            }
            MetricChartTab.MOOD -> chronoEntries.map {
                ChartDataPoint(
                    label = DateTimeUtils.formatMillis(it.recordedAtMillis, "MMM d"),
                    primaryValue = it.moodScore.toFloat(),
                    tooltipText = "${it.moodScore} / 5"
                )
            }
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Health Diary",
                            style = MaterialTheme.typography.displaySmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = "Mood, physical symptoms & vital trend analytics",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSilverText
                        )
                    }
                    Button(
                        onClick = onOpenNewEntry,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("diary_top_log_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = PureBlack
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+ Check-In", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Range + Metric Switchers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7 to "7D", 30 to "30D", 0 to "All").forEach { (d, lbl) ->
                            val sel = daysRange == d
                            FilterChip(
                                selected = sel,
                                onClick = { daysRange = d },
                                label = { Text(lbl) },
                                colors = goldChipColors(),
                                border = goldChipBorder(sel)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetricChartTab.entries.forEach { tab ->
                            val sel = selectedMetric == tab
                            FilterChip(
                                selected = sel,
                                onClick = { selectedMetric = tab },
                                label = { Text(tab.label) },
                                colors = goldChipColors(),
                                border = goldChipBorder(sel)
                            )
                        }
                    }
                }
            }

            // Interactive Trend Chart
            item {
                val (unitLbl, primCol, secCol, pLeg, sLeg) = when (selectedMetric) {
                    MetricChartTab.BP -> ChartMeta("mmHg", ImperialGold, CyanMetric, "Systolic", "Diastolic")
                    MetricChartTab.WEIGHT -> ChartMeta(if (usePounds) "lb" else "kg", ChampagneGold, null, "Weight", "")
                    MetricChartTab.SUGAR -> ChartMeta(if (useMmolL) "mmol/L" else "mg/dL", VioletMetric, null, "Glucose", "")
                    MetricChartTab.MOOD -> ChartMeta("1 (Rough) – 5 (Great)", EmeraldTaken, null, "Mood", "")
                }

                InteractiveTrendChart(
                    title = "${selectedMetric.label} Trend",
                    unitLabel = unitLbl,
                    points = chartPoints,
                    primaryColor = primCol,
                    secondaryColor = secCol,
                    primaryLegend = pLeg,
                    secondaryLegend = sLeg
                )
            }

            // Logged Entries
            if (filteredEntries.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No Health Entries Logged",
                        subtitle = "Record daily mood, symptoms, blood pressure, weight, and blood sugar to visualize trends and generate doctor reports.",
                        ctaLabel = "+ Log Health Check-In",
                        ctaTestTag = "empty_diary_log_button",
                        onCtaClick = onOpenNewEntry
                    )
                }
            } else {
                item {
                    Text(
                        text = "Diary Logs (${filteredEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                }
                items(filteredEntries, key = { it.id }) { entry ->
                    HealthEntryCard(
                        entry = entry,
                        usePounds = usePounds,
                        useMmolL = useMmolL,
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenNewEntry,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("diary_fab_add"),
            containerColor = ImperialGold,
            contentColor = PureBlack
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Log health check-in")
        }
    }
}

private data class ChartMeta(
    val unitLabel: String,
    val primaryColor: androidx.compose.ui.graphics.Color,
    val secondaryColor: androidx.compose.ui.graphics.Color?,
    val primaryLegend: String,
    val secondaryLegend: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthEntryCard(
    entry: HealthDiaryEntity,
    usePounds: Boolean,
    useMmolL: Boolean,
    onDelete: () -> Unit
) {
    val moodLabel = when (entry.moodScore) {
        1 -> "1/5 Rough"
        2 -> "2/5 Low"
        3 -> "3/5 Neutral"
        4 -> "4/5 Good"
        else -> "5/5 Great"
    }
    val (moodColor, moodBg) = when {
        entry.moodScore >= 4 -> EmeraldTaken to EmeraldContainer
        entry.moodScore == 3 -> ChampagneGold to MutedGoldTint
        else -> AmberRefill to AmberContainer
    }

    LuxuryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = DateTimeUtils.formatMillis(entry.recordedAtMillis, "EEE, MMM d · h:mm a"),
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPillChip(moodLabel, moodColor, moodBg)
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MutedAshText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val symptoms = entry.symptomsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (symptoms.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                symptoms.forEach { sym ->
                    StatusPillChip(
                        text = sym,
                        textColor = AmberRefill,
                        containerColor = AmberContainer
                    )
                }
                if (entry.symptomSeverity > 0) {
                    StatusPillChip(
                        text = "Severity ${entry.symptomSeverity}/5",
                        textColor = WarmSilverText,
                        containerColor = ObsidianCardElevated
                    )
                }
            }
        }

        val metricPills = buildList {
            if (entry.systolicBp != null && entry.diastolicBp != null) {
                add("BP ${entry.systolicBp}/${entry.diastolicBp} mmHg")
            }
            entry.weightKg?.let { kg ->
                val v = if (usePounds) kg * 2.20462 else kg
                val u = if (usePounds) "lb" else "kg"
                add(String.format(Locale.US, "Weight %.1f %s", v, u))
            }
            entry.bloodSugarMgDl?.let { mg ->
                val v = if (useMmolL) mg / 18.0 else mg
                val u = if (useMmolL) "mmol/L" else "mg/dL"
                add(String.format(Locale.US, "Glucose %.1f %s", v, u))
            }
            entry.heartRateBpm?.let { hr ->
                add("HR $hr bpm")
            }
        }

        if (metricPills.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metricPills.forEach { m ->
                    StatusPillChip(
                        text = m,
                        textColor = ChampagneGold,
                        containerColor = MutedGoldTint
                    )
                }
            }
        }

        if (entry.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.notes,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSilverText
            )
        }
    }
}
