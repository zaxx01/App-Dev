package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.PeriodFilter
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.PennyCard
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState

@Composable
fun TransactionsScreen(
    uiState: PennyTrackUiState,
    onAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenCustomRange: () -> Unit,
    onSelectPeriod: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, TRANSFER
    var categoryFilterId by remember { mutableStateOf<Long?>(null) }

    val catMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val walletMap = remember(uiState.wallets) { uiState.wallets.associateBy { it.id } }

    val filtered = remember(uiState.periodTransactions, searchQuery, typeFilter, categoryFilterId) {
        uiState.periodTransactions.filter { tx ->
            val matchesType = typeFilter == "ALL" || tx.type == typeFilter
            val matchesCat = categoryFilterId == null || tx.categoryId == categoryFilterId
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                (tx.categoryId?.let { catMap[it]?.name?.lowercase()?.contains(q) } == true) ||
                (walletMap[tx.walletId]?.name?.lowercase()?.contains(q) == true)
            matchesType && matchesCat && matchesSearch
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { DateUtils.startOfDay(it.timestamp) }
            .entries.sortedByDescending { it.key }
    }

    val filteredIncome = remember(filtered) { filtered.filter { it.type == "INCOME" && !it.isTransfer }.sumOf { it.amount } }
    val filteredExpense = remember(filtered) { filtered.filter { it.type == "EXPENSE" && !it.isTransfer }.sumOf { it.amount } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Search + Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Riwayat Transaksi",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filtered.size} transaksi • ${uiState.periodRange.label()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenCustomRange,
                    modifier = Modifier.testTag("tx_custom_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Filter rentang tanggal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari transaksi, kategori, atau dompet...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_search_input")
            )

            // Type Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "Semua",
                    "INCOME" to "Pemasukan",
                    "EXPENSE" to "Pengeluaran",
                    "TRANSFER" to "Transfer"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = typeFilter == key,
                        onClick = {
                            typeFilter = key
                            if (key == "TRANSFER") categoryFilterId = null
                        },
                        label = { Text(label) }
                    )
                }
            }

            // Period & Category quick chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(PeriodFilter.TODAY, PeriodFilter.THIS_WEEK, PeriodFilter.THIS_MONTH, PeriodFilter.THIS_YEAR).forEach { pf ->
                    FilterChip(
                        selected = uiState.periodRange.filter == pf,
                        onClick = { onSelectPeriod(pf) },
                        label = { Text(pf.label) }
                    )
                }
                if (typeFilter != "TRANSFER") {
                    uiState.categories
                        .filter { typeFilter == "ALL" || it.type == typeFilter }
                        .forEach { cat ->
                            FilterChip(
                                selected = categoryFilterId == cat.id,
                                onClick = {
                                    categoryFilterId = if (categoryFilterId == cat.id) null else cat.id
                                },
                                label = { Text(cat.name) }
                            )
                        }
                }
            }

            // Compact Filtered Summary Bar
            if (filtered.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PennyCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total Masuk",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatIdr(filteredIncome),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.income
                        )
                    }
                    PennyCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total Keluar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatIdr(filteredExpense),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.expense
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            EmptyFinanceState(
                title = "Tidak ada transaksi ditemukan",
                subtitle = if (uiState.transactions.isEmpty()) {
                    "Belum ada catatan transaksi. Tekan tombol di bawah untuk mencatat pemasukan atau pengeluaran."
                } else {
                    "Ubah kata kunci pencarian, periode, atau filter kategori untuk melihat transaksi lainnya."
                },
                actionLabel = "Catat Transaksi",
                onAction = { onAddTransaction("EXPENSE") }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(grouped, key = { it.key }) { (dayEpoch, txs) ->
                    PennyCard {
                        val dayNet = txs.sumOf {
                            when {
                                it.isTransfer -> 0L
                                it.type == "INCOME" -> it.amount
                                else -> -it.amount
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateUtils.relativeDayHeader(dayEpoch),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatIdr(dayNet, showSign = true),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (dayNet >= 0L) semantic.income else semantic.expense
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        txs.forEach { tx ->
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
}
