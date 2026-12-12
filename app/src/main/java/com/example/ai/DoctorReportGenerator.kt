package com.example.ai

import com.example.data.local.DosageChangeEntity
import com.example.data.local.DoseEventEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthDiaryEntity
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskWithDetails
import com.example.util.DateTimeUtils
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

data class DoctorReportInput(
    val daysWindow: Int,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val items: List<MedTaskWithDetails>,
    val events: List<DoseEventEntity>,
    val dosageChanges: List<DosageChangeEntity>,
    val healthEntries: List<HealthDiaryEntity>,
    val usePounds: Boolean,
    val useMmolL: Boolean
)

data class ReportSection(
    val title: String,
    val bullets: List<String>
)

data class DoctorReportResult(
    val generatedAtMillis: Long,
    val timeframeLabel: String,
    val adherencePercent: Int,
    val totalTaken: Int,
    val totalSkipped: Int,
    val executiveSummary: String,
    val sections: List<ReportSection>,
    val markdownExport: String,
    val isPlaceholderMode: Boolean = true,
    val placeholderNotice: String =
        "Preview Report Mode: Live Gemini AI synthesis requires Firebase AI Logic. " +
            "This structured summary was compiled locally from your recorded adherence, dosage logs, and health diary."
)

interface DoctorReportGenerator {
    suspend fun generateReport(input: DoctorReportInput): DoctorReportResult
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Compiles a clearly labeled sample medical visit report directly from local Room records
 * without making external REST calls or embedding API keys.
 */
class PlaceholderDoctorReportGenerator : DoctorReportGenerator {

