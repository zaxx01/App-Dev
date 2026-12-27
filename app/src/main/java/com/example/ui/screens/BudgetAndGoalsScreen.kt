package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.model.BudgetAlertLevel
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.PennyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetAndGoalsScreen(
    uiState: PennyTrackUiState,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onContributeGoal: (Long, Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Anggaran, 1 = Target Tabungan
    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    var showGoalSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedTab == 0) "Anggaran" else "Target Tabungan",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedTab == 0) "Kontrol batas belanja 50% / 75% / 90% / 100%"
                        else "Rencanakan impian & pantau estimasi tercapai",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        if (selectedTab == 0) {
                            editingBudget = null
                            showBudgetSheet = true
                        } else {
                            editingGoal = null
                            showGoalSheet = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_budget_or_goal_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah")
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("Anggaran (${uiState.budgetStatuses.size})") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("Tabungan (${uiState.goals.size})") }
            }
        }

        if (selectedTab == 0) {
            if (uiState.budgetStatuses.isEmpty()) {
                EmptyFinanceState(
                    title = "Belum ada anggaran aktif",
                    subtitle = "Tetapkan anggaran bulanan, mingguan, atau per kategori (mis. Makanan Rp1.000.000/bulan) untuk mendapat peringatan otomatis.",
                    actionLabel = "Buat Anggaran Pertama",
                    onAction = {
                        editingBudget = null
                        showBudgetSheet = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.budgetStatuses, key = { it.budgetId }) { item ->
                        val (statusColor, statusBg) = when (item.alertLevel) {
                            BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.DEPLETED_100, BudgetAlertLevel.CRITICAL_90 ->
                                semantic.expense to semantic.expenseContainer
                            BudgetAlertLevel.WARNING_75 -> semantic.warning to semantic.warningContainer
                            BudgetAlertLevel.INFO_50 -> semantic.info to semantic.infoContainer
                            BudgetAlertLevel.SAFE -> semantic.income to semantic.incomeContainer
                        }
                        val rawBudget = uiState.budgets.firstOrNull { it.id == item.budgetId }
                        PennyCard(onClick = {
                            editingBudget = rawBudget
                            showBudgetSheet = true
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val catColor = CategoryVisuals.colorFromHex(item.colorHex)
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(catColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryVisuals.iconFor(item.iconName),
                                        contentDescription = item.categoryName,
                                        tint = catColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${item.categoryName} • ${if (item.period == "WEEKLY") "Mingguan" else "Bulanan"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = item.alertLevel.label,
                                    containerColor = statusBg,
                                    contentColor = statusColor
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { item.percentage.coerceIn(0f, 1f) },
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Terpakai ${CurrencyFormatter.formatIdr(item.spentAmount)} (${(item.percentage * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                                val rem = item.limitAmount - item.spentAmount
                                Text(
                                    text = if (rem >= 0) "Sisa ${CurrencyFormatter.formatIdr(rem)}"
                                    else "Lebih ${CurrencyFormatter.formatIdr(-rem)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (uiState.goals.isEmpty()) {
                EmptyFinanceState(
                    title = "Belum ada target tabungan",
                    subtitle = "Buat target seperti Membeli Laptop Rp10.000.000 dan pantau progres serta estimasi waktu tercapainya.",
                    actionLabel = "Buat Target Tabungan",
                    onAction = {
                        editingGoal = null
                        showGoalSheet = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.goals, key = { it.id }) { goal ->
                        val pct = if (goal.targetAmount > 0L) {
                            (goal.currentAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
                        val daysLeft = DateUtils.daysBetween(System.currentTimeMillis(), goal.deadlineEpoch).coerceAtLeast(0)
                        val monthsLeft = ceil(daysLeft / 30.0).toInt().coerceAtLeast(1)
                        val requiredPerMonth = if (remaining > 0L) remaining / monthsLeft else 0L
                        val accent = if (goal.isCompleted) semantic.income else semantic.info

                        PennyCard(onClick = {
                            editingGoal = goal
                            showGoalSheet = true
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Savings, contentDescription = null, tint = accent)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Deadline ${DateUtils.formatShortDate(goal.deadlineEpoch)} ($daysLeft hari lagi)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (goal.isCompleted) "Tercapai" else "${(pct * 100).roundToInt()}%",
                                    containerColor = accent.copy(alpha = 0.14f),
                                    contentColor = accent
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${CurrencyFormatter.formatIdr(goal.currentAmount)} / ${CurrencyFormatter.formatIdr(goal.targetAmount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!goal.isCompleted && remaining > 0L) {
                                        Text(
                                            text = "Estimasi butuh ${CurrencyFormatter.formatIdr(requiredPerMonth)}/bln",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!goal.isCompleted) {
                                    Button(
                                        onClick = { contributingGoal = goal },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("+ Nabung")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        BudgetEditorSheet(
            existing = editingBudget,
            expenseCategories = uiState.categories.filter { it.type == "EXPENSE" },
            onDismiss = { showBudgetSheet = false },
            onSave = onSaveBudget,
            onDelete = onDeleteBudget
        )
    }

    if (showGoalSheet) {
        GoalEditorSheet(
            existing = editingGoal,
            onDismiss = { showGoalSheet = false },
            onSave = onSaveGoal,
            onDelete = onDeleteGoal
        )
    }

    contributingGoal?.let { goal ->
        ContributeGoalSheet(
            goal = goal,
            wallets = uiState.wallets,
            onDismiss = { contributingGoal = null },
            onConfirm = { walletId, amount ->
                onContributeGoal(goal.id, walletId, amount)
                contributingGoal = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetEditorSheet(
    existing: BudgetEntity?,
    expenseCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit,
    onDelete: (BudgetEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var limitText by remember { mutableStateOf(existing?.limitAmount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "") }
    var period by remember { mutableStateOf(existing?.period ?: "MONTHLY") }
    var selectedCategoryId by remember { mutableStateOf(existing?.categoryId) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Buat Anggaran" else "Ubah Anggaran",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus anggaran", tint = PennyTrackColors.semantic.expense)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Nama Anggaran") },
                placeholder = { Text("Mis. Anggaran Makanan Bulanan") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null },
                label = { Text("Batas Anggaran (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Periode", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = period == "MONTHLY", onClick = { period = "MONTHLY" }, label = { Text("Bulanan") })
                FilterChip(selected = period == "WEEKLY", onClick = { period = "WEEKLY" }, label = { Text("Mingguan") })
            }

            Text("Kategori (kosongkan untuk total keseluruhan)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    label = { Text("Total Semua") }
                )
                expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = cat.id
                            if (name.isBlank()) name = "Anggaran ${cat.name}"
                        },
                        label = { Text(cat.name) }
                    )
                }
            }

            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        val limit = CurrencyFormatter.parseRupiahInput(limitText)
                        when {
                            name.isBlank() -> errorMsg = "Nama anggaran wajib diisi."
                            limit == null || limit <= 0L -> errorMsg = "Masukkan batas anggaran lebih dari Rp0."
                            else -> {
                                onSave(
                                    BudgetEntity(
                                        id = existing?.id ?: 0L,
                                        categoryId = selectedCategoryId,
                                        name = name.trim(),
                                        limitAmount = limit,
                                        period = period,
                                        monthYear = DateUtils.currentMonthYear()
                                    )
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Simpan") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorSheet(
    existing: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit,
    onDelete: (SavingsGoalEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var targetText by remember { mutableStateOf(existing?.targetAmount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "") }
    var currentText by remember { mutableStateOf(existing?.currentAmount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "0") }
    var deadlineEpoch by remember {
        mutableLongStateOf(
            existing?.deadlineEpoch ?: (System.currentTimeMillis() + 90L * 24L * 60L * 60L * 1000L)
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Target Tabungan Baru" else "Ubah Target Tabungan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus target", tint = PennyTrackColors.semantic.expense)
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Nama Target") },
                placeholder = { Text("Mis. Membeli Laptop") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null },
                label = { Text("Nominal Target (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentText,
                onValueChange = { currentText = CurrencyFormatter.formatThousandsInput(it) },
                label = { Text("Sudah Terkumpul (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = deadlineEpoch }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply { set(y, m, d, 23, 59, 0) }
                                deadlineEpoch = picked.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Target Tanggal (Deadline)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateUtils.formatShortDate(deadlineEpoch), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        val target = CurrencyFormatter.parseRupiahInput(targetText)
                        val cur = CurrencyFormatter.parseRupiahInput(currentText) ?: 0L
                        when {
                            name.isBlank() -> errorMsg = "Nama target wajib diisi."
                            target == null || target <= 0L -> errorMsg = "Nominal target harus lebih dari Rp0."
                            else -> {
                                onSave(
                                    SavingsGoalEntity(
                                        id = existing?.id ?: 0L,
                                        name = name.trim(),
                                        targetAmount = target,
                                        currentAmount = cur,
                                        deadlineEpoch = deadlineEpoch,
                                        isCompleted = cur >= target
                                    )
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Simpan") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContributeGoalSheet(
    goal: SavingsGoalEntity,
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Tambah Dana ke ${goal.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Sisa target: ${CurrencyFormatter.formatIdr((goal.targetAmount - goal.currentAmount).coerceAtLeast(0L))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null },
                label = { Text("Nominal Setoran (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Ambil dari Dompet", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                wallets.forEach { w ->
                    FilterChip(
                        selected = selectedWalletId == w.id,
                        onClick = { selectedWalletId = w.id },
                        label = { Text("${w.name} (${CurrencyFormatter.formatCompactIdr(w.balance)})") }
                    )
                }
            }
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val amt = CurrencyFormatter.parseRupiahInput(amountText)
                        if (amt == null || amt <= 0L) errorMsg = "Masukkan nominal lebih dari Rp0."
                        else if (selectedWalletId == 0L) errorMsg = "Pilih dompet sumber."
                        else onConfirm(selectedWalletId, amt)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Setor Sekarang") }
            }
        }
    }
}
