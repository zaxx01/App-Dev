package com.example.domain.model

enum class PeriodFilter(val label: String) {
    TODAY("Hari ini"),
    THIS_WEEK("Minggu ini"),
    THIS_MONTH("Bulan ini"),
    THIS_YEAR("Tahun ini"),
    CUSTOM("Kustom")
}

enum class TransactionType(val key: String, val label: String) {
    INCOME("INCOME", "Pemasukan"),
    EXPENSE("EXPENSE", "Pengeluaran"),
    TRANSFER("TRANSFER", "Transfer")
}

enum class HealthStatus(val label: String) {
    HEALTHY("SEHAT"),
    WARNING("WASPADA"),
    UNHEALTHY("TIDAK SEHAT"),
    INSUFFICIENT_DATA("DATA BELUM CUKUP")
}

data class HealthFactor(
    val title: String,
    val score: Int,
    val weightPercent: Int,
    val valueText: String,
    val detail: String,
    val isGood: Boolean
)

data class FinancialHealthResult(
    val status: HealthStatus,
    val score: Int,
    val summary: String,
    val factors: List<HealthFactor>,
    val recommendations: List<String>,
    val expenseChangePercent: Double? = null,
    val savingsRatePercent: Double? = null,
    val debtRatioPercent: Double? = null
)

data class CategoryBreakdown(
    val categoryId: Long,
    val categoryName: String,
    val iconName: String,
    val colorHex: String,
    val amount: Long,
    val percentage: Float
)

data class MonthlyBarPoint(
    val label: String,
    val income: Long,
    val expense: Long
)

data class CashflowPoint(
    val label: String,
    val net: Long
)

data class BudgetStatusItem(
    val budgetId: Long,
    val name: String,
    val categoryId: Long?,
    val categoryName: String,
    val colorHex: String,
    val iconName: String,
    val limitAmount: Long,
    val spentAmount: Long,
    val period: String,
    val percentage: Float,
    val alertLevel: BudgetAlertLevel
)

enum class BudgetAlertLevel(val label: String) {
    SAFE("Aman"),
    INFO_50("50%+ Terpakai"),
    WARNING_75("Peringatan 75%+"),
    CRITICAL_90("Hampir Habis 90%+"),
    DEPLETED_100("Anggaran Habis"),
    EXCEEDED("Melebihi Anggaran")
}

enum class AlertSeverity {
    INFO, WARNING, CRITICAL, SUCCESS
}

data class AppAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity,
    val category: String
)

data class BackupPayload(
    val rawJson: String,
    val recordCount: Int
)
