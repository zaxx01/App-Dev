package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.util.CsvPdfExporter
import com.example.core.util.DateUtils
import com.example.core.util.NotificationHelper
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.model.AlertSeverity
import com.example.domain.model.AppAlert
import com.example.domain.model.BudgetStatusItem
import com.example.domain.model.CashflowPoint
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.FinancialHealthResult
import com.example.domain.model.HealthStatus
import com.example.domain.model.MonthlyBarPoint
import com.example.domain.model.PeriodFilter
import com.example.domain.repository.FinanceRepository
import com.example.domain.usecase.CalculateFinancialHealthUseCase
import com.example.domain.usecase.EvaluateAlertsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject

data class PeriodRange(
    val filter: PeriodFilter = PeriodFilter.THIS_MONTH,
    val customStartEpoch: Long = DateUtils.startOfMonth(System.currentTimeMillis()),
    val customEndEpoch: Long = DateUtils.endOfMonth(System.currentTimeMillis())
) {
    fun resolveBounds(now: Long = System.currentTimeMillis()): Pair<Long, Long> = when (filter) {
        PeriodFilter.TODAY -> DateUtils.startOfDay(now) to DateUtils.endOfDay(now)
        PeriodFilter.THIS_WEEK -> DateUtils.startOfWeek(now) to DateUtils.endOfWeek(now)
        PeriodFilter.THIS_MONTH -> DateUtils.startOfMonth(now) to DateUtils.endOfMonth(now)
        PeriodFilter.THIS_YEAR -> DateUtils.startOfYear(now) to DateUtils.endOfYear(now)
        PeriodFilter.CUSTOM -> DateUtils.startOfDay(customStartEpoch) to DateUtils.endOfDay(customEndEpoch)
    }

    fun label(): String = when (filter) {
        PeriodFilter.CUSTOM -> "${DateUtils.formatDayMonth(customStartEpoch)} – ${DateUtils.formatShortDate(customEndEpoch)}"
        else -> filter.label
    }
}

data class PennyTrackUiState(
    val isLoading: Boolean = true,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetStatuses: List<BudgetStatusItem> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val profile: FinancialProfileEntity = FinancialProfileEntity(),
    val periodRange: PeriodRange = PeriodRange(),
    val totalBalance: Long = 0L,
    val periodIncome: Long = 0L,
    val periodExpense: Long = 0L,
    val periodNet: Long = 0L,
    val prevMonthIncome: Long = 0L,
    val prevMonthExpense: Long = 0L,
    val averageDailyExpense: Long = 0L,
    val totalSavingsInGoals: Long = 0L,
    val totalBudgetLimit: Long = 0L,
    val totalBudgetSpent: Long = 0L,
    val expenseCategoryBreakdown: List<CategoryBreakdown> = emptyList(),
    val monthlyBars: List<MonthlyBarPoint> = emptyList(),
    val cashflowTrend: List<CashflowPoint> = emptyList(),
    val healthTrend: List<Pair<String, Int>> = emptyList(),
    val healthResult: FinancialHealthResult = FinancialHealthResult(
        status = HealthStatus.INSUFFICIENT_DATA,
        score = 0,
        summary = "Memuat analisis keuangan...",
        factors = emptyList(),
        recommendations = emptyList()
    ),
    val alerts: List<AppAlert> = emptyList()
)

private data class RawDbSnapshot(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val debts: List<DebtEntity>,
    val bills: List<BillEntity>,
    val profile: FinancialProfileEntity?
)

