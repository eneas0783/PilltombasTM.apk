package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GoldCapsuleBadge(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val capsuleWidth = w * 0.44f
        val capsuleHeight = h * 0.84f
        val left = (w - capsuleWidth) / 2f
        val top = (h - capsuleHeight) / 2f

        rotate(degrees = 38f) {
            // Top half (champagne gold)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(ChampagneGold, ImperialGold),
                    start = Offset(left, top),
                    end = Offset(left + capsuleWidth, top + capsuleHeight / 2f)
                ),
                topLeft = Offset(left, top),
                size = Size(capsuleWidth, capsuleHeight),
                cornerRadius = CornerRadius(capsuleWidth / 2f, capsuleWidth / 2f)
            )
            // Bottom half darker burnished gold overlay
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(ImperialGold, BurnishedGold),
                    start = Offset(left, top + capsuleHeight / 2f),
                    end = Offset(left + capsuleWidth, top + capsuleHeight)
                ),
                topLeft = Offset(left, top + capsuleHeight * 0.48f),
                size = Size(capsuleWidth, capsuleHeight * 0.52f),
                cornerRadius = CornerRadius(capsuleWidth / 2f, capsuleWidth / 2f)
            )
            // Subtle center seam
            drawLine(
                color = PureBlack.copy(alpha = 0.65f),
                start = Offset(left + 1f, top + capsuleHeight * 0.5f),
                end = Offset(left + capsuleWidth - 1f, top + capsuleHeight * 0.5f),
                strokeWidth = 2f
            )
        }
    }
}

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianOutline,
    containerColor: Color = ObsidianCard,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPillChip(
    text: String,
    textColor: Color,
    containerColor: Color,
    borderColor: Color = textColor.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.8.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AdherenceGoldRing(
    percentage: Int,
    takenCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val targetFraction = if (totalCount == 0) 0f else (percentage.coerceIn(0, 100) / 100f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "adherence_ring_sweep"
    )

    Box(
        modifier = modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 9.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = ObsidianOutlineSubtle,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(BurnishedGold, ImperialGold, ChampagneGold, ImperialGold)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (totalCount == 0) "—" else "$percentage%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ChampagneGold
            )
            Text(
                text = "$takenCount/$totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSilverText
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    ctaLabel: String,
    ctaTestTag: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LuxuryCard(
        modifier = modifier,
        borderColor = ObsidianOutline
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MutedGoldTint, CircleShape)
                    .border(1.dp, ImperialGold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                GoldCapsuleBadge(size = 34.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSilverText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onCtaClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(ctaTestTag),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

data class ChartDataPoint(
    val label: String,
    val primaryValue: Float,
    val secondaryValue: Float? = null,
    val tooltipText: String
)

@Composable
fun InteractiveTrendChart(
    title: String,
    unitLabel: String,
    points: List<ChartDataPoint>,
    primaryColor: Color = ImperialGold,
    secondaryColor: Color? = null,
    primaryLegend: String = "",
    secondaryLegend: String = "",
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    LuxuryCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                if (unitLabel.isNotBlank()) {
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedAshText
                    )
                }
            }
            if (primaryLegend.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = primaryColor, label = primaryLegend)
                    if (secondaryColor != null && secondaryLegend.isNotBlank()) {
                        LegendDot(color = secondaryColor, label = secondaryLegend)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianCardElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log entries with this metric to see your trend curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilverText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            val safeIndex = selectedIdx.coerceIn(0, points.lastIndex)
            val activePoint = points[safeIndex]

            Surface(
                color = ObsidianCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, ObsidianOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activePoint.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmSilverText
                    )
                    Text(
                        text = activePoint.tooltipText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val allVals = points.flatMap { listOfNotNull(it.primaryValue, it.secondaryValue) }
            val rawMin = allVals.minOrNull() ?: 0f
            val rawMax = allVals.maxOrNull() ?: 100f
            val span = (rawMax - rawMin).let { if (it < 1f) 10f else it }
            val minVal = rawMin - span * 0.15f
            val maxVal = rawMax + span * 0.15f
            val range = (maxVal - minVal).coerceAtLeast(1f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.size == 1) {
                                selectedIdx = 0
                            } else {
                                val padX = 24f
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                                selectedIdx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            }
                        }
                    }
            ) {
                val padX = 16.dp.toPx()
                val padY = 14.dp.toPx()
                val w = (size.width - padX * 2f).coerceAtLeast(1f)
                val h = (size.height - padY * 2f).coerceAtLeast(1f)

                // Horizontal reference grid lines
                for (i in 0..3) {
                    val y = padY + (h * i / 3f)
                    drawLine(
                        color = ObsidianOutlineSubtle,
                        start = Offset(padX, y),
                        end = Offset(padX + w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun xAt(index: Int): Float = if (points.size == 1) {
                    padX + w / 2f
                } else {
                    padX + w * (index.toFloat() / (points.size - 1).toFloat())
                }

                fun yAt(value: Float): Float {
                    val norm = (value - minVal) / range
                    return padY + h * (1f - norm)
                }

                val primaryOffsets = points.mapIndexed { i, p -> Offset(xAt(i), yAt(p.primaryValue)) }

                // Area gradient under primary line
                if (primaryOffsets.size >= 2) {
                    val fillPath = Path().apply {
                        moveTo(primaryOffsets.first().x, padY + h)
                        primaryOffsets.forEach { lineTo(it.x, it.y) }
                        lineTo(primaryOffsets.last().x, padY + h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
                            startY = padY,
                            endY = padY + h
                        )
                    )

                    val strokePath = Path().apply {
                        moveTo(primaryOffsets.first().x, primaryOffsets.first().y)
                        for (i in 1 until primaryOffsets.size) {
                            val prev = primaryOffsets[i - 1]
                            val cur = primaryOffsets[i]
                            val midX = (prev.x + cur.x) / 2f
                            cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                        }
                    }
                    drawPath(
                        path = strokePath,
                        color = primaryColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Secondary series (e.g., Diastolic BP)
                if (secondaryColor != null) {
                    val secOffsets = points.mapIndexedNotNull { i, p ->
                        p.secondaryValue?.let { Offset(xAt(i), yAt(it)) }
                    }
                    if (secOffsets.size >= 2) {
                        val secPath = Path().apply {
                            moveTo(secOffsets.first().x, secOffsets.first().y)
                            for (i in 1 until secOffsets.size) {
                                val prev = secOffsets[i - 1]
                                val cur = secOffsets[i]
                                val midX = (prev.x + cur.x) / 2f
                                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                            }
                        }
                        drawPath(
                            path = secPath,
                            color = secondaryColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    secOffsets.forEachIndexed { i, pt ->
                        val isSel = i == safeIndex
                        drawCircle(
                            color = if (isSel) IvoryText else secondaryColor,
                            radius = if (isSel) 5.dp.toPx() else 3.5.dp.toPx(),
                            center = pt
                        )
                    }
                }

                // Selected vertical hairline + primary dots
                val selX = primaryOffsets[safeIndex].x
                drawLine(
                    color = primaryColor.copy(alpha = 0.35f),
                    start = Offset(selX, padY),
                    end = Offset(selX, padY + h),
                    strokeWidth = 1.dp.toPx()
                )

                primaryOffsets.forEachIndexed { i, pt ->
                    val isSel = i == safeIndex
                    if (isSel) {
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = if (isSel) ChampagneGold else primaryColor,
                        radius = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min: ${formatCompactFloat(rawMin)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAshText
                )
                Text(
                    text = "Tap chart points to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAshText
                )
                Text(
                    text = "Max: ${formatCompactFloat(rawMax)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAshText
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmSilverText
        )
    }
}

private fun formatCompactFloat(v: Float): String {
    return if (abs(v % 1f) < 0.05f) {
        v.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", v)
    }
}
