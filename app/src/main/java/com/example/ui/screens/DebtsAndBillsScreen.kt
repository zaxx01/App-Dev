package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.PennyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsAndBillsScreen(
    uiState: PennyTrackUiState,
    onBack: () -> Unit,
    onSaveDebt: (DebtEntity) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onPayDebt: (Long, Long, Long) -> Unit,
    onSaveBill: (BillEntity) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onPayBill: (Long, Long) -> Unit
) {
    val semantic = PennyTrackColors.semantic
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Utang & Piutang, 1 = Tagihan Rutin

    var showDebtSheet by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var payingDebt by remember { mutableStateOf<DebtEntity?>(null) }

    var showBillSheet by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillEntity?>(null) }
    var payingBill by remember { mutableStateOf<BillEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Utang, Piutang & Tagihan", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (selectedTab == 0) {
                            editingDebt = null; showDebtSheet = true
                        } else {
                            editingBill = null; showBillSheet = true
                        }
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah catatan", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Utang & Piutang (${uiState.debts.size})") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Tagihan Rutin (${uiState.bills.size})") }
            }

            if (selectedTab == 0) {
                if (uiState.debts.isEmpty()) {
                    EmptyFinanceState(
                        title = "Belum ada catatan utang/piutang",
                        subtitle = "Catat utang, cicilan, atau piutang agar terintegrasi langsung dengan saldo dompet dan analisis kesehatan keuangan.",
                        actionLabel = "Tambah Utang / Piutang",
                        onAction = { editingDebt = null; showDebtSheet = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.debts, key = { it.id }) { debt ->
                            val isDebt = debt.type == "DEBT"
                            val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
                            val pct = if (debt.totalAmount > 0L) (debt.paidAmount.toFloat() / debt.totalAmount.toFloat()).coerceIn(0f, 1f) else 0f
                            val accent = if (debt.isPaidOff) semantic.income else if (isDebt) semantic.expense else semantic.info

                            PennyCard(onClick = { editingDebt = debt; showDebtSheet = true }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = debt.counterpartyName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${if (isDebt) "Utang" else "Piutang"} • Jatuh tempo ${DateUtils.formatShortDate(debt.dueDateEpoch)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = if (debt.isPaidOff) "Lunas" else "Belum Lunas",
                                        containerColor = accent.copy(alpha = 0.14f),
                                        contentColor = accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxWidth().height(7.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Sisa ${CurrencyFormatter.formatIdr(remaining)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (debt.monthlyInstallment > 0L) {
                                            Text(
                                                text = "Cicilan ${CurrencyFormatter.formatIdr(debt.monthlyInstallment)}/bln",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (!debt.isPaidOff) {
                                        Button(
                                            onClick = { payingDebt = debt },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(if (isDebt) "Bayar" else "Terima")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (uiState.bills.isEmpty()) {
                    EmptyFinanceState(
                        title = "Belum ada tagihan rutin",
                        subtitle = "Tambahkan listrik, internet, kos, atau langganan dengan pengingat tanggal jatuh tempo.",
                        actionLabel = "Tambah Tagihan",
                        onAction = { editingBill = null; showBillSheet = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.bills, key = { it.id }) { bill ->
                            val daysLeft = DateUtils.daysBetween(System.currentTimeMillis(), bill.nextDueDateEpoch)
                            val accent = when {
                                bill.isPaidThisCycle -> semantic.income
                                daysLeft < 0 -> semantic.expense
                                daysLeft <= bill.reminderDaysBefore -> semantic.warning
                                else -> semantic.info
                            }
                            PennyCard(onClick = { editingBill = bill; showBillSheet = true }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bill.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${if (bill.isRecurring) bill.cycle else "Sekali bayar"} • ${DateUtils.formatShortDate(bill.nextDueDateEpoch)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = when {
                                            bill.isPaidThisCycle -> "Lunas"
                                            daysLeft < 0 -> "Lewat ${-daysLeft} hr"
                                            daysLeft == 0 -> "Hari ini"
                                            else -> "$daysLeft hari lagi"
                                        },
                                        containerColor = accent.copy(alpha = 0.14f),
                                        contentColor = accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = CurrencyFormatter.formatIdr(bill.amount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = semantic.expense
                                    )
                                    if (!bill.isPaidThisCycle) {
                                        Button(
                                            onClick = { payingBill = bill },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text("Bayar Tagihan")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDebtSheet) {
        DebtEditorSheet(
            existing = editingDebt,
            onDismiss = { showDebtSheet = false },
            onSave = onSaveDebt,
            onDelete = onDeleteDebt
        )
    }

    payingDebt?.let { debt ->
        PayDebtSheet(
            debt = debt,
            wallets = uiState.wallets,
            onDismiss = { payingDebt = null },
            onConfirm = { walletId, amt ->
                onPayDebt(debt.id, walletId, amt)
                payingDebt = null
            }
        )
    }

    if (showBillSheet) {
        BillEditorSheet(
            existing = editingBill,
            onDismiss = { showBillSheet = false },
            onSave = onSaveBill,
            onDelete = onDeleteBill
        )
    }

    payingBill?.let { bill ->
        PayBillSheet(
            bill = bill,
            wallets = uiState.wallets,
            onDismiss = { payingBill = null },
            onConfirm = { walletId ->
                onPayBill(bill.id, walletId)
                payingBill = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtEditorSheet(
    existing: DebtEntity?,
    onDismiss: () -> Unit,
    onSave: (DebtEntity) -> Unit,
    onDelete: (DebtEntity) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(existing?.type ?: "DEBT") }
    var name by remember { mutableStateOf(existing?.counterpartyName ?: "") }
    var totalText by remember { mutableStateOf(existing?.totalAmount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "") }
    var installText by remember { mutableStateOf(existing?.monthlyInstallment?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "0") }
    var dueDate by remember { mutableLongStateOf(existing?.dueDateEpoch ?: (System.currentTimeMillis() + 30L * 86_400_000L)) }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Catat Utang / Piutang" else "Ubah Catatan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (existing != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = PennyTrackColors.semantic.expense)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == "DEBT", onClick = { type = "DEBT" }, label = { Text("Utang Saya") })
                FilterChip(selected = type == "RECEIVABLE", onClick = { type = "RECEIVABLE" }, label = { Text("Piutang") })
            }
            OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text("Nama Pihak / Kreditur") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = totalText, onValueChange = { totalText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null }, label = { Text("Total Nominal (Rp)") }, prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = installText, onValueChange = { installText = CurrencyFormatter.formatThousandsInput(it) }, label = { Text("Cicilan per Bulan (Opsional)") }, prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueDate }
                        DatePickerDialog(context, { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 23, 59, 0) }
                            dueDate = picked.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Tanggal Jatuh Tempo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateUtils.formatShortDate(dueDate), fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Keterangan (Opsional)") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        val total = CurrencyFormatter.parseRupiahInput(totalText)
                        val inst = CurrencyFormatter.parseRupiahInput(installText) ?: 0L
                        when {
                            name.isBlank() -> errorMsg = "Nama pihak wajib diisi."
                            total == null || total <= 0L -> errorMsg = "Nominal harus lebih dari Rp0."
                            else -> {
                                onSave(
                                    DebtEntity(
                                        id = existing?.id ?: 0L,
                                        type = type,
                                        counterpartyName = name.trim(),
                                        totalAmount = total,
                                        paidAmount = existing?.paidAmount ?: 0L,
                                        monthlyInstallment = inst,
                                        dueDateEpoch = dueDate,
                                        description = desc.trim()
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
private fun PayDebtSheet(
    debt: DebtEntity,
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
    var amountText by remember { mutableStateOf(CurrencyFormatter.formatThousandsInput(remaining.toString())) }
    var walletId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (debt.type == "DEBT") "Bayar Utang: ${debt.counterpartyName}" else "Terima Piutang: ${debt.counterpartyName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(value = amountText, onValueChange = { amountText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null }, label = { Text("Nominal (Rp)") }, prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Text(if (debt.type == "DEBT") "Ambil dari Dompet" else "Masuk ke Dompet", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wallets.forEach { w -> FilterChip(selected = walletId == w.id, onClick = { walletId = w.id }, label = { Text(w.name) }) }
            }
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val amt = CurrencyFormatter.parseRupiahInput(amountText)
                    if (amt == null || amt <= 0L) errorMsg = "Masukkan nominal valid."
                    else onConfirm(walletId, amt)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Catat & Perbarui Saldo") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillEditorSheet(
    existing: BillEntity?,
    onDismiss: () -> Unit,
    onSave: (BillEntity) -> Unit,
    onDelete: (BillEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "") }
    var dueDate by remember { mutableLongStateOf(existing?.nextDueDateEpoch ?: (System.currentTimeMillis() + 7L * 86_400_000L)) }
    var isRecurring by remember { mutableStateOf(existing?.isRecurring ?: true) }
    var cycle by remember { mutableStateOf(existing?.cycle ?: "MONTHLY") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Tambah Tagihan" else "Ubah Tagihan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (existing != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = PennyTrackColors.semantic.expense)
                    }
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text("Nama Tagihan") }, placeholder = { Text("Mis. WiFi, Listrik PLN, Kos") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amountText, onValueChange = { amountText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null }, label = { Text("Nominal (Rp)") }, prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueDate }
                        DatePickerDialog(context, { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 23, 59, 0) }
                            dueDate = picked.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Tanggal Jatuh Tempo Berikutnya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateUtils.formatShortDate(dueDate), fontWeight = FontWeight.SemiBold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Tagihan Rutin Berulang", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
            }
            if (isRecurring) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = cycle == "WEEKLY", onClick = { cycle = "WEEKLY" }, label = { Text("Mingguan") })
                    FilterChip(selected = cycle == "MONTHLY", onClick = { cycle = "MONTHLY" }, label = { Text("Bulanan") })
                    FilterChip(selected = cycle == "YEARLY", onClick = { cycle = "YEARLY" }, label = { Text("Tahunan") })
                }
            }
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        val amt = CurrencyFormatter.parseRupiahInput(amountText)
                        when {
                            name.isBlank() -> errorMsg = "Nama tagihan wajib diisi."
                            amt == null || amt <= 0L -> errorMsg = "Nominal harus lebih dari Rp0."
                            else -> {
                                onSave(
                                    BillEntity(
                                        id = existing?.id ?: 0L,
                                        name = name.trim(),
                                        amount = amt,
                                        nextDueDateEpoch = dueDate,
                                        isRecurring = isRecurring,
                                        cycle = cycle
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
private fun PayBillSheet(
    bill: BillEntity,
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var walletId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bayar Tagihan: ${bill.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Nominal: ${CurrencyFormatter.formatIdr(bill.amount)} akan otomatis tercatat sebagai Pengeluaran.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wallets.forEach { w -> FilterChip(selected = walletId == w.id, onClick = { walletId = w.id }, label = { Text("${w.name} (${CurrencyFormatter.formatCompactIdr(w.balance)})") }) }
            }
            Button(
                onClick = { if (walletId != 0L) onConfirm(walletId) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Konfirmasi Bayar") }
        }
    }
}