@HiltViewModel
class PennyTrackViewModel @Inject constructor(
    private val repository: FinanceRepository,
    private val healthUseCase: CalculateFinancialHealthUseCase,
    private val alertsUseCase: EvaluateAlertsUseCase,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _periodRange = MutableStateFlow(PeriodRange())
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val rawDb1 = combine(
        repository.wallets,
        repository.categories,
        repository.transactions,
        repository.budgets
    ) { wallets, categories, transactions, budgets ->
        QuadData(wallets, categories, transactions, budgets)
    }

    private val rawDb2 = combine(
        repository.savingsGoals,
        repository.debts,
        repository.bills,
        repository.profile
    ) { goals, debts, bills, profile ->
        QuadData2(goals, debts, bills, profile)
    }

    private val rawSnapshot = combine(rawDb1, rawDb2) { d1, d2 ->
        RawDbSnapshot(
            wallets = d1.wallets,
            categories = d1.categories,
            transactions = d1.transactions,
            budgets = d1.budgets,
            goals = d2.goals,
            debts = d2.debts,
            bills = d2.bills,
            profile = d2.profile
        )
    }

    val uiState: StateFlow<PennyTrackUiState> = combine(rawSnapshot, _periodRange) { snap, period ->
        buildUiState(snap, period)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PennyTrackUiState()
    )

    private var lastAlertSignature = ""

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
        }
    }

    private fun buildUiState(snap: RawDbSnapshot, period: PeriodRange): PennyTrackUiState {
        val now = System.currentTimeMillis()
        val (start, end) = period.resolveBounds(now)
        val periodTxs = snap.transactions.filter { it.timestamp in start..end }
        val nonTransferPeriod = periodTxs.filter { !it.isTransfer && (it.type == "INCOME" || it.type == "EXPENSE") }

        val periodIncome = nonTransferPeriod.filter { it.type == "INCOME" }.sumOf { it.amount }
        val periodExpense = nonTransferPeriod.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalBalance = snap.wallets.sumOf { it.balance }

        val daysInPeriod = (DateUtils.daysBetween(start, end.coerceAtMost(now)) + 1).coerceAtLeast(1)
        val avgDailyExpense = periodExpense / daysInPeriod

        // Previous month comparison
        val prevKey = DateUtils.previousMonthYear(now)
        val (prevStart, prevEnd) = DateUtils.monthRangeForKey(prevKey)
        val prevTxs = snap.transactions.filter { !it.isTransfer && it.timestamp in prevStart..prevEnd }
        val prevMonthIncome = prevTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
        val prevMonthExpense = prevTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        // Category breakdown for current period expenses
        val catMap = snap.categories.associateBy { it.id }
        val expenseBreakdown = nonTransferPeriod
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId ?: -1L }
            .map { (catId, list) ->
                val cat = catMap[catId]
                val sum = list.sumOf { it.amount }
                CategoryBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Lainnya",
                    iconName = cat?.iconName ?: "lainnya",
                    colorHex = cat?.colorHex ?: "#64748B",
                    amount = sum,
                    percentage = if (periodExpense > 0L) (sum.toFloat() / periodExpense.toFloat()) * 100f else 0f
                )
            }
            .sortedByDescending { it.amount }

        // Last 6 months bars & cashflow trend & health score trend
        val last6Keys = DateUtils.lastNMonths(6, now)
        val monthlyBars = last6Keys.map { key ->
            val (mStart, mEnd) = DateUtils.monthRangeForKey(key)
            val mTxs = snap.transactions.filter { !it.isTransfer && it.timestamp in mStart..mEnd }
            val inc = mTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val exp = mTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            MonthlyBarPoint(
                label = DateUtils.formatShortMonth(mStart),
                income = inc,
                expense = exp
            )
        }
        val cashflowTrend = monthlyBars.map {
            CashflowPoint(label = it.label, net = it.income - it.expense)
        }
        val healthTrend = last6Keys.map { key ->
            val (mStart, mEnd) = DateUtils.monthRangeForKey(key)
            val mTxs = snap.transactions.filter { !it.isTransfer && it.timestamp in mStart..mEnd }
            val inc = mTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val exp = mTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val score = if (inc == 0L && exp == 0L) 0 else {
                val ratio = if (inc > 0L) exp.toDouble() / inc.toDouble() else 1.2
                ((1.15 - ratio).coerceIn(0.15, 1.0) * 100.0).toInt()
            }
            DateUtils.formatShortMonth(mStart) to score
        }

        val budgetStatuses = CalculateFinancialHealthUseCase.computeBudgetStatuses(
            budgets = snap.budgets,
            transactions = snap.transactions,
            categories = snap.categories,
            anchorEpoch = now
        )
        val overallBudget = budgetStatuses.firstOrNull { it.categoryId == null }
        val totalBudgetLimit = overallBudget?.limitAmount ?: budgetStatuses.sumOf { it.limitAmount }
        val totalBudgetSpent = overallBudget?.spentAmount ?: budgetStatuses.sumOf { it.spentAmount }

        val healthResult = healthUseCase(
            transactions = snap.transactions,
            wallets = snap.wallets,
            categories = snap.categories,
            budgets = snap.budgets,
            goals = snap.goals,
            debts = snap.debts,
            bills = snap.bills,
            profile = snap.profile
        )

        val alerts = alertsUseCase(
            wallets = snap.wallets,
            budgetStatuses = budgetStatuses,
            bills = snap.bills,
            goals = snap.goals,
            transactions = snap.transactions,
            profile = snap.profile
        )

        // Dispatch one gentle local notification for new critical alerts
        val topCritical = alerts.firstOrNull { it.severity == AlertSeverity.CRITICAL }
        if (topCritical != null && topCritical.id != lastAlertSignature && snap.transactions.isNotEmpty()) {
            lastAlertSignature = topCritical.id
            NotificationHelper.showNotification(
                context = appContext,
                notificationId = topCritical.id.hashCode(),
                title = topCritical.title,
                message = topCritical.message
            )
        }

        return PennyTrackUiState(
            isLoading = false,
            wallets = snap.wallets,
            categories = snap.categories,
            transactions = snap.transactions,
            periodTransactions = periodTxs,
            budgets = snap.budgets,
            budgetStatuses = budgetStatuses,
            goals = snap.goals,
            debts = snap.debts,
            bills = snap.bills,
            profile = snap.profile ?: FinancialProfileEntity(),
            periodRange = period,
            totalBalance = totalBalance,
            periodIncome = periodIncome,
            periodExpense = periodExpense,
            periodNet = periodIncome - periodExpense,
            prevMonthIncome = prevMonthIncome,
            prevMonthExpense = prevMonthExpense,
            averageDailyExpense = avgDailyExpense,
            totalSavingsInGoals = snap.goals.sumOf { it.currentAmount },
            totalBudgetLimit = totalBudgetLimit,
            totalBudgetSpent = totalBudgetSpent,
            expenseCategoryBreakdown = expenseBreakdown,
            monthlyBars = monthlyBars,
            cashflowTrend = cashflowTrend,
            healthTrend = healthTrend,
            healthResult = healthResult,
            alerts = alerts
        )
    }

    fun setPeriodFilter(filter: PeriodFilter) {
        _periodRange.value = _periodRange.value.copy(filter = filter)
    }

    fun setCustomDateRange(startEpoch: Long, endEpoch: Long) {
        _periodRange.value = PeriodRange(
            filter = PeriodFilter.CUSTOM,
            customStartEpoch = startEpoch.coerceAtMost(endEpoch),
            customEndEpoch = startEpoch.coerceAtLeast(endEpoch)
        )
    }

    fun saveTransaction(tx: TransactionEntity, isEdit: Boolean) {
        viewModelScope.launch {
            val result = if (isEdit) repository.updateTransaction(tx) else repository.addTransaction(tx)
            result.onSuccess {
                _toastEvents.emit(if (isEdit) "Transaksi diperbarui" else "Transaksi dicatat")
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal menyimpan transaksi")
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
                .onSuccess { _toastEvents.emit("Transaksi dihapus & saldo disesuaikan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menghapus transaksi") }
        }
    }

    fun transfer(sourceId: Long, destId: Long, amount: Long, title: String, notes: String) {
        viewModelScope.launch {
            repository.transferBetweenWallets(
                sourceWalletId = sourceId,
                destinationWalletId = destId,
                amount = amount,
                title = title,
                notes = notes,
                timestamp = System.currentTimeMillis()
            ).onSuccess {
                _toastEvents.emit("Transfer berhasil dicatat")
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal melakukan transfer")
            }
        }
    }

    fun saveWallet(wallet: WalletEntity) {
        viewModelScope.launch {
            repository.upsertWallet(wallet)
                .onSuccess { _toastEvents.emit("Dompet disimpan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menyimpan dompet") }
        }
    }

    fun archiveWallet(walletId: Long) {
        viewModelScope.launch {
            repository.archiveWallet(walletId)
                .onSuccess { _toastEvents.emit("Dompet diarsipkan") }
                .onFailure { _toastEvents.emit(it.message ?: "Tidak dapat mengarsipkan dompet") }
        }
    }

    fun saveBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.upsertBudget(budget)
                .onSuccess { _toastEvents.emit("Anggaran disimpan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menyimpan anggaran") }
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
                .onSuccess { _toastEvents.emit("Anggaran dihapus") }
        }
    }

    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.upsertGoal(goal)
                .onSuccess { _toastEvents.emit("Target tabungan disimpan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menyimpan target") }
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
                .onSuccess { _toastEvents.emit("Target tabungan dihapus") }
        }
    }

    fun contributeGoal(goalId: Long, walletId: Long, amount: Long) {
        viewModelScope.launch {
            repository.contributeToGoal(goalId, walletId, amount)
                .onSuccess { _toastEvents.emit("Setoran tabungan berhasil!") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menambah dana tabungan") }
        }
    }

    fun saveDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.upsertDebt(debt)
                .onSuccess { _toastEvents.emit("Catatan utang/piutang disimpan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menyimpan catatan") }
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
                .onSuccess { _toastEvents.emit("Catatan dihapus") }
        }
    }

    fun payDebt(debtId: Long, walletId: Long, amount: Long) {
        viewModelScope.launch {
            repository.payDebtOrCollect(debtId, walletId, amount)
                .onSuccess { _toastEvents.emit("Pembayaran tercatat & saldo diperbarui") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal mencatat pembayaran") }
        }
    }

    fun saveBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.upsertBill(bill)
                .onSuccess { _toastEvents.emit("Tagihan disimpan") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal menyimpan tagihan") }
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.deleteBill(bill)
                .onSuccess { _toastEvents.emit("Tagihan dihapus") }
        }
    }

    fun payBill(billId: Long, walletId: Long) {
        viewModelScope.launch {
            repository.payBill(billId, walletId)
                .onSuccess { _toastEvents.emit("Tagihan dibayar & dicatat sebagai pengeluaran") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal membayar tagihan") }
        }
    }

    fun updateProfile(profile: FinancialProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile)
            _toastEvents.emit("Pengaturan profil diperbarui")
        }
    }

    fun exportCsv(uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            CsvPdfExporter.writeCsvToUri(
                context = appContext,
                uri = uri,
                transactions = state.periodTransactions.ifEmpty { state.transactions },
                categories = state.categories,
                wallets = state.wallets
            ).onSuccess { count ->
                _toastEvents.emit("Berhasil ekspor CSV ($count transaksi)")
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal mengekspor CSV")
            }
        }
    }

    fun exportPdf(uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            CsvPdfExporter.writePdfToUri(
                context = appContext,
                uri = uri,
                periodLabel = state.periodRange.label(),
                totalBalance = state.totalBalance,
                totalIncome = state.periodIncome,
                totalExpense = state.periodExpense,
                health = state.healthResult,
                transactions = state.periodTransactions.ifEmpty { state.transactions },
                categories = state.categories,
                wallets = state.wallets
            ).onSuccess { count ->
                _toastEvents.emit("Berhasil ekspor PDF ($count transaksi)")
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal mengekspor PDF")
            }
        }
    }

    fun backupJson(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackupJson().onSuccess { json ->
                runCatching {
                    withContext(Dispatchers.IO) {
                        appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Tidak dapat membuka file tujuan")
                    }
                }.onSuccess {
                    _toastEvents.emit("Cadangan JSON berhasil disimpan secara lokal")
                }.onFailure {
                    _toastEvents.emit(it.message ?: "Gagal menulis file cadangan")
                }
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal membuat cadangan data")
            }
        }
    }

    fun restoreJson(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                    } ?: error("Tidak dapat membaca file cadangan")
                }
            }.onSuccess { json ->
                repository.restoreFromBackupJson(json)
                    .onSuccess { count -> _toastEvents.emit("Berhasil memulihkan $count data!") }
                    .onFailure { _toastEvents.emit(it.message ?: "Format file cadangan tidak valid") }
            }.onFailure {
                _toastEvents.emit(it.message ?: "Gagal membaca file")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllUserData()
                .onSuccess { _toastEvents.emit("Semua data transaksi telah direset") }
                .onFailure { _toastEvents.emit(it.message ?: "Gagal mereset data") }
        }
    }

    private data class QuadData(
        val wallets: List<WalletEntity>,
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val budgets: List<BudgetEntity>
    )

    private data class QuadData2(
        val goals: List<SavingsGoalEntity>,
        val debts: List<DebtEntity>,
        val bills: List<BillEntity>,
        val profile: FinancialProfileEntity?
    )
}
