package com.example.domain.usecase

import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.model.BudgetAlertLevel
import com.example.domain.model.BudgetStatusItem
import com.example.domain.model.FinancialHealthResult
import com.example.domain.model.HealthFactor
import com.example.domain.model.HealthStatus
import javax.inject.Inject
import kotlin.math.roundToInt

class CalculateFinancialHealthUseCase @Inject constructor() {

    operator fun invoke(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        debts: List<DebtEntity>,
        bills: List<BillEntity>,
        profile: FinancialProfileEntity?
    ): FinancialHealthResult {
        val now = System.currentTimeMillis()
        val nonTransferTxs = transactions.filter { !it.isTransfer && (it.type == "INCOME" || it.type == "EXPENSE") }

        val monthStart = DateUtils.startOfMonth(now)
        val monthEnd = DateUtils.endOfMonth(now)
        val prevMonthKey = DateUtils.previousMonthYear(now)
        val (prevStart, prevEnd) = DateUtils.monthRangeForKey(prevMonthKey)

        val currentMonthTxs = nonTransferTxs.filter { it.timestamp in monthStart..monthEnd }
        val prevMonthTxs = nonTransferTxs.filter { it.timestamp in prevStart..prevEnd }

        val monthIncome = currentMonthTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
        val monthExpense = currentMonthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val prevMonthExpense = prevMonthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalBalance = wallets.sumOf { it.balance }

        // Do not produce misleading scores when data is insufficient
        if (nonTransferTxs.size < 2 || (monthIncome == 0L && monthExpense == 0L)) {
            return FinancialHealthResult(
                status = HealthStatus.INSUFFICIENT_DATA,
                score = 0,
                summary = "Data belum cukup untuk menilai kesehatan keuanganmu secara akurat. Catat minimal 2 transaksi pemasukan atau pengeluaran pada bulan ini.",
                factors = emptyList(),
                recommendations = listOf(
                    "Catat pemasukan utama bulan ini (mis. Gaji atau Bisnis).",
                    "Catat pengeluaran harian secara rutin agar tren dapat dianalisis.",
                    "Tetapkan anggaran bulanan dan target dana darurat di menu Profil."
                )
            )
        }

        val recommendations = mutableListOf<String>()
        val factors = mutableListOf<HealthFactor>()

        // 1. Rasio Pengeluaran vs Pemasukan (Weight 25%)
        val expenseRatio = if (monthIncome > 0L) (monthExpense.toDouble() / monthIncome.toDouble()) else 1.5
        val ratioScore = when {
            monthIncome == 0L && monthExpense > 0L -> 15
            expenseRatio <= 0.50 -> 100
            expenseRatio <= 0.65 -> 88
            expenseRatio <= 0.80 -> 70
            expenseRatio <= 0.95 -> 48
            expenseRatio <= 1.00 -> 32
            else -> 15
        }
        val ratioPctText = if (monthIncome > 0L) "${(expenseRatio * 100).roundToInt()}%" else "Belum ada pemasukan"
        factors += HealthFactor(
            title = "Rasio Pengeluaran & Pemasukan",
            score = ratioScore,
            weightPercent = 25,
            valueText = ratioPctText,
            detail = "Pemasukan ${CurrencyFormatter.formatCompactIdr(monthIncome)} vs Pengeluaran ${CurrencyFormatter.formatCompactIdr(monthExpense)}",
            isGood = ratioScore >= 70
        )
        if (expenseRatio > 0.80) {
            recommendations += "Tekan rasio pengeluaran agar tidak melebihi 80% dari pemasukan bulan ini."
        }

        // 2. Persentase Tabungan (Weight 15%)
        val netSavings = monthIncome - monthExpense
        val goalSavedTotal = goals.sumOf { it.currentAmount }
        val savingsRate = if (monthIncome > 0L) (netSavings.toDouble() / monthIncome.toDouble()) * 100.0 else 0.0
        val savingsScore = when {
            savingsRate >= 25.0 -> 100
            savingsRate >= 20.0 -> 90
            savingsRate >= 10.0 -> 72
            savingsRate >= 5.0 -> 50
            savingsRate >= 0.0 -> 35
            else -> 15
        }
        factors += HealthFactor(
            title = "Persentase Tabungan",
            score = savingsScore,
            weightPercent = 15,
            valueText = if (monthIncome > 0L) "${savingsRate.roundToInt()}%" else "0%",
            detail = "Sisa arus kas bulan ini ${CurrencyFormatter.formatCompactIdr(netSavings)} • Akumulasi target ${CurrencyFormatter.formatCompactIdr(goalSavedTotal)}",
            isGood = savingsScore >= 70
        )
        if (savingsRate < 10.0) {
            recommendations += "Sisihkan minimal 10% pemasukan untuk tabungan atau tujuan keuangan."
        }

        // 3. Kepatuhan Anggaran (Weight 15%)
        val budgetItems = computeBudgetStatuses(budgets, transactions, categories, now)
        val budgetScore = if (budgetItems.isEmpty()) {
            60 // Neutral score when no budgets set yet
        } else {
            val avg = budgetItems.map { item ->
                when {
                    item.percentage <= 0.75f -> 100
                    item.percentage <= 0.90f -> 75
                    item.percentage <= 1.00f -> 50
                    else -> 20
                }
            }.average()
            avg.roundToInt()
        }
        val exceededBudgets = budgetItems.filter { it.percentage > 1f }
        val warningBudgets = budgetItems.filter { it.percentage in 0.75f..1f }
        factors += HealthFactor(
            title = "Sisa & Kepatuhan Anggaran",
            score = budgetScore,
            weightPercent = 15,
            valueText = if (budgetItems.isEmpty()) "Belum diatur" else "${budgetItems.count { it.percentage <= 1f }}/${budgetItems.size} aman",
            detail = if (exceededBudgets.isNotEmpty()) "${exceededBudgets.size} anggaran terlampaui" else "Penggunaan anggaran terkendali",
            isGood = budgetScore >= 70
        )
        if (exceededBudgets.isNotEmpty()) {
            recommendations += "Evaluasi anggaran yang terlampaui: ${exceededBudgets.joinToString { it.name }}."
        } else if (warningBudgets.isNotEmpty()) {
            recommendations += "Pertahankan disiplin pada anggaran mendekati batas: ${warningBudgets.first().name}."
        } else if (budgetItems.isEmpty()) {
            recommendations += "Buat anggaran bulanan per kategori di tab Anggaran untuk kontrol lebih baik."
        }

        // 4. Distribusi Kategori Pengeluaran (Weight 10%)
        val catMap = categories.associateBy { it.id }
        val spendingByCategory = currentMonthTxs
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId ?: -1L }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val topCategoryEntry = spendingByCategory.maxByOrNull { it.value }
        val topCategoryName = topCategoryEntry?.key?.let { catMap[it]?.name } ?: "Lainnya"
        val topCategoryShare = if (monthExpense > 0L && topCategoryEntry != null) {
            (topCategoryEntry.value.toDouble() / monthExpense.toDouble()) * 100.0
        } else 0.0
        val categoryScore = when {
            monthExpense == 0L -> 85
            topCategoryShare <= 35.0 -> 95
            topCategoryShare <= 50.0 -> 78
            topCategoryShare <= 65.0 -> 58
            else -> 38
        }
        factors += HealthFactor(
            title = "Distribusi Kategori",
            score = categoryScore,
            weightPercent = 10,
            valueText = if (monthExpense > 0L) "$topCategoryName (${topCategoryShare.roundToInt()}%)" else "Seimbang",
            detail = "Kategori pengeluaran terbesar mendominasi ${topCategoryShare.roundToInt()}% belanja bulan ini",
            isGood = categoryScore >= 70
        )
        if (topCategoryShare > 45.0 && monthExpense > 0L) {
            recommendations += "Kurangi porsi pengeluaran pada kategori $topCategoryName (${topCategoryShare.roundToInt()}% dari total belanja)."
        }

