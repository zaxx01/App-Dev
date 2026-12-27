package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.CategoryVisuals
import com.example.core.util.CurrencyFormatter
import com.example.data.local.entity.WalletEntity
import com.example.ui.components.PennyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    uiState: PennyTrackUiState,
    onBack: () -> Unit,
    onSaveWallet: (WalletEntity) -> Unit,
    onArchiveWallet: (Long) -> Unit,
    onTransfer: (Long, Long, Long, String, String) -> Unit
) {
    val semantic = PennyTrackColors.semantic
    var showEditor by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dompet & Transfer", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { showTransferSheet = true }) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Transfer antar dompet", tint = semantic.info)
                    }
                    IconButton(onClick = { editingWallet = null; showEditor = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah dompet", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PennyCard {
                    Text("Total Saldo Gabungan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.formatIdr(uiState.totalBalance),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { editingWallet = null; showEditor = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dompet Baru")
                        }
                        OutlinedButton(
                            onClick = { showTransferSheet = true },
                            enabled = uiState.wallets.size >= 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transfer")
                        }
                    }
                }
            }

            items(uiState.wallets, key = { it.id }) { wallet ->
                val accent = CategoryVisuals.colorFromHex(wallet.colorHex)
                val isLow = wallet.lowBalanceThreshold > 0L && wallet.balance <= wallet.lowBalanceThreshold
                PennyCard(onClick = { editingWallet = wallet; showEditor = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryVisuals.iconFor(wallet.iconName),
                                contentDescription = wallet.name,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(wallet.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = wallet.type,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isLow) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill("Saldo menipis", semantic.warningContainer, semantic.warning)
                            }
                        }
                        Text(
                            text = CurrencyFormatter.formatIdr(wallet.balance),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (wallet.balance >= 0) MaterialTheme.colorScheme.onSurface else semantic.expense
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        WalletEditorSheet(
            existing = editingWallet,
            canArchive = uiState.wallets.size > 1,
            onDismiss = { showEditor = false },
            onSave = onSaveWallet,
            onArchive = { id -> onArchiveWallet(id); showEditor = false }
        )
    }

    if (showTransferSheet && uiState.wallets.size >= 2) {
        TransferBetweenWalletsSheet(
            wallets = uiState.wallets,
            onDismiss = { showTransferSheet = false },
            onConfirm = { src, dst, amt, title, notes ->
                onTransfer(src, dst, amt, title, notes)
                showTransferSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletEditorSheet(
    existing: WalletEntity?,
    canArchive: Boolean,
    onDismiss: () -> Unit,
    onSave: (WalletEntity) -> Unit,
    onArchive: (Long) -> Unit
) {
    val walletTypes = listOf("TUNAI", "BANK", "DANA", "GOPAY", "OVO", "SHOPEEPAY", "LAINNYA")
    val colorOptions = listOf("#059669", "#2563EB", "#0891B2", "#7C3AED", "#D97706", "#DC2626", "#DB2777")

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "BANK") }
    var balanceText by remember { mutableStateOf(existing?.balance?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "0") }
    var thresholdText by remember { mutableStateOf(existing?.lowBalanceThreshold?.let { CurrencyFormatter.formatThousandsInput(it.toString()) } ?: "100.000") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: colorOptions.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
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
                Text(if (existing == null) "Tambah Dompet" else "Ubah Dompet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (existing != null && canArchive) {
                    IconButton(onClick = { onArchive(existing.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Arsipkan dompet", tint = PennyTrackColors.semantic.expense)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Nama Dompet") },
                placeholder = { Text("Mis. BCA Utama, GoPay") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Jenis Dompet", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                walletTypes.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            type = t
                            if (name.isBlank()) name = t.lowercase().replaceFirstChar { it.uppercase() }
                        },
                        label = { Text(t) }
                    )
                }
            }
            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = CurrencyFormatter.formatThousandsInput(it) },
                label = { Text("Saldo Saat Ini (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = thresholdText,
                onValueChange = { thresholdText = CurrencyFormatter.formatThousandsInput(it) },
                label = { Text("Batas Peringatan Saldo Menipis (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colorOptions.forEach { hex ->
                    val c = CategoryVisuals.colorFromHex(hex)
                    FilterChip(
                        selected = colorHex == hex,
                        onClick = { colorHex = hex },
                        label = { Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(8.dp)).background(c)) }
                    )
                }
            }
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            errorMsg = "Nama dompet wajib diisi."
                            return@Button
                        }
                        val bal = CurrencyFormatter.parseRupiahInput(balanceText) ?: 0L
                        val thr = CurrencyFormatter.parseRupiahInput(thresholdText) ?: 0L
                        val icon = when (type) {
                            "TUNAI" -> "tunai"
                            "BANK" -> "bank"
                            "DANA", "GOPAY", "OVO", "SHOPEEPAY" -> "ewallet"
                            else -> "wallet"
                        }
                        onSave(
                            WalletEntity(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                type = type,
                                balance = bal,
                                colorHex = colorHex,
                                iconName = icon,
                                lowBalanceThreshold = thr,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        onDismiss()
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
private fun TransferBetweenWalletsSheet(
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long, Long, String, String) -> Unit
) {
    var srcId by remember { mutableLongStateOf(wallets.first().id) }
    var dstId by remember { mutableLongStateOf(wallets.getOrNull(1)?.id ?: wallets.first().id) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Transfer Antar-Dompet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Transfer dicatat sebagai perpindahan saldo, bukan pemasukan atau pengeluaran baru.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Dari Dompet", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wallets.forEach { w ->
                    FilterChip(selected = srcId == w.id, onClick = { srcId = w.id }, label = { Text("${w.name} (${CurrencyFormatter.formatCompactIdr(w.balance)})") })
                }
            }
            Text("Ke Dompet Tujuan", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wallets.forEach { w ->
                    FilterChip(selected = dstId == w.id, onClick = { dstId = w.id }, label = { Text(w.name) })
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = CurrencyFormatter.formatThousandsInput(it); errorMsg = null },
                label = { Text("Nominal Transfer (Rp)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan (Opsional)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            errorMsg?.let { Text(it, color = PennyTrackColors.semantic.expense, style = MaterialTheme.typography.bodySmall) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        val amt = CurrencyFormatter.parseRupiahInput(amountText)
                        when {
                            srcId == dstId -> errorMsg = "Dompet asal dan tujuan harus berbeda."
                            amt == null || amt <= 0L -> errorMsg = "Nominal transfer harus lebih dari Rp0."
                            else -> onConfirm(srcId, dstId, amt, "", notes)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Transfer") }
            }
        }
    }
}
