package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.DateUtils
import com.example.data.local.PennyTrackDatabase
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.FinancialProfileEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.repository.FinanceRepository
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanceRepositoryImpl @Inject constructor(
    private val db: PennyTrackDatabase
) : FinanceRepository {

    private val walletDao = db.walletDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val goalDao = db.savingsGoalDao()
    private val debtDao = db.debtDao()
    private val billDao = db.billDao()
    private val profileDao = db.financialProfileDao()

    override val wallets: Flow<List<WalletEntity>> = walletDao.observeWallets()
    override val categories: Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    override val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    override val budgets: Flow<List<BudgetEntity>> = budgetDao.observeActiveBudgets()
    override val savingsGoals: Flow<List<SavingsGoalEntity>> = goalDao.observeGoals()
    override val debts: Flow<List<DebtEntity>> = debtDao.observeDebts()
    override val bills: Flow<List<BillEntity>> = billDao.observeBills()
    override val profile: Flow<FinancialProfileEntity?> = profileDao.observeProfile()

    override suspend fun ensureDefaultsInitialized() {
        db.withTransaction {
            if (categoryDao.count() == 0) {
                categoryDao.insertAll(PennyTrackDatabase.DEFAULT_CATEGORIES)
            }
            if (walletDao.getAllWalletsOnce().isEmpty()) {
                walletDao.insertWallet(
                    WalletEntity(
                        name = "Uang Tunai",
                        type = "TUNAI",
                        balance = 0L,
                        colorHex = "#059669",
                        iconName = "tunai",
                        lowBalanceThreshold = 100_000L
                    )
                )
            }
            if (profileDao.getProfileOnce() == null) {
                profileDao.upsert(FinancialProfileEntity())
            }
        }
    }

    override suspend fun addTransaction(tx: TransactionEntity): Result<Long> = runCatching {
        require(tx.amount > 0L) { "Nominal harus lebih besar dari Rp0" }
        require(tx.title.isNotBlank()) { "Judul transaksi tidak boleh kosong" }

        db.withTransaction {
            // Prevent accidental rapid duplicate submission (same payload within 3 seconds)
            val duplicateCount = transactionDao.countRecentDuplicate(
                type = tx.type,
                amount = tx.amount,
                walletId = tx.walletId,
                title = tx.title.trim(),
                sinceTimestamp = tx.timestamp - 3_000L
            )
            if (duplicateCount > 0) {
                error("Transaksi serupa baru saja dicatat. Mohon periksa riwayat.")
            }

            val insertedId = transactionDao.insert(tx.copy(title = tx.title.trim()))
            when (tx.type) {
                "INCOME" -> walletDao.adjustBalance(tx.walletId, tx.amount)
                "EXPENSE" -> walletDao.adjustBalance(tx.walletId, -tx.amount)
                "TRANSFER" -> {
                    val dest = tx.destinationWalletId ?: error("Dompet tujuan wajib dipilih")
                    require(dest != tx.walletId) { "Dompet asal dan tujuan tidak boleh sama" }
                    walletDao.adjustBalance(tx.walletId, -tx.amount)
                    walletDao.adjustBalance(dest, tx.amount)
                }
            }
            insertedId
        }
    }

    override suspend fun updateTransaction(tx: TransactionEntity): Result<Unit> = runCatching {
        require(tx.amount > 0L) { "Nominal harus lebih besar dari Rp0" }
        require(tx.title.isNotBlank()) { "Judul transaksi tidak boleh kosong" }

        db.withTransaction {
            val old = transactionDao.getById(tx.id) ?: error("Transaksi tidak ditemukan")
            // Revert old balance impact
            revertTransactionBalance(old)
            // Apply new balance impact
            when (tx.type) {
                "INCOME" -> walletDao.adjustBalance(tx.walletId, tx.amount)
                "EXPENSE" -> walletDao.adjustBalance(tx.walletId, -tx.amount)
                "TRANSFER" -> {
                    val dest = tx.destinationWalletId ?: error("Dompet tujuan wajib dipilih")
                    require(dest != tx.walletId) { "Dompet asal dan tujuan tidak boleh sama" }
                    walletDao.adjustBalance(tx.walletId, -tx.amount)
                    walletDao.adjustBalance(dest, tx.amount)
                }
            }
            transactionDao.update(tx.copy(title = tx.title.trim()))
        }
    }

    override suspend fun deleteTransaction(tx: TransactionEntity): Result<Unit> = runCatching {
        db.withTransaction {
            val current = transactionDao.getById(tx.id) ?: return@withTransaction
            revertTransactionBalance(current)
            transactionDao.delete(current)
        }
    }

    private suspend fun revertTransactionBalance(tx: TransactionEntity) {
        when (tx.type) {
            "INCOME" -> walletDao.adjustBalance(tx.walletId, -tx.amount)
            "EXPENSE" -> walletDao.adjustBalance(tx.walletId, tx.amount)
            "TRANSFER" -> {
                walletDao.adjustBalance(tx.walletId, tx.amount)
                tx.destinationWalletId?.let { dest ->
                    walletDao.adjustBalance(dest, -tx.amount)
                }
            }
        }
    }

    override suspend fun transferBetweenWallets(
        sourceWalletId: Long,
        destinationWalletId: Long,
        amount: Long,
        title: String,
        notes: String,
        timestamp: Long
    ): Result<Long> = runCatching {
        require(amount > 0L) { "Nominal transfer harus lebih dari Rp0" }
        require(sourceWalletId != destinationWalletId) { "Dompet asal dan tujuan harus berbeda" }

        db.withTransaction {
            val source = walletDao.getWalletById(sourceWalletId) ?: error("Dompet asal tidak ditemukan")
            val dest = walletDao.getWalletById(destinationWalletId) ?: error("Dompet tujuan tidak ditemukan")

            val label = title.ifBlank { "Transfer ${source.name} → ${dest.name}" }
            walletDao.adjustBalance(sourceWalletId, -amount)
            walletDao.adjustBalance(destinationWalletId, amount)

            transactionDao.insert(
                TransactionEntity(
                    type = "TRANSFER",
                    amount = amount,
                    title = label,
                    description = "Perpindahan saldo dari ${source.name} ke ${dest.name}",
                    notes = notes.trim(),
                    walletId = sourceWalletId,
                    destinationWalletId = destinationWalletId,
                    timestamp = timestamp,
                    isTransfer = true
                )
            )
        }
    }

    override suspend fun upsertWallet(wallet: WalletEntity): Result<Long> = runCatching {
        require(wallet.name.isNotBlank()) { "Nama dompet wajib diisi" }
        if (wallet.id == 0L) {
            walletDao.insertWallet(wallet.copy(name = wallet.name.trim()))
        } else {
            walletDao.updateWallet(wallet.copy(name = wallet.name.trim()))
            wallet.id
        }
    }

    override suspend fun archiveWallet(walletId: Long): Result<Unit> = runCatching {
        val activeWallets = walletDao.getAllWalletsOnce().filter { !it.isArchived }
        require(activeWallets.size > 1) { "Minimal harus ada satu dompet aktif" }
        walletDao.archiveWallet(walletId)
    }

    override suspend fun addCategory(category: CategoryEntity): Result<Long> = runCatching {
        require(category.name.isNotBlank()) { "Nama kategori wajib diisi" }
        categoryDao.insert(category.copy(name = category.name.trim()))
    }

    override suspend fun upsertBudget(budget: BudgetEntity): Result<Long> = runCatching {
        require(budget.limitAmount > 0L) { "Batas anggaran harus lebih dari Rp0" }
        require(budget.name.isNotBlank()) { "Nama anggaran wajib diisi" }
        if (budget.id == 0L) {
            budgetDao.insert(budget.copy(name = budget.name.trim()))
        } else {
            budgetDao.update(budget.copy(name = budget.name.trim()))
            budget.id
        }
    }

    override suspend fun deleteBudget(budget: BudgetEntity): Result<Unit> = runCatching {
        budgetDao.delete(budget)
    }

    override suspend fun upsertGoal(goal: SavingsGoalEntity): Result<Long> = runCatching {
        require(goal.name.isNotBlank()) { "Nama target wajib diisi" }
        require(goal.targetAmount > 0L) { "Nominal target harus lebih dari Rp0" }
        val completed = goal.currentAmount >= goal.targetAmount
        if (goal.id == 0L) {
            goalDao.insert(goal.copy(name = goal.name.trim(), isCompleted = completed))
        } else {
            goalDao.update(goal.copy(name = goal.name.trim(), isCompleted = completed))
            goal.id
        }
    }

    override suspend fun deleteGoal(goal: SavingsGoalEntity): Result<Unit> = runCatching {
        goalDao.delete(goal)
    }

    override suspend fun contributeToGoal(goalId: Long, walletId: Long, amount: Long): Result<Unit> = runCatching {
        require(amount > 0L) { "Nominal setoran tabungan harus lebih dari Rp0" }
        db.withTransaction {
            val goal = goalDao.getById(goalId) ?: error("Target tabungan tidak ditemukan")
            val wallet = walletDao.getWalletById(walletId) ?: error("Dompet tidak ditemukan")

            val newAmount = goal.currentAmount + amount
            val completed = newAmount >= goal.targetAmount
            goalDao.update(goal.copy(currentAmount = newAmount, isCompleted = completed))
            walletDao.adjustBalance(walletId, -amount)

            // Record as TRANSFER/tabungan so it deducts liquid wallet without inflating regular expenses
            transactionDao.insert(
                TransactionEntity(
                    type = "TRANSFER",
                    amount = amount,
                    title = "Tabungan: ${goal.name}",
                    description = "Alokasi tabungan dari ${wallet.name} ke target ${goal.name}",
                    notes = if (completed) "Target tercapai!" else "Setoran target tabungan",
                    walletId = walletId,
                    destinationWalletId = null,
                    timestamp = System.currentTimeMillis(),
                    isTransfer = true,
                    referenceGoalId = goalId
                )
            )
        }
    }

    override suspend fun upsertDebt(debt: DebtEntity): Result<Long> = runCatching {
        require(debt.counterpartyName.isNotBlank()) { "Nama pihak wajib diisi" }
        require(debt.totalAmount > 0L) { "Total nominal harus lebih dari Rp0" }
        val paidOff = debt.paidAmount >= debt.totalAmount
        if (debt.id == 0L) {
            debtDao.insert(debt.copy(counterpartyName = debt.counterpartyName.trim(), isPaidOff = paidOff))
        } else {
            debtDao.update(debt.copy(counterpartyName = debt.counterpartyName.trim(), isPaidOff = paidOff))
            debt.id
        }
    }

    override suspend fun deleteDebt(debt: DebtEntity): Result<Unit> = runCatching {
        debtDao.delete(debt)
    }

    override suspend fun payDebtOrCollect(debtId: Long, walletId: Long, amount: Long): Result<Unit> = runCatching {
        require(amount > 0L) { "Nominal pembayaran harus lebih dari Rp0" }
        db.withTransaction {
            val debt = debtDao.getById(debtId) ?: error("Catatan utang/piutang tidak ditemukan")
            val wallet = walletDao.getWalletById(walletId) ?: error("Dompet tidak ditemukan")

            val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
            val actualAmount = amount.coerceAtMost(if (remaining > 0L) remaining else amount)
            val newPaid = debt.paidAmount + actualAmount
            val paidOff = newPaid >= debt.totalAmount

            debtDao.update(debt.copy(paidAmount = newPaid, isPaidOff = paidOff))

            val isDebtPayment = debt.type == "DEBT"
            val txType = if (isDebtPayment) "EXPENSE" else "INCOME"
            val categoryMatch = categoryDao.getAllOnce().firstOrNull {
                it.type == txType && (
                    if (isDebtPayment) it.name.equals("Tagihan", ignoreCase = true)
                    else it.name.equals("Lainnya", ignoreCase = true)
                )
            }

            if (isDebtPayment) {
                walletDao.adjustBalance(walletId, -actualAmount)
            } else {
                walletDao.adjustBalance(walletId, actualAmount)
            }

            transactionDao.insert(
                TransactionEntity(
                    type = txType,
                    amount = actualAmount,
                    title = if (isDebtPayment) "Bayar Utang: ${debt.counterpartyName}" else "Terima Piutang: ${debt.counterpartyName}",
                    categoryId = categoryMatch?.id,
                    description = "Integrasi otomatis dengan dompet ${wallet.name}",
                    notes = if (paidOff) "Status: Lunas" else "Cicilan / pembayaran sebagian",
                    walletId = walletId,
                    timestamp = System.currentTimeMillis(),
                    isTransfer = false,
                    referenceDebtId = debtId
                )
            )
        }
    }

    override suspend fun upsertBill(bill: BillEntity): Result<Long> = runCatching {
        require(bill.name.isNotBlank()) { "Nama tagihan wajib diisi" }
        require(bill.amount > 0L) { "Nominal tagihan harus lebih dari Rp0" }
        if (bill.id == 0L) {
            billDao.insert(bill.copy(name = bill.name.trim()))
        } else {
            billDao.update(bill.copy(name = bill.name.trim()))
            bill.id
        }
    }

    override suspend fun deleteBill(bill: BillEntity): Result<Unit> = runCatching {
        billDao.delete(bill)
    }

    override suspend fun payBill(billId: Long, walletId: Long): Result<Unit> = runCatching {
        db.withTransaction {
            val bill = billDao.getById(billId) ?: error("Tagihan tidak ditemukan")
            val wallet = walletDao.getWalletById(walletId) ?: error("Dompet tidak ditemukan")

            val tagihanCategory = bill.categoryId ?: categoryDao.getAllOnce()
                .firstOrNull { it.type == "EXPENSE" && it.name.equals("Tagihan", ignoreCase = true) }?.id

            walletDao.adjustBalance(walletId, -bill.amount)
            transactionDao.insert(
                TransactionEntity(
                    type = "EXPENSE",
                    amount = bill.amount,
                    title = "Tagihan: ${bill.name}",
                    categoryId = tagihanCategory,
                    description = "Pembayaran tagihan rutin melalui ${wallet.name}",
                    notes = "Siklus: ${bill.cycle}",
                    walletId = walletId,
                    timestamp = System.currentTimeMillis(),
                    isTransfer = false,
                    referenceBillId = billId
                )
            )

            val updatedBill = if (bill.isRecurring) {
                bill.copy(
                    nextDueDateEpoch = DateUtils.nextDueDate(bill.nextDueDateEpoch, bill.cycle),
                    lastPaidEpoch = System.currentTimeMillis(),
                    isPaidThisCycle = false,
                    walletId = walletId
                )
            } else {
                bill.copy(
                    isPaidThisCycle = true,
                    lastPaidEpoch = System.currentTimeMillis(),
                    walletId = walletId
                )
            }
            billDao.update(updatedBill)
        }
    }

    override suspend fun updateProfile(profile: FinancialProfileEntity) {
        profileDao.upsert(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    override suspend fun exportBackupJson(): Result<String> = runCatching {
        val root = JSONObject()
        root.put("app", "PennyTrack")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val walletsJson = JSONArray()
        walletDao.getAllWalletsOnce().forEach { w ->
            walletsJson.put(
                JSONObject().apply {
                    put("id", w.id); put("name", w.name); put("type", w.type)
                    put("balance", w.balance); put("colorHex", w.colorHex); put("iconName", w.iconName)
                    put("lowBalanceThreshold", w.lowBalanceThreshold); put("createdAt", w.createdAt)
                    put("isArchived", w.isArchived)
                }
            )
        }
        root.put("wallets", walletsJson)

        val catsJson = JSONArray()
        categoryDao.getAllOnce().forEach { c ->
            catsJson.put(
                JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("type", c.type)
                    put("iconName", c.iconName); put("colorHex", c.colorHex); put("isDefault", c.isDefault)
                }
            )
        }
        root.put("categories", catsJson)

        val txsJson = JSONArray()
        transactionDao.getAllOnce().forEach { t ->
            txsJson.put(
                JSONObject().apply {
                    put("id", t.id); put("type", t.type); put("amount", t.amount)
                    put("title", t.title); put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("description", t.description); put("notes", t.notes)
                    put("walletId", t.walletId); put("destinationWalletId", t.destinationWalletId ?: JSONObject.NULL)
                    put("timestamp", t.timestamp); put("isTransfer", t.isTransfer)
                    put("referenceDebtId", t.referenceDebtId ?: JSONObject.NULL)
                    put("referenceBillId", t.referenceBillId ?: JSONObject.NULL)
                    put("referenceGoalId", t.referenceGoalId ?: JSONObject.NULL)
                }
            )
        }
        root.put("transactions", txsJson)

        val budgetsJson = JSONArray()
        budgetDao.getAllOnce().forEach { b ->
            budgetsJson.put(
                JSONObject().apply {
                    put("id", b.id); put("categoryId", b.categoryId ?: JSONObject.NULL)
                    put("name", b.name); put("limitAmount", b.limitAmount)
                    put("period", b.period); put("monthYear", b.monthYear); put("isActive", b.isActive)
                }
            )
        }
        root.put("budgets", budgetsJson)

        val goalsJson = JSONArray()
        goalDao.getAllOnce().forEach { g ->
            goalsJson.put(
                JSONObject().apply {
                    put("id", g.id); put("name", g.name); put("targetAmount", g.targetAmount)
                    put("currentAmount", g.currentAmount); put("deadlineEpoch", g.deadlineEpoch)
                    put("colorHex", g.colorHex); put("iconName", g.iconName)
                    put("isCompleted", g.isCompleted); put("createdAt", g.createdAt)
                }
            )
        }
        root.put("savingsGoals", goalsJson)

        val debtsJson = JSONArray()
        debtDao.getAllOnce().forEach { d ->
            debtsJson.put(
                JSONObject().apply {
                    put("id", d.id); put("type", d.type); put("counterpartyName", d.counterpartyName)
                    put("totalAmount", d.totalAmount); put("paidAmount", d.paidAmount)
                    put("monthlyInstallment", d.monthlyInstallment); put("dueDateEpoch", d.dueDateEpoch)
                    put("description", d.description); put("isPaidOff", d.isPaidOff)
                    put("reminderEnabled", d.reminderEnabled); put("createdAt", d.createdAt)
                }
            )
        }
        root.put("debts", debtsJson)

        val billsJson = JSONArray()
        billDao.getAllOnce().forEach { b ->
            billsJson.put(
                JSONObject().apply {
                    put("id", b.id); put("name", b.name); put("amount", b.amount)
                    put("categoryId", b.categoryId ?: JSONObject.NULL)
                    put("nextDueDateEpoch", b.nextDueDateEpoch); put("isRecurring", b.isRecurring)
                    put("cycle", b.cycle); put("isPaidThisCycle", b.isPaidThisCycle)
                    put("lastPaidEpoch", b.lastPaidEpoch ?: JSONObject.NULL)
                    put("reminderDaysBefore", b.reminderDaysBefore)
                    put("walletId", b.walletId ?: JSONObject.NULL)
                }
            )
        }
        root.put("bills", billsJson)

        profileDao.getProfileOnce()?.let { p ->
            root.put(
                "profile",
                JSONObject().apply {
                    put("userName", p.userName)
                    put("monthlyIncomeTarget", p.monthlyIncomeTarget)
                    put("emergencyFundTarget", p.emergencyFundTarget)
                    put("emergencyFundCurrent", p.emergencyFundCurrent)
                    put("dailyReminderEnabled", p.dailyReminderEnabled)
                    put("budgetAlertEnabled", p.budgetAlertEnabled)
                    put("billReminderEnabled", p.billReminderEnabled)
                    put("lowBalanceAlertEnabled", p.lowBalanceAlertEnabled)
                    put("darkModePreference", p.darkModePreference)
                }
            )
        }

        root.toString(2)
    }

    override suspend fun restoreFromBackupJson(json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        require(root.optString("app") == "PennyTrack") { "File cadangan bukan format PennyTrack yang valid" }

        var count = 0
        db.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            goalDao.deleteAll()
            debtDao.deleteAll()
            billDao.deleteAll()
            walletDao.deleteAll()
            categoryDao.deleteAll()

            root.optJSONArray("categories")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CategoryEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        type = o.getString("type"),
                        iconName = o.optString("iconName", "lainnya"),
                        colorHex = o.optString("colorHex", "#64748B"),
                        isDefault = o.optBoolean("isDefault", true)
                    )
                }
                categoryDao.insertAll(list)
                count += list.size
            }

            root.optJSONArray("wallets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    walletDao.insertWallet(
                        WalletEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            type = o.optString("type", "TUNAI"),
                            balance = o.optLong("balance", 0L),
                            colorHex = o.optString("colorHex", "#059669"),
                            iconName = o.optString("iconName", "wallet"),
                            lowBalanceThreshold = o.optLong("lowBalanceThreshold", 100_000L),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            isArchived = o.optBoolean("isArchived", false)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    transactionDao.insert(
                        TransactionEntity(
                            id = o.getLong("id"),
                            type = o.getString("type"),
                            amount = o.getLong("amount"),
                            title = o.getString("title"),
                            categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                            description = o.optString("description", ""),
                            notes = o.optString("notes", ""),
                            walletId = o.getLong("walletId"),
                            destinationWalletId = if (o.isNull("destinationWalletId")) null else o.getLong("destinationWalletId"),
                            timestamp = o.getLong("timestamp"),
                            isTransfer = o.optBoolean("isTransfer", false),
                            referenceDebtId = if (o.isNull("referenceDebtId")) null else o.getLong("referenceDebtId"),
                            referenceBillId = if (o.isNull("referenceBillId")) null else o.getLong("referenceBillId"),
                            referenceGoalId = if (o.isNull("referenceGoalId")) null else o.getLong("referenceGoalId")
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("budgets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    budgetDao.insert(
                        BudgetEntity(
                            id = o.getLong("id"),
                            categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                            name = o.getString("name"),
                            limitAmount = o.getLong("limitAmount"),
                            period = o.optString("period", "MONTHLY"),
                            monthYear = o.optString("monthYear", ""),
                            isActive = o.optBoolean("isActive", true)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("savingsGoals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    goalDao.insert(
                        SavingsGoalEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            targetAmount = o.getLong("targetAmount"),
                            currentAmount = o.optLong("currentAmount", 0L),
                            deadlineEpoch = o.getLong("deadlineEpoch"),
                            colorHex = o.optString("colorHex", "#059669"),
                            iconName = o.optString("iconName", "savings"),
                            isCompleted = o.optBoolean("isCompleted", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("debts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    debtDao.insert(
                        DebtEntity(
                            id = o.getLong("id"),
                            type = o.getString("type"),
                            counterpartyName = o.getString("counterpartyName"),
                            totalAmount = o.getLong("totalAmount"),
                            paidAmount = o.optLong("paidAmount", 0L),
                            monthlyInstallment = o.optLong("monthlyInstallment", 0L),
                            dueDateEpoch = o.getLong("dueDateEpoch"),
                            description = o.optString("description", ""),
                            isPaidOff = o.optBoolean("isPaidOff", false),
                            reminderEnabled = o.optBoolean("reminderEnabled", true),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("bills")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    billDao.insert(
                        BillEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            amount = o.getLong("amount"),
                            categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                            nextDueDateEpoch = o.getLong("nextDueDateEpoch"),
                            isRecurring = o.optBoolean("isRecurring", true),
                            cycle = o.optString("cycle", "MONTHLY"),
                            isPaidThisCycle = o.optBoolean("isPaidThisCycle", false),
                            lastPaidEpoch = if (o.isNull("lastPaidEpoch")) null else o.getLong("lastPaidEpoch"),
                            reminderDaysBefore = o.optInt("reminderDaysBefore", 3),
                            walletId = if (o.isNull("walletId")) null else o.getLong("walletId")
                        )
                    )
                    count++
                }
            }

            root.optJSONObject("profile")?.let { p ->
                profileDao.upsert(
                    FinancialProfileEntity(
                        id = 1,
                        userName = p.optString("userName", "Pengguna PennyTrack"),
                        monthlyIncomeTarget = p.optLong("monthlyIncomeTarget", 0L),
                        emergencyFundTarget = p.optLong("emergencyFundTarget", 0L),
                        emergencyFundCurrent = p.optLong("emergencyFundCurrent", 0L),
                        dailyReminderEnabled = p.optBoolean("dailyReminderEnabled", true),
                        budgetAlertEnabled = p.optBoolean("budgetAlertEnabled", true),
                        billReminderEnabled = p.optBoolean("billReminderEnabled", true),
                        lowBalanceAlertEnabled = p.optBoolean("lowBalanceAlertEnabled", true),
                        darkModePreference = p.optString("darkModePreference", "SYSTEM"),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        ensureDefaultsInitialized()
        count
    }

    override suspend fun clearAllUserData(): Result<Unit> = runCatching {
        db.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            goalDao.deleteAll()
            debtDao.deleteAll()
            billDao.deleteAll()
            walletDao.deleteAll()
            profileDao.deleteAll()
        }
        ensureDefaultsInitialized()
    }
}