        // 5. Beban Utang & Cicilan (Weight 10%)
        val activeDebts = debts.filter { it.type == "DEBT" && !it.isPaidOff }
        val totalRemainingDebt = activeDebts.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
        val monthlyInstallment = activeDebts.sumOf { it.monthlyInstallment }
        val debtRatio = if (monthIncome > 0L) {
            (monthlyInstallment.toDouble() / monthIncome.toDouble()) * 100.0
        } else if (monthlyInstallment > 0L) 100.0 else 0.0
        val debtScore = when {
            totalRemainingDebt == 0L -> 100
            debtRatio <= 15.0 -> 88
            debtRatio <= 30.0 -> 68
            debtRatio <= 45.0 -> 42
            else -> 20
        }
        factors += HealthFactor(
            title = "Beban Utang & Cicilan",
            score = debtScore,
            weightPercent = 10,
            valueText = if (totalRemainingDebt == 0L) "Bebas utang" else "${debtRatio.roundToInt()}% / bln",
            detail = if (totalRemainingDebt == 0L) "Tidak ada utang aktif tercatat" else "Sisa utang ${CurrencyFormatter.formatCompactIdr(totalRemainingDebt)} • Cicilan ${CurrencyFormatter.formatCompactIdr(monthlyInstallment)}/bln",
            isGood = debtScore >= 70
        )
        if (debtRatio > 30.0) {
            recommendations += "Prioritaskan pelunasan utang berbunga tinggi agar cicilan maksimal 30% dari pemasukan."
        }

