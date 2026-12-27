package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.CurrencyFormatter
import com.example.data.local.entity.FinancialProfileEntity
import com.example.ui.components.PennyCard
import com.example.ui.theme.PennyTrackColors
import com.example.ui.viewmodel.PennyTrackUiState

@Composable
fun ProfileScreen(
    uiState: PennyTrackUiState,
    onUpdateProfile: (FinancialProfileEntity) -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToDebtsBills: () -> Unit,
    onNavigateToHealth: () -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PennyTrackColors.semantic
    val profile = uiState.profile

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Profil & Pengaturan",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Profile Summary Card
        item {
            PennyCard(onClick = { showEditProfileDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Profil",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Dana Darurat: ${CurrencyFormatter.formatCompactIdr(profile.emergencyFundCurrent)} / ${CurrencyFormatter.formatCompactIdr(profile.emergencyFundTarget)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Ketuk untuk mengubah profil & target dana darurat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Quick Financial Modules
        item {
            PennyCard {
                Text("Manajemen Keuangan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                ProfileNavRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "Dompet & Transfer Antar-Dompet",
                    subtitle = "${uiState.wallets.size} dompet aktif • ${CurrencyFormatter.formatCompactIdr(uiState.totalBalance)}",
                    onClick = onNavigateToWallets
                )
                ProfileNavRow(
                    icon = Icons.Rounded.ReceiptLong,
                    tint = semantic.warning,
                    title = "Utang, Piutang & Tagihan Rutin",
                    subtitle = "${uiState.debts.count { !it.isPaidOff }} utang/piutang • ${uiState.bills.count { !it.isPaidThisCycle }} tagihan aktif",
                    onClick = onNavigateToDebtsBills
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Favorite,
                    tint = semantic.income,
                    title = "Analisis Kesehatan Keuangan",
                    subtitle = "Skor saat ini: ${uiState.healthResult.status.label} (${uiState.healthResult.score}/100)",
                    onClick = onNavigateToHealth
                )
            }
        }

        // Theme Appearance
        item {
            PennyCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Tema Tampilan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "Sistem", "LIGHT" to "Terang", "DARK" to "Gelap").forEach { (key, label) ->
                        FilterChip(
                            selected = profile.darkModePreference == key,
                            onClick = { onUpdateProfile(profile.copy(darkModePreference = key)) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Notification Toggles
        item {
            PennyCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = semantic.info)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Notifikasi & Pengingat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                ToggleRow(
                    title = "Peringatan Anggaran (50/75/90/100%)",
                    checked = profile.budgetAlertEnabled,
                    onCheckedChange = {
                        if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateProfile(profile.copy(budgetAlertEnabled = it))
                    }
                )
                ToggleRow(
                    title = "Pengingat Tagihan Jatuh Tempo",
                    checked = profile.billReminderEnabled,
                    onCheckedChange = { onUpdateProfile(profile.copy(billReminderEnabled = it)) }
                )
                ToggleRow(
                    title = "Peringatan Saldo Dompet Menipis",
                    checked = profile.lowBalanceAlertEnabled,
                    onCheckedChange = { onUpdateProfile(profile.copy(lowBalanceAlertEnabled = it)) }
                )
                ToggleRow(
                    title = "Pengingat Mencatat Pengeluaran Harian",
                    checked = profile.dailyReminderEnabled,
                    onCheckedChange = { onUpdateProfile(profile.copy(dailyReminderEnabled = it)) }
                )
            }
        }

        // Offline Privacy & Backup / Restore
        item {
            PennyCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = semantic.income)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Data Lokal & Privasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Semua data keuangan disimpan lokal di perangkat (Room Database). Tidak ada data yang dikirim ke server eksternal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProfileNavRow(
                    icon = Icons.Rounded.CloudDownload,
                    tint = semantic.info,
                    title = "Cadangkan Data (Backup JSON)",
                    subtitle = "Simpan seluruh transaksi, dompet, & anggaran ke file lokal",
                    onClick = onBackupJson
                )
                ProfileNavRow(
                    icon = Icons.Rounded.CloudUpload,
                    tint = semantic.income,
                    title = "Pulihkan Data (Restore JSON)",
                    subtitle = "Muat kembali cadangan PennyTrack yang tersimpan",
                    onClick = onRestoreJson
                )
                ProfileNavRow(
                    icon = Icons.Rounded.DeleteForever,
                    tint = semantic.expense,
                    title = "Reset Semua Data",
                    subtitle = "Hapus seluruh transaksi, anggaran, target, utang & tagihan",
                    onClick = { showResetConfirm = true }
                )
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PennyTrack v1.0", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Offline-First • IDR • Room Database", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }

    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(profile.userName) }
        var efCurrent by remember { mutableStateOf(CurrencyFormatter.formatThousandsInput(profile.emergencyFundCurrent.toString())) }
        var efTarget by remember { mutableStateOf(CurrencyFormatter.formatThousandsInput(profile.emergencyFundTarget.toString())) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Profil & Dana Darurat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Pengguna") }, singleLine = true)
                    OutlinedTextField(value = efCurrent, onValueChange = { efCurrent = CurrencyFormatter.formatThousandsInput(it) }, label = { Text("Dana Darurat Tersedia (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = efTarget, onValueChange = { efTarget = CurrencyFormatter.formatThousandsInput(it) }, label = { Text("Target Dana Darurat (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(
                        profile.copy(
                            userName = name.ifBlank { "Pengguna PennyTrack" },
                            emergencyFundCurrent = CurrencyFormatter.parseRupiahInput(efCurrent) ?: 0L,
                            emergencyFundTarget = CurrencyFormatter.parseRupiahInput(efTarget) ?: 0L
                        )
                    )
                    showEditProfileDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text("Batal") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Semua Data?") },
            text = { Text("Tindakan ini akan menghapus seluruh transaksi, anggaran, tabungan, utang, dan tagihan di perangkat ini. Pastikan kamu sudah membuat Backup JSON terlebih dahulu.") },
            confirmButton = {
                Button(
                    onClick = { onClearAllData(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.expense)
                ) { Text("Ya, Hapus Semua") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ProfileNavRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