    override suspend fun generateReport(input: DoctorReportInput): DoctorReportResult {
        delay(350)

        val meds = input.items.filter { it.item.kind == ItemKind.MEDICATION }
        val tasks = input.items.filter { it.item.kind == ItemKind.TASK }
        val takenEvents = input.events.filter { it.status == DoseStatus.TAKEN }
        val skippedEvents = input.events.filter { it.status == DoseStatus.SKIPPED }
        val totalHandled = takenEvents.size + skippedEvents.size
        val adherencePercent = if (totalHandled > 0) {
            ((takenEvents.size.toDouble() / totalHandled) * 100.0).roundToInt()
        } else {
            0
        }

        val itemMap = input.items.associateBy { it.item.id }

        val adherenceBullets = mutableListOf<String>()
        if (meds.isEmpty() && tasks.isEmpty()) {
            adherenceBullets += "No active medications or daily tasks recorded yet."
        } else {
            for (med in meds) {
                val medEvents = input.events.filter { it.itemId == med.item.id }
                val medTaken = medEvents.count { it.status == DoseStatus.TAKEN }
                val medSkipped = medEvents.count { it.status == DoseStatus.SKIPPED }
                val medTotal = medTaken + medSkipped
                val pct = if (medTotal > 0) "${((medTaken * 100.0) / medTotal).roundToInt()}%" else "No logs"
                val slotsStr = med.slots.sortedBy { it.minuteOfDay }.joinToString(", ") {
                    "${DateTimeUtils.formatDosage(it.dosageAmount)} ${med.item.unit} @ ${DateTimeUtils.formatMinuteOfDay(it.minuteOfDay)}"
                }
                val instr = med.item.intakeInstructions.ifBlank { "No special instructions" }
                adherenceBullets += "${med.item.name}: $pct adherence ($medTaken taken, $medSkipped skipped) • Schedule: $slotsStr • $instr"
            }
            if (tasks.isNotEmpty()) {
                val taskEvents = input.events.filter { ev -> tasks.any { it.item.id == ev.itemId } }
                val taskTaken = taskEvents.count { it.status == DoseStatus.TAKEN }
                val taskSkipped = taskEvents.count { it.status == DoseStatus.SKIPPED }
                adherenceBullets += "Daily Health Tasks (${tasks.size} active): $taskTaken completed, $taskSkipped skipped."
            }
        }

        val skippedBullets = mutableListOf<String>()
        if (skippedEvents.isEmpty()) {
            skippedBullets += "Zero skipped doses recorded during this ${input.daysWindow}-day window."
        } else {
            val grouped = skippedEvents.groupBy { it.itemId }
            grouped.forEach { (itemId, list) ->
                val name = itemMap[itemId]?.item?.name ?: "Item #$itemId"
                val times = list.take(5).joinToString(", ") {
                    "${DateTimeUtils.formatEpochDay(it.scheduledDateEpochDay, "MMM d")} (${DateTimeUtils.formatMinuteOfDay(it.scheduledMinuteOfDay)})"
                }
                skippedBullets += "$name skipped ${list.size}x — e.g. $times"
            }
        }

        val windowStartMillis = DateTimeUtils.epochDayToStartMillis(input.startEpochDay)
        val recentChanges = input.dosageChanges.filter { it.changedAtMillis >= windowStartMillis }
        val changeBullets = if (recentChanges.isEmpty()) {
            listOf("No dosage increases or decreases logged in the past ${input.daysWindow} days.")
        } else {
            recentChanges.take(8).map { ch ->
                "${DateTimeUtils.formatMillis(ch.changedAtMillis, "MMM d")}: ${ch.itemNameSnapshot} [${ch.changeDirection}] — ${ch.previousSummary} -> ${ch.newSummary}" +
                    if (ch.reason.isNotBlank()) " (${ch.reason})" else ""
            }
        }

        val vitalsBullets = mutableListOf<String>()
        if (input.healthEntries.isEmpty()) {
            vitalsBullets += "No Health Diary entries logged in this timeframe."
        } else {
            val avgMood = input.healthEntries.map { it.moodScore }.average()
            vitalsBullets += String.format(
                Locale.US,
                "Check-ins logged: %d • Average mood: %.1f / 5.0",
                input.healthEntries.size,
                avgMood
            )

            val bpEntries = input.healthEntries.filter { it.systolicBp != null && it.diastolicBp != null }
            if (bpEntries.isNotEmpty()) {
                val avgSys = bpEntries.mapNotNull { it.systolicBp }.average().roundToInt()
                val avgDia = bpEntries.mapNotNull { it.diastolicBp }.average().roundToInt()
                val latest = bpEntries.last()
                vitalsBullets += "Blood Pressure (${bpEntries.size} readings): Avg $avgSys/$avgDia mmHg • Latest ${latest.systolicBp}/${latest.diastolicBp} mmHg"
            }

            val weightEntries = input.healthEntries.mapNotNull { it.weightKg }
            if (weightEntries.isNotEmpty()) {
                val factor = if (input.usePounds) 2.20462 else 1.0
                val unit = if (input.usePounds) "lb" else "kg"
                val latestW = weightEntries.last() * factor
                val minW = weightEntries.min() * factor
                val maxW = weightEntries.max() * factor
                vitalsBullets += String.format(
                    Locale.US,
                    "Weight (%d readings): Latest %.1f %s (Range: %.1f – %.1f %s)",
                    weightEntries.size,
                    latestW,
                    unit,
                    minW,
                    maxW,
                    unit
                )
            }

            val sugarEntries = input.healthEntries.mapNotNull { it.bloodSugarMgDl }
            if (sugarEntries.isNotEmpty()) {
                val factor = if (input.useMmolL) 1.0 / 18.0 else 1.0
                val unit = if (input.useMmolL) "mmol/L" else "mg/dL"
                val avgS = sugarEntries.average() * factor
                val latestS = sugarEntries.last() * factor
                vitalsBullets += String.format(
                    Locale.US,
                    "Blood Sugar (%d readings): Avg %.1f %s • Latest %.1f %s",
                    sugarEntries.size,
                    avgS,
                    unit,
                    latestS,
                    unit
                )
            }

            val symptomCounts = input.healthEntries
                .flatMap { it.symptomsCsv.split(",") }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
            if (symptomCounts.isNotEmpty()) {
                val topSymptoms = symptomCounts.take(5).joinToString(", ") { "${it.key} (${it.value}x)" }
                vitalsBullets += "Reported symptoms: $topSymptoms"
            } else {
                vitalsBullets += "No physical symptoms reported in logged check-ins."
            }
        }

        val discussionQuestions = mutableListOf<String>()
        if (adherencePercent in 1..79) {
            discussionQuestions += "Adherence averaged $adherencePercent% — discuss simplifying dose timing or managing side effects on skipped slots."
        }
        val lowStockMeds = meds.filter { it.item.trackStock && it.item.stockCount <= it.item.refillThreshold }
        if (lowStockMeds.isNotEmpty()) {
            discussionQuestions += "Request prescription refills for: ${lowStockMeds.joinToString(", ") { it.item.name }}."
        }
        if (recentChanges.any { it.changeDirection == "INCREASED" || it.changeDirection == "DECREASED" }) {
            discussionQuestions += "Review symptom response following recent dosage adjustments."
        }
        if (discussionQuestions.isEmpty()) {
            discussionQuestions += "Confirm whether current regimen and monitoring frequency should be maintained."
        }

        val timeframeLabel = "Last ${input.daysWindow} Days (${DateTimeUtils.formatEpochDay(input.startEpochDay, "MMM d")} – ${DateTimeUtils.formatEpochDay(input.endEpochDay, "MMM d")})"
        val executiveSummary = "[Sample Local Summary] Over the $timeframeLabel window, overall recorded adherence was $adherencePercent% " +
            "(${takenEvents.size} taken, ${skippedEvents.size} skipped) across ${meds.size} active medication(s) and ${tasks.size} task(s), " +
            "with ${input.healthEntries.size} health diary check-in(s)."

        val sections = listOf(
            ReportSection("Medication & Task Adherence", adherenceBullets),
            ReportSection("Skipped Dose Patterns", skippedBullets),
            ReportSection("Dosage History Changes", changeBullets),
            ReportSection("Health Diary & Vitals Trends", vitalsBullets),
            ReportSection("Doctor Visit Talking Points", discussionQuestions)
        )

        val now = System.currentTimeMillis()
        val markdown = buildString {
            appendLine("# Pilltombas Doctor Visit Report (Sample Local Summary)")
            appendLine("Generated: ${DateTimeUtils.formatMillis(now, "MMM d, yyyy h:mm a")}")
            appendLine("Period: $timeframeLabel")
            appendLine("Note: Live Gemini AI synthesis requires Firebase AI Logic. This report summarizes local device records.")
            appendLine()
            appendLine("## Executive Overview")
            appendLine(executiveSummary)
            appendLine()
            for (section in sections) {
                appendLine("## ${section.title}")
                for (b in section.bullets) {
                    appendLine("- $b")
                }
                appendLine()
            }
        }

        return DoctorReportResult(
            generatedAtMillis = now,
            timeframeLabel = timeframeLabel,
            adherencePercent = adherencePercent,
            totalTaken = takenEvents.size,
            totalSkipped = skippedEvents.size,
            executiveSummary = executiveSummary,
            sections = sections,
            markdownExport = markdown,
            isPlaceholderMode = true
        )
    }
}
