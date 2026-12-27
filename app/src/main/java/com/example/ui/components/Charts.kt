package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.domain.model.CashflowPoint
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.HealthStatus
import com.example.domain.model.MonthlyBarPoint
import com.example.ui.theme.PennyTrackColors
import kotlin.math.max

@Composable
fun HealthScoreGauge(
    score: Int,
    status: HealthStatus,
    size: Dp = 120.dp,
    strokeWidth: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    val activeColor = when (status) {
        HealthStatus.HEALTHY -> semantic.income
        HealthStatus.WARNING -> semantic.warning
        HealthStatus.UNHEALTHY -> semantic.expense
        HealthStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.outline
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val targetFraction = if (status == HealthStatus.INSUFFICIENT_DATA) 0f else (score / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "health_gauge"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Background track arc (240° sweep)
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc
            if (animatedFraction > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = 150f,
                    sweepAngle = 240f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (status == HealthStatus.INSUFFICIENT_DATA) "—" else score.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (size >= 110.dp) 26.sp else 18.sp
                ),
                color = activeColor
            )
            Text(
                text = if (status == HealthStatus.INSUFFICIENT_DATA) "Belum cukup" else "/100",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    data: List<MonthlyBarPoint>,
    modifier: Modifier = Modifier
) {
    val incomeColor = PennyTrackColors.semantic.income
    val expenseColor = PennyTrackColors.semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIndex by remember { mutableIntStateOf(data.lastIndex.coerceAtLeast(0)) }

    if (data.isEmpty() || data.all { it.income == 0L && it.expense == 0L }) {
        ChartEmptyPlaceholder("Belum ada data pemasukan & pengeluaran untuk ditampilkan.")
        return
    }

    val maxVal = max(data.maxOf { max(it.income, it.expense) }, 1L).toFloat()
    val safeSelected = selectedIndex.coerceIn(0, data.lastIndex)
    val activePoint = data[safeSelected]

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bulan ${activePoint.label}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "+${CurrencyFormatter.formatCompactIdr(activePoint.income)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = incomeColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "-${CurrencyFormatter.formatCompactIdr(activePoint.expense)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = expenseColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Canvas Bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                // Subtle horizontal guide lines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                val slotWidth = w / data.size
                val barWidth = (slotWidth * 0.28f).coerceAtMost(28f)
                val gap = 6f

                data.forEachIndexed { idx, point ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val incH = ((point.income / maxVal) * (h - 8f)).coerceAtLeast(if (point.income > 0L) 6f else 0f)
                    val expH = ((point.expense / maxVal) * (h - 8f)).coerceAtLeast(if (point.expense > 0L) 6f else 0f)
                    val alpha = if (idx == safeSelected) 1f else 0.55f

                    drawRoundRect(
                        color = incomeColor.copy(alpha = alpha),
                        topLeft = Offset(centerX - barWidth - gap / 2f, h - incH),
                        size = Size(barWidth, incH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = expenseColor.copy(alpha = alpha),
                        topLeft = Offset(centerX + gap / 2f, h - expH),
                        size = Size(barWidth, expH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEachIndexed { idx, point ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedIndex = idx }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == safeSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == safeSelected) MaterialTheme.colorScheme.primary else labelColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = "Pemasukan")
            Spacer(modifier = Modifier.width(16.dp))
            LegendDot(color = expenseColor, label = "Pengeluaran")
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdown>,
    totalAmount: Long,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() || totalAmount <= 0L) {
        ChartEmptyPlaceholder("Belum ada pengeluaran tercatat pada periode ini.")
        return
    }

    val topItems = items.take(6)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 20.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    var startAngle = -90f
                    topItems.forEach { item ->
                        val sweep = (item.percentage / 100f) * 360f
                        drawArc(
                            color = CategoryVisuals.colorFromHex(item.colorHex),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.formatCompactIdr(totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CategoryVisuals.colorFromHex(item.colorHex))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${item.percentage.toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CashflowLineChart(
    points: List<CashflowPoint>,
    lineColor: Color = PennyTrackColors.semantic.info,
    modifier: Modifier = Modifier
) {
    if (points.size < 2 || points.all { it.net == 0L }) {
        ChartEmptyPlaceholder("Tambahkan transaksi pada beberapa bulan untuk melihat tren arus kas.")
        return
    }

    val minVal = points.minOf { it.net }.coerceAtMost(0L).toFloat()
    val maxVal = points.maxOf { it.net }.coerceAtLeast(1L).toFloat()
    val range = (maxVal - minVal).coerceAtLeast(1f)
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val w = size.width
            val h = size.height
            val padH = 12f
            val stepX = (w - padH * 2) / (points.size - 1).coerceAtLeast(1)

            val coords = points.mapIndexed { idx, p ->
                val x = padH + stepX * idx
                val normalized = (p.net - minVal) / range
                val y = (h - 14f) - normalized * (h - 28f)
                Offset(x, y)
            }

            // Zero baseline
            val zeroNorm = (0f - minVal) / range
            val zeroY = (h - 14f) - zeroNorm * (h - 28f)
            drawLine(
                color = zeroLineColor,
                start = Offset(0f, zeroY),
                end = Offset(w, zeroY),
                strokeWidth = 1.5f
            )

            // Gradient area under line
            val fillPath = Path().apply {
                moveTo(coords.first().x, h)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                )
            )

            // Stroke line
            val linePath = Path().apply {
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // Nodes
            coords.forEach { pt ->
                drawCircle(color = Color.White, radius = 7f, center = pt)
                drawCircle(color = lineColor, radius = 5f, center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { p ->
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ChartEmptyPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}
