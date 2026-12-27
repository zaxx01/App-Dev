package com.example.domain.repository

import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

interface FinanceRepository {
    val wallets: Flow<List<WalletEntity>>
    val categories: Flow<List<CategoryEntity>>
    val transactions: Flow<List<TransactionEntity>>
    val budgets: Flow<List<BudgetEntity>>
    val savingsGoals: Flow<List<SavingsGoalEntity>>
    val debts: Flow<List<DebtEntity>>
    val bills: Flow<List<BillEntity>>
    val profile: Flow<FinancialProfileEntity?>

    suspend fun ensureDefaultsInitialized()

    // Atomic financial transactions
    suspend fun addTransaction(tx: TransactionEntity): Result<Long>
    suspend fun updateTransaction(tx: TransactionEntity): Result<Unit>
    suspend fun deleteTransaction(tx: TransactionEntity): Result<Unit>
    suspend fun transferBetweenWallets(
        sourceWalletId: Long,
        destinationWalletId: Long,
        amount: Long,
        title: String,
        notes: String,
        timestamp: Long
    ): Result<Long>

    // Wallets
    suspend fun upsertWallet(wallet: WalletEntity): Result<Long>
    suspend fun archiveWallet(walletId: Long): Result<Unit>

    // Categories
    suspend fun addCategory(category: CategoryEntity): Result<Long>

    // Budgets
    suspend fun upsertBudget(budget: BudgetEntity): Result<Long>
    suspend fun deleteBudget(budget: BudgetEntity): Result<Unit>

    // Savings Goals
    suspend fun upsertGoal(goal: SavingsGoalEntity): Result<Long>
    suspend fun deleteGoal(goal: SavingsGoalEntity): Result<Unit>
    suspend fun contributeToGoal(goalId: Long, walletId: Long, amount: Long): Result<Unit>

    // Debts & Receivables
    suspend fun upsertDebt(debt: DebtEntity): Result<Long>
    suspend fun deleteDebt(debt: DebtEntity): Result<Unit>
    suspend fun payDebtOrCollect(debtId: Long, walletId: Long, amount: Long): Result<Unit>

    // Bills
    suspend fun upsertBill(bill: BillEntity): Result<Long>
    suspend fun deleteBill(bill: BillEntity): Result<Unit>
    suspend fun payBill(billId: Long, walletId: Long): Result<Unit>

    // Profile & preferences
    suspend fun updateProfile(profile: FinancialProfileEntity)

    // Backup & Restore (local JSON, privacy-first)
    suspend fun exportBackupJson(): Result<String>
    suspend fun restoreFromBackupJson(json: String): Result<Int>
    suspend fun clearAllUserData(): Result<Unit>
}
