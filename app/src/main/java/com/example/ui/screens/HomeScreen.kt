package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.AlertSeverity
import com.example.domain.model.HealthStatus
import com.example.domain.model.PeriodFilter
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.HealthScoreGauge
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.PennyCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: PennyTrackUiState,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onOpenCustomRange: () -> Unit,
    onOpenAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenAlerts: () -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToDebtsBills: () -> Unit,
    onNavigateToHealth: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    var hideBalance by remember { mutableStateOf(false) }
    val catMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val walletMap = remember(uiState.wallets) { uiState.wallets.associateBy { it.id } }
    val criticalCount = remember(uiState.alerts) {
        uiState.alerts.count { it.severity == AlertSeverity.CRITICAL || it.severity == AlertSeverity.WARNING }
    }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_finance_hero_1798385504952)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Greeting + Notification Bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${uiState.profile.userName.split(" ").firstOrNull().orEmpty().ifBlank { "Sahabat" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Ringkasan keuangan • ${uiState.periodRange.label()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (criticalCount > 0) {
                                Badge { Text(criticalCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifikasi peringatan",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Hero Balance Card with bundled abstract wave texture
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(semantic.heroGradientStart, semantic.heroGradientEnd)
                        )
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_finance_hero_1798385504952,
                    contentDescription = null,
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.28f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Saldo Seluruh Dompet",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        IconButton(
                            onClick = { hideBalance = !hideBalance },
                            modifier = Modifier.testTag("toggle_balance_visibility")
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hideBalance) "Tampilkan saldo" else "Sembunyikan saldo",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = if (hideBalance) "Rp ••••••••" else CurrencyFormatter.formatIdr(uiState.totalBalance),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Selisih arus kas (${uiState.periodRange.label()}): ${
                            if (hideBalance) "••••" else CurrencyFormatter.formatIdr(uiState.periodNet, showSign = true)
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.periodNet >= 0) Color(0xFFA7F3D0) else Color(0xFFFECACA),
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Income & Expense mini glass cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMiniMetric(
                            label = "Pemasukan",
                            value = if (hideBalance) "••••" else CurrencyFormatter.formatCompactIdr(uiState.periodIncome),
                            isIncome = true,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniMetric(
                            label = "Pengeluaran",
                            value = if (hideBalance) "••••" else CurrencyFormatter.formatCompactIdr(uiState.periodExpense),
                            isIncome = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.ArrowDownward,
                    label = "Masuk",
                    tint = semantic.income,
                    container = semantic.incomeContainer,
                    onClick = { onOpenAddTransaction("INCOME") },
                    modifier = Modifier.weight(1f).testTag("quick_add_income")
                )
                QuickActionTile(
                    icon = Icons.Rounded.ArrowUpward,
                    label = "Keluar",
                    tint = semantic.expense,
                    container = semantic.expenseContainer,
                    onClick = { onOpenAddTransaction("EXPENSE") },
                    modifier = Modifier.weight(1f).testTag("quick_add_expense")
                )
                QuickActionTile(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Transfer",
                    tint = semantic.info,
                    container = semantic.infoContainer,
                    onClick = { onOpenAddTransaction("TRANSFER") },
                    modifier = Modifier.weight(1f).testTag("quick_transfer")
                )
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "Dompet",
                    tint = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onNavigateToWallets,
                    modifier = Modifier.weight(1f).testTag("quick_wallets")
                )
                QuickActionTile(
                    icon = Icons.Rounded.ReceiptLong,
                    label = "Tagihan",
                    tint = semantic.warning,
                    container = semantic.warningContainer,
                    onClick = onNavigateToDebtsBills,
                    modifier = Modifier.weight(1f).testTag("quick_bills")
                )
            }
        }

        // Period Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodFilter.entries.forEach { filter ->
                    val selected = uiState.periodRange.filter == filter
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (filter == PeriodFilter.CUSTOM) onOpenCustomRange()
                            else onSelectPeriod(filter)
                        },
                        label = {
                            Text(
                                text = if (filter == PeriodFilter.CUSTOM && selected) uiState.periodRange.label() else filter.label,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Financial Health Status Card
        item {
            val health = uiState.healthResult
            val (badgeBg, badgeFg) = when (health.status) {
                HealthStatus.HEALTHY -> semantic.incomeContainer to semantic.income
                HealthStatus.WARNING -> semantic.warningContainer to semantic.warning
                HealthStatus.UNHEALTHY -> semantic.expenseContainer to semantic.expense
                HealthStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
            }
            PennyCard(
                onClick = onNavigateToHealth,
                modifier = Modifier.testTag("health_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HealthScoreGauge(
                        score = health.score,
                        status = health.status,
                        size = 86.dp,
                        strokeWidth = 9.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = health.status.label,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Kesehatan Keuangan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = health.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lihat rincian & saran",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Budget & Savings Snapshot Cards Side-by-Side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PennyCard(
                    onClick = onNavigateToBudget,
                    modifier = Modifier.weight(1f)
                ) {
                    val pct = if (uiState.totalBudgetLimit > 0L) {
                        (uiState.totalBudgetSpent.toFloat() / uiState.totalBudgetLimit.toFloat()).coerceIn(0f, 1.5f)
                    } else 0f
                    val color = when {
                        pct > 1f || pct >= 0.9f -> semantic.expense
                        pct >= 0.75f -> semantic.warning
                        else -> semantic.income
                    }
                    Text(
                        text = "Anggaran",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (uiState.totalBudgetLimit > 0L) "${(pct * 100).roundToInt()}%" else "Belum diatur",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.totalBudgetLimit > 0L) color else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct.coerceIn(0f, 1f) },
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.totalBudgetLimit > 0L) {
                            "Batas ${CurrencyFormatter.formatCompactIdr(uiState.totalBudgetLimit)}"
                        } else "Ketuk untuk mengatur",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PennyCard(
                    onClick = onNavigateToBudget,
                    modifier = Modifier.weight(1f)
                ) {
                    val totalTarget = uiState.goals.sumOf { it.targetAmount }
                    val pct = if (totalTarget > 0L) {
                        (uiState.totalSavingsInGoals.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = semantic.info,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tabungan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.formatCompactIdr(uiState.totalSavingsInGoals),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = semantic.info,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${uiState.goals.size} target aktif • ${(pct * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Top Expense Category Spotlight
        if (uiState.expenseCategoryBreakdown.isNotEmpty()) {
            item {
                val top = uiState.expenseCategoryBreakdown.first()
                PennyCard {
                    SectionHeader(title = "Kategori Pengeluaran Terbesar")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val color = CategoryVisuals.colorFromHex(top.colorHex)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryVisuals.iconFor(top.iconName),
                                contentDescription = top.categoryName,
                                tint = color,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = top.categoryName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${top.percentage.roundToInt()}% dari total pengeluaran periode ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatIdr(top.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.expense
                        )
                    }
                }
            }
        }

        // Income vs Expense Chart
        item {
            PennyCard {
                SectionHeader(title = "Grafik Pemasukan & Pengeluaran")
                Spacer(modifier = Modifier.height(12.dp))
                IncomeExpenseBarChart(data = uiState.monthlyBars)
            }
        }

        // Recent Transactions
        item {
            PennyCard {
                SectionHeader(
                    title = "Transaksi Terbaru",
                    actionLabel = if (uiState.transactions.isNotEmpty()) "Lihat semua" else null,
                    onActionClick = onNavigateToTransactions
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (uiState.transactions.isEmpty()) {
                    EmptyFinanceState(
                        title = "Belum ada transaksi",
                        subtitle = "Mulai catat pemasukan atau pengeluaran pertamamu agar saldo dan analisis keuangan terhitung otomatis.",
                        actionLabel = "Catat Transaksi Pertama",
                        onAction = { onOpenAddTransaction("EXPENSE") }
                    )
                } else {
                    uiState.transactions.take(5).forEach { tx ->
                        TransactionRowItem(
                            tx = tx,
                            category = tx.categoryId?.let { catMap[it] },
                            wallet = walletMap[tx.walletId],
                            destinationWallet = tx.destinationWalletId?.let { walletMap[it] },
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniMetric(
    label: String,
    value: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isIncome) Color(0xFF34D399).copy(alpha = 0.25f)
                        else Color(0xFFF87171).copy(alpha = 0.25f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1
        )
    }
}