        // 6. Dana Darurat (Weight 10%)
        val efTarget = when {
            (profile?.emergencyFundTarget ?: 0L) > 0L -> profile!!.emergencyFundTarget
            monthExpense > 0L -> monthExpense * 6L
            else -> 0L
        }
        val efCurrent = (profile?.emergencyFundCurrent ?: 0L).coerceAtLeast(0L)
        val efCoverage = if (efTarget > 0L) (efCurrent.toDouble() / efTarget.toDouble()) * 100.0 else 0.0
        val efScore = when {
            efTarget == 0L -> 60
            efCoverage >= 100.0 -> 100
            efCoverage >= 66.0 -> 82
            efCoverage >= 33.0 -> 60
            efCoverage > 0.0 -> 38
            else -> 20
        }
        factors += HealthFactor(
            title = "Dana Darurat",
            score = efScore,
            weightPercent = 10,
            valueText = if (efTarget > 0L) "${efCoverage.roundToInt().coerceAtMost(999)}%" else "Belum diisi",
            detail = "Tersedia ${CurrencyFormatter.formatCompactIdr(efCurrent)} dari target ${CurrencyFormatter.formatCompactIdr(efTarget)}",
            isGood = efScore >= 70
        )
        if (efCoverage < 50.0) {
            recommendations += "Bangun dana darurat bertahap hingga minimal 3–6 kali pengeluaran bulanan."
        }

        // 7. Kesiapan Tagihan Mendatang (Weight 5%)
        val upcomingBills = bills.filter { !it.isPaidThisCycle && DateUtils.daysBetween(now, it.nextDueDateEpoch) <= 14 }
        val upcomingBillsTotal = upcomingBills.sumOf { it.amount }
        val billScore = when {
            upcomingBillsTotal == 0L -> 95
            totalBalance >= upcomingBillsTotal * 2L -> 100
            totalBalance >= upcomingBillsTotal -> 75
            else -> 30
        }
        factors += HealthFactor(
            title = "Tagihan Mendatang (14 Hari)",
            score = billScore,
            weightPercent = 5,
            valueText = if (upcomingBills.isEmpty()) "Tidak ada" else "${upcomingBills.size} tagihan",
            detail = "Total ${CurrencyFormatter.formatCompactIdr(upcomingBillsTotal)} dibanding saldo ${CurrencyFormatter.formatCompactIdr(totalBalance)}",
            isGood = billScore >= 70
        )
        if (upcomingBillsTotal > totalBalance) {
            recommendations += "Saldo belum cukup untuk tagihan 14 hari ke depan sebesar ${CurrencyFormatter.formatIdr(upcomingBillsTotal)}."
        }

        // 8. Tren Kondisi Keuangan Bulan Sebelumnya (Weight 10%)
        val expenseChangePct = if (prevMonthExpense > 0L) {
            ((monthExpense - prevMonthExpense).toDouble() / prevMonthExpense.toDouble()) * 100.0
        } else null
        val trendScore = when {
            expenseChangePct == null -> 65
            expenseChangePct <= -10.0 -> 100
            expenseChangePct <= 5.0 -> 82
            expenseChangePct <= 20.0 -> 60
            expenseChangePct <= 35.0 -> 40
            else -> 20
        }
        factors += HealthFactor(
            title = "Tren Pengeluaran vs Bulan Lalu",
            score = trendScore,
            weightPercent = 10,
            valueText = expenseChangePct?.let {
                val sign = if (it > 0) "+" else ""
                "$sign${it.roundToInt()}%"
            } ?: "Bulan pertama",
            detail = if (prevMonthExpense > 0L) {
                "Bulan lalu ${CurrencyFormatter.formatCompactIdr(prevMonthExpense)} → Bulan ini ${CurrencyFormatter.formatCompactIdr(monthExpense)}"
            } else {
                "Belum ada pembanding dari bulan sebelumnya"
            },
            isGood = trendScore >= 70
        )
        if (expenseChangePct != null && expenseChangePct > 15.0) {
            recommendations += "Pengeluaran meningkat ${expenseChangePct.roundToInt()}% dari bulan sebelumnya. Tinjau ulang belanja tidak rutin."
        }

