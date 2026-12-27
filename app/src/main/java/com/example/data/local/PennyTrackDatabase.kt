package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.BillDao
import com.example.data.local.dao.BudgetDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.DebtDao
import com.example.data.local.dao.FinancialProfileDao
import com.example.data.local.dao.SavingsGoalDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        DebtEntity::class,
        BillEntity::class,
        FinancialProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PennyTrackDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun debtDao(): DebtDao
    abstract fun billDao(): BillDao
    abstract fun financialProfileDao(): FinancialProfileDao

    companion object {
        const val DATABASE_NAME = "pennytrack.db"

        // Migration template registered for safe forward schema upgrades
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Ready for future schema additions without losing user data
            }
        }

        val DEFAULT_CATEGORIES = listOf(
            // Income Categories
            CategoryEntity(name = "Gaji", type = "INCOME", iconName = "gaji", colorHex = "#059669"),
            CategoryEntity(name = "Bisnis", type = "INCOME", iconName = "bisnis", colorHex = "#0891B2"),
            CategoryEntity(name = "Freelance", type = "INCOME", iconName = "freelance", colorHex = "#2563EB"),
            CategoryEntity(name = "Hadiah", type = "INCOME", iconName = "hadiah", colorHex = "#DB2777"),
            CategoryEntity(name = "Investasi", type = "INCOME", iconName = "investasi", colorHex = "#7C3AED"),
            CategoryEntity(name = "Bonus", type = "INCOME", iconName = "bonus", colorHex = "#D97706"),
            CategoryEntity(name = "Lainnya", type = "INCOME", iconName = "lainnya", colorHex = "#64748B"),

            // Expense Categories
            CategoryEntity(name = "Makanan", type = "EXPENSE", iconName = "makanan", colorHex = "#EA580C"),
            CategoryEntity(name = "Transportasi", type = "EXPENSE", iconName = "transportasi", colorHex = "#2563EB"),
            CategoryEntity(name = "Belanja", type = "EXPENSE", iconName = "belanja", colorHex = "#DB2777"),
            CategoryEntity(name = "Pendidikan", type = "EXPENSE", iconName = "pendidikan", colorHex = "#4F46E5"),
            CategoryEntity(name = "Hiburan", type = "EXPENSE", iconName = "hiburan", colorHex = "#9333EA"),
            CategoryEntity(name = "Kesehatan", type = "EXPENSE", iconName = "kesehatan", colorHex = "#DC2626"),
            CategoryEntity(name = "Tagihan", type = "EXPENSE", iconName = "tagihan", colorHex = "#0891B2"),
            CategoryEntity(name = "Kebutuhan Pribadi", type = "EXPENSE", iconName = "kebutuhan pribadi", colorHex = "#059669"),
            CategoryEntity(name = "Langganan", type = "EXPENSE", iconName = "langganan", colorHex = "#D97706"),
            CategoryEntity(name = "Lainnya", type = "EXPENSE", iconName = "lainnya", colorHex = "#64748B")
        )
    }
}
