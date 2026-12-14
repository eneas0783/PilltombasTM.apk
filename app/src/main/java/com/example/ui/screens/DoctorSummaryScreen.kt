package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPillChip
import com.example.ui.components.goldChipBorder
import com.example.ui.components.goldChipColors
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRefill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonSkip
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTaken
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PureBlack
import com.example.ui.theme.WarmSilverText
import com.example.ui.viewmodel.DoctorReportUiState
import com.example.util.DateTimeUtils

@Composable
fun DoctorSummaryScreen(
    reportState: DoctorReportUiState,
    onGenerateReport: (Int) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedWindow by remember { mutableIntStateOf(30) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }

    val readyReport = (reportState as? DoctorReportUiState.Ready)?.report

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val md = readyReport?.markdownExport ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(md.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                exportFeedback = "Relatório médico salvo com sucesso."
            }.onFailure {
                exportFeedback = "Não foi possível salvar o arquivo: ${it.localizedMessage}"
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Banner Principal
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "Banner do resumo médico",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        PureBlack.copy(alpha = 0.92f),
                                        PureBlack.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                    ) {
                        StatusPillChip("RESUMO CLÍNICO", ChampagneGold, MutedGoldTint)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Resumo Médico",
                            style = MaterialTheme.typography.displaySmall,
                            color = IvoryText
                        )
                        Text(
                            text = "Relatório exportável de adesão e sinais vitais",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilverText
                        )
                    }
                }
            }

            // Aviso sobre Firebase AI Logic
            item {
                LuxuryCard(
                    borderColor = AmberRefill.copy(alpha = 0.55f),
                    containerColor = ObsidianCardElevated
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Aviso",
                            tint = AmberRefill,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Modo Prévia (IA do Firebase Desativada)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "A síntese ao vivo com Gemini AI requer o Firebase AI Logic. Por enquanto, os relatórios compilam prévias clínicas estruturadas em português diretamente dos seus registros locais.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilverText
                            )
                        }
                    }
                }
            }

            // Seletor de Período + Botão Gerar
            item {
                LuxuryCard {
                    Text(
                        text = "Período do Relatório",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7 to "7 Dias", 30 to "30 Dias", 90 to "90 Dias").forEach { (days, label) ->
                            val sel = selectedWindow == days
                            FilterChip(
                                selected = sel,
                                onClick = { selectedWindow = days },
                                label = { Text(label) },
                                colors = goldChipColors(),
                                border = goldChipBorder(sel)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onGenerateReport(selectedWindow) },
                        enabled = reportState !is DoctorReportUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_doctor_report_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = PureBlack
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (reportState is DoctorReportUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PureBlack,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Compilando Relatório...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Gerar Resumo Médico", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when (reportState) {
                is DoctorReportUiState.Idle -> {
                    item {
                        LuxuryCard {
                            Text(
                                text = "Pronto para Preparar Seu Resumo",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Toque em Gerar acima para compilar percentuais de adesão aos medicamentos, doses puladas, alterações de dosagem, tendências de pressão/glicemia e sintomas em um resumo clínico compartilhável.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSilverText
                            )
                        }
                    }
                }

                is DoctorReportUiState.Loading -> Unit

                is DoctorReportUiState.Error -> {
                    item {
                        LuxuryCard(borderColor = CrimsonSkip, containerColor = CrimsonContainer) {
                            Text(
                                text = reportState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonSkip
                            )
                        }
                    }
                }

                is DoctorReportUiState.Ready -> {
                    val report = reportState.report

                    item {
                        LuxuryCard(borderColor = ImperialGold.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPillChip("RELATÓRIO LOCAL", AmberRefill, AmberContainer)
                                Text(
                                    text = DateTimeUtils.formatMillis(report.generatedAtMillis, "d 'de' MMM, HH:mm"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSilverText
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = report.timeframeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPillChip("${report.adherencePercent}% Adesão", ChampagneGold, MutedGoldTint)
                                StatusPillChip("${report.totalTaken} Tomadas", EmeraldTaken, EmeraldContainer)
                                StatusPillChip("${report.totalSkipped} Puladas", CrimsonSkip, CrimsonContainer)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = report.executiveSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Resumo Médico - Pilltombas - Tasks and Meds")
                                            putExtra(Intent.EXTRA_TEXT, report.markdownExport)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Relatório Médico"))
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGold)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Compartilhar")
                                }

                                OutlinedButton(
                                    onClick = {
                                        val stamp = DateTimeUtils.formatMillis(System.currentTimeMillis(), "yyyyMMdd")
                                        saveMarkdownLauncher.launch("pilltombas_relatorio_medico_$stamp.md")
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryText)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salvar")
                                }

                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(report.markdownExport))
                                        exportFeedback = "Relatório copiado para a área de transferência."
                                    },
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmSilverText)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar relatório", modifier = Modifier.size(16.dp))
                                }
                            }
                            if (exportFeedback != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = exportFeedback!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldTaken
                                )
                            }
                        }
                    }

                    items(report.sections) { section ->
                        LuxuryCard(containerColor = ObsidianCard) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(8.dp))
                            section.bullets.forEach { bullet ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("•  ", color = ImperialGold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
