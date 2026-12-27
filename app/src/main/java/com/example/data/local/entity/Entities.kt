package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // TUNAI, BANK, DANA, GOPAY, OVO, SHOPEEPAY, LAINNYA
    val balance: Long = 0L,
    val colorHex: String = "#059669",
    val iconName: String = "wallet",
    val lowBalanceThreshold: Long = 100_000L,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // INCOME, EXPENSE
    val iconName: String,
    val colorHex: String,
    val isDefault: Boolean = true
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // INCOME, EXPENSE, TRANSFER
    val amount: Long,
    val title: String, // Sumber pemasukan / Nama pengeluaran / Judul transfer
    val categoryId: Long? = null,
    val description: String = "",
    val notes: String = "",
    val walletId: Long,
    val destinationWalletId: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isTransfer: Boolean = false,
    val referenceDebtId: Long? = null,
    val referenceBillId: Long? = null,
    val referenceGoalId: Long? = null
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null, // null means overall budget
    val name: String,
    val limitAmount: Long,
    val period: String = "MONTHLY", // MONTHLY, WEEKLY
    val monthYear: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Long,
    val currentAmount: Long = 0L,
    val deadlineEpoch: Long,
    val colorHex: String = "#059669",
    val iconName: String = "savings",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // DEBT (Utang saya), RECEIVABLE (Piutang)
    val counterpartyName: String,
    val totalAmount: Long,
    val paidAmount: Long = 0L,
    val monthlyInstallment: Long = 0L,
    val dueDateEpoch: Long,
    val description: String = "",
    val isPaidOff: Boolean = false,
    val reminderEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Long,
    val categoryId: Long? = null,
    val nextDueDateEpoch: Long,
    val isRecurring: Boolean = true,
    val cycle: String = "MONTHLY", // MONTHLY, WEEKLY, YEARLY
    val isPaidThisCycle: Boolean = false,
    val lastPaidEpoch: Long? = null,
    val reminderDaysBefore: Int = 3,
    val walletId: Long? = null
)

@Entity(tableName = "financial_profile")
data class FinancialProfileEntity(
    @PrimaryKey val id: Int = 1,
    val userName: String = "Pengguna PennyTrack",
    val monthlyIncomeTarget: Long = 0L,
    val emergencyFundTarget: Long = 0L,
    val emergencyFundCurrent: Long = 0L,
    val dailyReminderEnabled: Boolean = true,
    val budgetAlertEnabled: Boolean = true,
    val billReminderEnabled: Boolean = true,
    val lowBalanceAlertEnabled: Boolean = true,
    val darkModePreference: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val updatedAt: Long = System.currentTimeMillis()
)
