package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.theme.PennyTrackColors
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    existing: TransactionEntity?,
    initialType: String = "EXPENSE",
    wallets: List<WalletEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity, Boolean) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = PennyTrackColors.semantic

    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var selectedWalletId by remember {
        mutableLongStateOf(existing?.walletId ?: wallets.firstOrNull()?.id ?: 0L)
    }
    var selectedDestWalletId by remember {
        mutableLongStateOf(
            existing?.destinationWalletId
                ?: wallets.firstOrNull { it.id != (existing?.walletId ?: wallets.firstOrNull()?.id) }?.id
                ?: 0L
        )
    }
    val filteredCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }
    var selectedCategoryId by remember {
        mutableLongStateOf(
            existing?.categoryId
                ?: categories.firstOrNull { it.type == (existing?.type ?: initialType) }?.id
                ?: 0L
        )
    }
    var timestamp by remember { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                    text = if (existing == null) "Catat Transaksi" else "Ubah Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Hapus transaksi",
                            tint = semantic.expense
                        )
                    }
                }
            }

            // Type Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    "EXPENSE" to "Pengeluaran",
                    "INCOME" to "Pemasukan",
                    "TRANSFER" to "Transfer"
                )
                options.forEach { (key, label) ->
                    val active = type == key
                    val bg = when {
                        !active -> MaterialTheme.colorScheme.surfaceContainer
                        key == "INCOME" -> semantic.incomeContainer
                        key == "EXPENSE" -> semantic.expenseContainer
                        else -> semantic.infoContainer
                    }
                    val fg = when {
                        !active -> MaterialTheme.colorScheme.onSurfaceVariant
                        key == "INCOME" -> semantic.income
                        key == "EXPENSE" -> semantic.expense
                        else -> semantic.info
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                type = key
                                if (key != "TRANSFER") {
                                    val firstCat = categories.firstOrNull { it.type == key }
                                    selectedCategoryId = firstCat?.id ?: 0L
                                }
                            },
                        color = bg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = CurrencyFormatter.formatThousandsInput(raw)
                    errorMsg = null
                },
                label = { Text("Nominal (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_amount_input")
            )

            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = {
                    Text(
                        when (type) {
                            "INCOME" -> "Sumber Pemasukan"
                            "TRANSFER" -> "Judul Transfer"
                            else -> "Nama Pengeluaran"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (type) {
                            "INCOME" -> "Mis. Gaji Bulanan, Proyek Desain"
                            "TRANSFER" -> "Mis. Top Up DANA"
                            else -> "Mis. Makan Siang, Bensin"
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_title_input")
            )

            // Category Selector (non-transfer only)
            if (type != "TRANSFER") {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        val selected = selectedCategoryId == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryVisuals.iconFor(cat.iconName),
                                    contentDescription = cat.name,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Wallet Selection
            Text(
                text = when (type) {
                    "INCOME" -> "Dompet Tujuan"
                    "TRANSFER" -> "Dari Dompet"
                    else -> "Dompet yang Digunakan"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                wallets.forEach { wallet ->
                    FilterChip(
                        selected = selectedWalletId == wallet.id,
                        onClick = { selectedWalletId = wallet.id },
                        label = {
                            Text("${wallet.name} (${CurrencyFormatter.formatCompactIdr(wallet.balance)})")
                        }
                    )
                }
            }

            if (type == "TRANSFER") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = semantic.info,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ke Dompet Tujuan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (wallets.size < 2) {
                    Text(
                        text = "Tambahkan minimal 2 dompet di menu Dompet untuk melakukan transfer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.warning
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = selectedDestWalletId == wallet.id,
                                onClick = { selectedDestWalletId = wallet.id },
                                label = { Text(wallet.name) }
                            )
                        }
                    }
                }
            }

            // Date & Time Picker Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply {
                                    timeInMillis = timestamp
                                    set(y, m, d)
                                }
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        picked.set(Calendar.HOUR_OF_DAY, h)
                                        picked.set(Calendar.MINUTE, min)
                                        timestamp = picked.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Pilih tanggal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tanggal & Waktu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = DateUtils.formatDateTime(timestamp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Description & Notes
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Deskripsi Lengkap (Opsional)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Tambahan (Opsional)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(semantic.expenseContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.expense,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        val amount = CurrencyFormatter.parseRupiahInput(amountText)
                        when {
                            amount == null || amount <= 0L -> errorMsg = "Masukkan nominal lebih besar dari Rp0."
                            title.isBlank() -> errorMsg = "Judul transaksi wajib diisi."
                            selectedWalletId == 0L -> errorMsg = "Pilih dompet terlebih dahulu."
                            type == "TRANSFER" && (selectedDestWalletId == 0L || selectedDestWalletId == selectedWalletId) ->
                                errorMsg = "Pilih dompet tujuan yang berbeda dari dompet asal."
                            else -> {
                                val entity = TransactionEntity(
                                    id = existing?.id ?: 0L,
                                    type = type,
                                    amount = amount,
                                    title = title.trim(),
                                    categoryId = if (type == "TRANSFER") null else selectedCategoryId.takeIf { it > 0L },
                                    description = description.trim(),
                                    notes = notes.trim(),
                                    walletId = selectedWalletId,
                                    destinationWalletId = if (type == "TRANSFER") selectedDestWalletId else null,
                                    timestamp = timestamp,
                                    isTransfer = type == "TRANSFER",
                                    referenceDebtId = existing?.referenceDebtId,
                                    referenceBillId = existing?.referenceBillId,
                                    referenceGoalId = existing?.referenceGoalId
                                )
                                onSave(entity, existing != null)
                                onDismiss()
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_transaction_button")
                ) {
                    Text("Simpan")
                }
            }
        }
    }
}
