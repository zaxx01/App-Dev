package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.domain.model.CashflowPoint
import com.example.domain.model.PeriodFilter
import com.example.ui.components.CashflowLineChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.PennyCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(
    uiState: PennyTrackUiState,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onOpenCustomRange: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Statistik & Laporan",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Analisis arus kas • ${uiState.periodRange.label()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Period Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodFilter.entries.forEach { pf ->
                    val selected = uiState.periodRange.filter == pf
                    FilterChip(
                        selected = selected,
                        onClick = { if (pf == PeriodFilter.CUSTOM) onOpenCustomRange() else onSelectPeriod(pf) },
                        label = { Text(if (pf == PeriodFilter.CUSTOM && selected) uiState.periodRange.label() else pf.label) }
                    )
                }
            }
        }

        // Export Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor PDF")
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor CSV")
                }
            }
        }

        // Key Metric Summary Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PennyCard(modifier = Modifier.weight(1f)) {
                    Text("Rata-rata / Hari", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.formatCompactIdr(uiState.averageDailyExpense),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = semantic.expense
                    )
                }
                PennyCard(modifier = Modifier.weight(1f)) {
                    Text("Total Tabungan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.formatCompactIdr(uiState.totalSavingsInGoals),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = semantic.income
                    )
                }
            }
        }

        // Month-over-Month Comparison Card
        item {
            PennyCard {
                SectionHeader(title = "Perbandingan Bulan Sebelumnya")
                Spacer(modifier = Modifier.height(10.dp))
                val incDelta = uiState.periodIncome - uiState.prevMonthIncome
                val expDelta = uiState.periodExpense - uiState.prevMonthExpense
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ComparisonItem(
                        title = "Pemasukan",
                        prev = uiState.prevMonthIncome,
                        delta = incDelta,
                        positiveIsGood = true,
                        modifier = Modifier.weight(1f)
                    )
                    ComparisonItem(
                        title = "Pengeluaran",
                        prev = uiState.prevMonthExpense,
                        delta = expDelta,
                        positiveIsGood = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Donut Chart Categories
        item {
            PennyCard {
                SectionHeader(title = "Diagram Kategori Pengeluaran")
                Spacer(modifier = Modifier.height(12.dp))
                CategoryDonutChart(
                    items = uiState.expenseCategoryBreakdown,
                    totalAmount = uiState.periodExpense
                )
                if (uiState.expenseCategoryBreakdown.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    uiState.expenseCategoryBreakdown.forEach { cat ->
                        val c = CategoryVisuals.colorFromHex(cat.colorHex)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(c)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(cat.categoryName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                text = "${CurrencyFormatter.formatIdr(cat.amount)} (${cat.percentage.roundToInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (cat.percentage / 100f).coerceIn(0f, 1f) },
                            color = c,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
                    }
                }
            }
        }

        // Grouped Bar Chart (Income vs Expense)
        item {
            PennyCard {
                SectionHeader(title = "Grafik Pemasukan & Pengeluaran (6 Bulan)")
                Spacer(modifier = Modifier.height(12.dp))
                IncomeExpenseBarChart(data = uiState.monthlyBars)
            }
        }

        // Cashflow Trend Line Chart
        item {
            PennyCard {
                SectionHeader(title = "Grafik Arus Kas Bersih")
                Spacer(modifier = Modifier.height(12.dp))
                CashflowLineChart(points = uiState.cashflowTrend, lineColor = semantic.info)
            }
        }

        // Health Score Trend Line Chart
        item {
            PennyCard {
                SectionHeader(title = "Tren Kesehatan Keuangan")
                Spacer(modifier = Modifier.height(12.dp))
                val trendPoints = uiState.healthTrend.map { CashflowPoint(it.first, it.second.toLong()) }
                CashflowLineChart(points = trendPoints, lineColor = semantic.income)
            }
        }
    }
}

@Composable
private fun ComparisonItem(
    title: String,
    prev: Long,
    delta: Long,
    positiveIsGood: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    val isGood = if (positiveIsGood) delta >= 0L else delta <= 0L
    val color = if (delta == 0L) MaterialTheme.colorScheme.onSurfaceVariant else if (isGood) semantic.income else semantic.expense
    val icon = if (delta >= 0L) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = CurrencyFormatter.formatCompactIdr(delta),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Bulan lalu: ${CurrencyFormatter.formatCompactIdr(prev)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