        // Weighted total 0..100
        val totalScore = factors.sumOf { it.score * it.weightPercent } / 100

        val status = when {
            totalScore >= 75 -> HealthStatus.HEALTHY
            totalScore >= 50 -> HealthStatus.WARNING
            else -> HealthStatus.UNHEALTHY
        }

        val summary = buildString {
            append("Status keuanganmu: ${status.label} (Skor $totalScore/100). ")
            when (status) {
                HealthStatus.HEALTHY -> append("Arus kas dan kebiasaan finansialmu terkendali dengan baik.")
                HealthStatus.WARNING -> append("Terdapat beberapa area pengeluaran atau tabungan yang perlu diwaspadai.")
                HealthStatus.UNHEALTHY -> append("Arus kas sedang tertekan. Segera prioritaskan penghematan dan pengelolaan tagihan/utang.")
                HealthStatus.INSUFFICIENT_DATA -> Unit
            }
            if (expenseChangePct != null && expenseChangePct > 10.0) {
                append(" Pengeluaran bulan ini naik ${expenseChangePct.roundToInt()}% dibanding bulan lalu.")
            } else if (expenseChangePct != null && expenseChangePct < -5.0) {
                append(" Pengeluaran turun ${(-expenseChangePct).roundToInt()}% dibanding bulan lalu.")
            }
            if (monthExpense > 0L) {
                append(" Kategori $topCategoryName menjadi penyumbang terbesar.")
            }
        }

        if (recommendations.isEmpty()) {
            recommendations += "Pertahankan rasio tabungan minimal 20% setiap bulan."
            recommendations += "Evaluasi anggaran secara berkala agar tujuan keuangan tercapai lebih cepat."
        }

        return FinancialHealthResult(
            status = status,
            score = totalScore.coerceIn(0, 100),
            summary = summary,
            factors = factors,
            recommendations = recommendations.distinct().take(5),
            expenseChangePercent = expenseChangePct,
            savingsRatePercent = savingsRate,
            debtRatioPercent = debtRatio
        )
    }

    companion object {
        fun computeBudgetStatuses(
            budgets: List<BudgetEntity>,
            transactions: List<TransactionEntity>,
            categories: List<CategoryEntity>,
            anchorEpoch: Long = System.currentTimeMillis()
        ): List<BudgetStatusItem> {
            val catMap = categories.associateBy { it.id }
            val monthStart = DateUtils.startOfMonth(anchorEpoch)
            val monthEnd = DateUtils.endOfMonth(anchorEpoch)
            val weekStart = DateUtils.startOfWeek(anchorEpoch)
            val weekEnd = DateUtils.endOfWeek(anchorEpoch)

            return budgets.filter { it.isActive }.map { b ->
                val range = if (b.period == "WEEKLY") weekStart..weekEnd else monthStart..monthEnd
                val spent = transactions.filter { tx ->
                    !tx.isTransfer && tx.type == "EXPENSE" &&
                        tx.timestamp in range &&
                        (b.categoryId == null || tx.categoryId == b.categoryId)
                }.sumOf { it.amount }

                val pct = if (b.limitAmount > 0L) spent.toFloat() / b.limitAmount.toFloat() else 0f
                val level = when {
                    pct > 1.0f -> BudgetAlertLevel.EXCEEDED
                    pct >= 1.0f -> BudgetAlertLevel.DEPLETED_100
                    pct >= 0.90f -> BudgetAlertLevel.CRITICAL_90
                    pct >= 0.75f -> BudgetAlertLevel.WARNING_75
                    pct >= 0.50f -> BudgetAlertLevel.INFO_50
                    else -> BudgetAlertLevel.SAFE
                }
                val cat = b.categoryId?.let { catMap[it] }
                BudgetStatusItem(
                    budgetId = b.id,
                    name = b.name,
                    categoryId = b.categoryId,
                    categoryName = cat?.name ?: "Total Anggaran",
                    colorHex = cat?.colorHex ?: "#2563EB",
                    iconName = cat?.iconName ?: "tagihan",
                    limitAmount = b.limitAmount,
                    spentAmount = spent,
                    period = b.period,
                    percentage = pct,
                    alertLevel = level
                )
            }
        }
    }
}
