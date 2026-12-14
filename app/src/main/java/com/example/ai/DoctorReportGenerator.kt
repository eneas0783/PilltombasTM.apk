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
        "Modo Prévia: A análise ao vivo com Gemini AI requer o Firebase AI Logic. " +
            "Este resumo clínico estruturado em português foi compilado localmente a partir dos seus registros."
)

interface DoctorReportGenerator {
    suspend fun generateReport(input: DoctorReportInput): DoctorReportResult
}

/**
 * Implementação local utilizada quando o Firebase AI Logic não está ativado.
 * Compila um relatório de consulta médica claramente identificado diretamente dos dados locais em Room.
 */
class PlaceholderDoctorReportGenerator : DoctorReportGenerator {

    private val ptBrLocale = Locale("pt", "BR")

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
            adherenceBullets += "Nenhum medicamento ou tarefa diária cadastrado até o momento."
        } else {
            for (med in meds) {
                val medEvents = input.events.filter { it.itemId == med.item.id }
                val medTaken = medEvents.count { it.status == DoseStatus.TAKEN }
                val medSkipped = medEvents.count { it.status == DoseStatus.SKIPPED }
                val medTotal = medTaken + medSkipped
                val pct = if (medTotal > 0) "${((medTaken * 100.0) / medTotal).roundToInt()}%" else "Sem registros"
                val slotsStr = med.slots.sortedBy { it.minuteOfDay }.joinToString(", ") {
                    "${DateTimeUtils.formatDosage(it.dosageAmount)} ${med.item.unit} às ${DateTimeUtils.formatMinuteOfDay(it.minuteOfDay)}"
                }
                val instr = med.item.intakeInstructions.ifBlank { "Sem instruções especiais" }
                adherenceBullets += "${med.item.name}: $pct de adesão ($medTaken tomadas, $medSkipped puladas) • Horários: $slotsStr • $instr"
            }
            if (tasks.isNotEmpty()) {
                val taskEvents = input.events.filter { ev -> tasks.any { it.item.id == ev.itemId } }
                val taskTaken = taskEvents.count { it.status == DoseStatus.TAKEN }
                val taskSkipped = taskEvents.count { it.status == DoseStatus.SKIPPED }
                adherenceBullets += "Tarefas Diárias de Saúde (${tasks.size} ativa(s)): $taskTaken concluída(s), $taskSkipped pulada(s)."
            }
        }

        val skippedBullets = mutableListOf<String>()
        if (skippedEvents.isEmpty()) {
            skippedBullets += "Nenhuma dose pulada registrada neste período de ${input.daysWindow} dias."
        } else {
            val grouped = skippedEvents.groupBy { it.itemId }
            grouped.forEach { (itemId, list) ->
                val name = itemMap[itemId]?.item?.name ?: "Item #$itemId"
                val times = list.take(5).joinToString(", ") {
                    "${DateTimeUtils.formatEpochDay(it.scheduledDateEpochDay, "d 'de' MMM")} (${DateTimeUtils.formatMinuteOfDay(it.scheduledMinuteOfDay)})"
                }
                skippedBullets += "$name pulado ${list.size}x — ex.: $times"
            }
        }

        val windowStartMillis = DateTimeUtils.epochDayToStartMillis(input.startEpochDay)
        val recentChanges = input.dosageChanges.filter { it.changedAtMillis >= windowStartMillis }
        val changeBullets = if (recentChanges.isEmpty()) {
            listOf("Nenhum aumento ou redução de dosagem registrado nos últimos ${input.daysWindow} dias.")
        } else {
            recentChanges.take(8).map { ch ->
                val dirPt = DateTimeUtils.translateChangeDirection(ch.changeDirection)
                "${DateTimeUtils.formatMillis(ch.changedAtMillis, "d 'de' MMM")}: ${ch.itemNameSnapshot} [$dirPt] — ${ch.previousSummary} -> ${ch.newSummary}" +
                    if (ch.reason.isNotBlank()) " (${ch.reason})" else ""
            }
        }

        val vitalsBullets = mutableListOf<String>()
        if (input.healthEntries.isEmpty()) {
            vitalsBullets += "Nenhum registro no Diário de Saúde encontrado neste período."
        } else {
            val avgMood = input.healthEntries.map { it.moodScore }.average()
            vitalsBullets += String.format(
                ptBrLocale,
                "Registros no diário: %d • Humor médio: %.1f / 5,0",
                input.healthEntries.size,
                avgMood
            )

            val bpEntries = input.healthEntries.filter { it.systolicBp != null && it.diastolicBp != null }
            if (bpEntries.isNotEmpty()) {
                val avgSys = bpEntries.mapNotNull { it.systolicBp }.average().roundToInt()
                val avgDia = bpEntries.mapNotNull { it.diastolicBp }.average().roundToInt()
                val latest = bpEntries.last()
                vitalsBullets += "Pressão Arterial (${bpEntries.size} medições): Média $avgSys/$avgDia mmHg • Última ${latest.systolicBp}/${latest.diastolicBp} mmHg"
            }

            val weightEntries = input.healthEntries.mapNotNull { it.weightKg }
            if (weightEntries.isNotEmpty()) {
                val factor = if (input.usePounds) 2.20462 else 1.0
                val unit = if (input.usePounds) "lb" else "kg"
                val latestW = weightEntries.last() * factor
                val minW = weightEntries.min() * factor
                val maxW = weightEntries.max() * factor
                vitalsBullets += String.format(
                    ptBrLocale,
                    "Peso (%d medições): Último %.1f %s (Variação: %.1f – %.1f %s)",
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
                    ptBrLocale,
                    "Glicemia (%d medições): Média %.1f %s • Última %.1f %s",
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
                vitalsBullets += "Sintomas relatados: $topSymptoms"
            } else {
                vitalsBullets += "Nenhum sintoma físico relatado nos registros do período."
            }
        }

        val discussionQuestions = mutableListOf<String>()
        if (adherencePercent in 1..79) {
            discussionQuestions += "A adesão média ficou em $adherencePercent% — avaliar com o médico possíveis ajustes nos horários ou efeitos adversos nas doses puladas."
        }
        val lowStockMeds = meds.filter { it.item.trackStock && it.item.stockCount <= it.item.refillThreshold }
        if (lowStockMeds.isNotEmpty()) {
            discussionQuestions += "Solicitar renovação de receita para: ${lowStockMeds.joinToString(", ") { it.item.name }}."
        }
        if (recentChanges.any { it.changeDirection == "INCREASED" || it.changeDirection == "DECREASED" }) {
            discussionQuestions += "Revisar a resposta clínica e sintomas após as alterações recentes de dosagem."
        }
        if (discussionQuestions.isEmpty()) {
            discussionQuestions += "Confirmar com o médico se o esquema terapêutico atual e a frequência de acompanhamento devem ser mantidos."
        }

        val timeframeLabel = "Últimos ${input.daysWindow} dias (${DateTimeUtils.formatEpochDay(input.startEpochDay, "d 'de' MMM")} – ${DateTimeUtils.formatEpochDay(input.endEpochDay, "d 'de' MMM")})"
        val executiveSummary = "[Resumo Local de Prévia] No período de $timeframeLabel, a adesão registrada foi de $adherencePercent% " +
            "(${takenEvents.size} tomada(s), ${skippedEvents.size} pulada(s)) em ${meds.size} medicamento(s) e ${tasks.size} tarefa(s), " +
            "com ${input.healthEntries.size} registro(s) no Diário de Saúde."

        val sections = listOf(
            ReportSection("Adesão a Medicamentos e Tarefas", adherenceBullets),
            ReportSection("Padrões de Doses Puladas", skippedBullets),
            ReportSection("Histórico de Alterações de Dosagem", changeBullets),
            ReportSection("Diário de Saúde e Sinais Vitais", vitalsBullets),
            ReportSection("Pontos para Conversar na Consulta", discussionQuestions)
        )

        val now = System.currentTimeMillis()
        val markdown = buildString {
            appendLine("# Relatório Médico Pilltombas (Resumo Local de Prévia)")
            appendLine("Gerado em: ${DateTimeUtils.formatMillis(now, "d 'de' MMM 'de' yyyy, HH:mm")}")
            appendLine("Período: $timeframeLabel")
            appendLine("Observação: A síntese ao vivo com Gemini AI requer o Firebase AI Logic. Este relatório resume seus registros locais no dispositivo.")
            appendLine()
            appendLine("## Visão Geral")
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
