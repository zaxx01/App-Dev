package com.example.domain.usecase

import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.model.AlertSeverity
import com.example.domain.model.AppAlert
import com.example.domain.model.BudgetAlertLevel
import com.example.domain.model.BudgetStatusItem
import javax.inject.Inject
import kotlin.math.roundToInt

class EvaluateAlertsUseCase @Inject constructor() {

    operator fun invoke(
        wallets: List<WalletEntity>,
        budgetStatuses: List<BudgetStatusItem>,
        bills: List<BillEntity>,
        goals: List<SavingsGoalEntity>,
        transactions: List<TransactionEntity>,
        profile: FinancialProfileEntity?
    ): List<AppAlert> {
        val alerts = mutableListOf<AppAlert>()
        val now = System.currentTimeMillis()

        // 1. Budget alerts (50%, 75%, 90%, 100%, >100%)
        if (profile?.budgetAlertEnabled != false) {
            budgetStatuses.forEach { b ->
                val pct = (b.percentage * 100).roundToInt()
                when (b.alertLevel) {
                    BudgetAlertLevel.EXCEEDED -> alerts += AppAlert(
                        id = "budget_exc_${b.budgetId}",
                        title = "Anggaran Terlampaui: ${b.name}",
                        message = "Penggunaan mencapai $pct% (${CurrencyFormatter.formatIdr(b.spentAmount)} / ${CurrencyFormatter.formatIdr(b.limitAmount)}).",
                        severity = AlertSeverity.CRITICAL,
                        category = "Anggaran"
                    )
                    BudgetAlertLevel.DEPLETED_100 -> alerts += AppAlert(
                        id = "budget_100_${b.budgetId}",
                        title = "Anggaran Habis: ${b.name}",
                        message = "Seluruh batas anggaran sebesar ${CurrencyFormatter.formatIdr(b.limitAmount)} telah digunakan.",
                        severity = AlertSeverity.CRITICAL,
                        category = "Anggaran"
                    )
                    BudgetAlertLevel.CRITICAL_90 -> alerts += AppAlert(
                        id = "budget_90_${b.budgetId}",
                        title = "Peringatan Serius: ${b.name}",
                        message = "Anggaran sudah terpakai $pct%. Hati-hati sebelum melakukan pengeluaran baru.",
                        severity = AlertSeverity.CRITICAL,
                        category = "Anggaran"
                    )
                    BudgetAlertLevel.WARNING_75 -> alerts += AppAlert(
                        id = "budget_75_${b.budgetId}",
                        title = "Peringatan Anggaran: ${b.name}",
                        message = "Anggaran telah mencapai $pct% dari batas ${CurrencyFormatter.formatIdr(b.limitAmount)}.",
                        severity = AlertSeverity.WARNING,
                        category = "Anggaran"
                    )
                    BudgetAlertLevel.INFO_50 -> alerts += AppAlert(
                        id = "budget_50_${b.budgetId}",
                        title = "Info Anggaran: ${b.name}",
                        message = "Penggunaan anggaran saat ini sudah $pct%.",
                        severity = AlertSeverity.INFO,
                        category = "Anggaran"
                    )
                    BudgetAlertLevel.SAFE -> Unit
                }
            }
        }

        // 2. Upcoming or overdue bills
        if (profile?.billReminderEnabled != false) {
            bills.filter { !it.isPaidThisCycle }.forEach { bill ->
                val daysLeft = DateUtils.daysBetween(now, bill.nextDueDateEpoch)
                if (daysLeft < 0) {
                    alerts += AppAlert(
                        id = "bill_over_${bill.id}",
                        title = "Tagihan Terlambat: ${bill.name}",
                        message = "Jatuh tempo ${-daysLeft} hari lalu sebesar ${CurrencyFormatter.formatIdr(bill.amount)}.",
                        severity = AlertSeverity.CRITICAL,
                        category = "Tagihan"
                    )
                } else if (daysLeft <= bill.reminderDaysBefore) {
                    alerts += AppAlert(
                        id = "bill_due_${bill.id}",
                        title = "Tagihan Mendekati Jatuh Tempo",
                        message = "${bill.name} sebesar ${CurrencyFormatter.formatIdr(bill.amount)} jatuh tempo ${if (daysLeft == 0) "hari ini" else "dalam $daysLeft hari"}.",
                        severity = AlertSeverity.WARNING,
                        category = "Tagihan"
                    )
                }
            }
        }

        // 3. Low wallet balances (only if wallet has been used or user configured > 0)
        if (profile?.lowBalanceAlertEnabled != false && transactions.isNotEmpty()) {
            wallets.filter { it.balance <= it.lowBalanceThreshold && it.lowBalanceThreshold > 0L }.forEach { w ->
                alerts += AppAlert(
                    id = "wallet_low_${w.id}",
                    title = "Saldo Menipis: ${w.name}",
                    message = "Saldo saat ini ${CurrencyFormatter.formatIdr(w.balance)} (batas minimum ${CurrencyFormatter.formatIdr(w.lowBalanceThreshold)}).",
                    severity = AlertSeverity.WARNING,
                    category = "Dompet"
                )
            }
        }

        // 4. Savings goal completed
        goals.filter { it.isCompleted }.forEach { g ->
            alerts += AppAlert(
                id = "goal_done_${g.id}",
                title = "Target Tabungan Tercapai!",
                message = "Selamat, target ${g.name} sebesar ${CurrencyFormatter.formatIdr(g.targetAmount)} telah terpenuhi.",
                severity = AlertSeverity.SUCCESS,
                category = "Tabungan"
            )
        }

        // 5. Daily expense logging reminder
        val todayStart = DateUtils.startOfDay(now)
        val loggedToday = transactions.any { it.timestamp >= todayStart }
        if (profile?.dailyReminderEnabled != false && !loggedToday) {
            alerts += AppAlert(
                id = "daily_log_reminder",
                title = "Pengingat Catat Harian",
                message = "Belum ada transaksi tercatat hari ini. Luangkan 1 menit untuk mencatat arus kasmu.",
                severity = AlertSeverity.INFO,
                category = "Pengingat"
            )
        }

        return alerts.sortedBy {
            when (it.severity) {
                AlertSeverity.CRITICAL -> 0
                AlertSeverity.WARNING -> 1
                AlertSeverity.SUCCESS -> 2
                AlertSeverity.INFO -> 3
            }
        }
    }
}
