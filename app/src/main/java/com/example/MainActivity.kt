package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.util.DateUtils
import com.example.data.local.entity.TransactionEntity
import com.example.ui.components.AlertsBottomSheet
import com.example.ui.components.CustomDateRangeSheet
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.BudgetAndGoalsScreen
import com.example.ui.screens.DebtsAndBillsScreen
import com.example.ui.screens.HealthAnalysisScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WalletsScreen
import com.example.ui.theme.PennyTrackTheme
import com.example.ui.viewmodel.PennyTrackViewModel
import dagger.hilt.android.AndroidEntryPoint

sealed class AppRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    data object Home : AppRoute("home", "Beranda", Icons.Rounded.Home, Icons.Outlined.Home)
    data object Transactions : AppRoute("transactions", "Transaksi", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong)
    data object Budget : AppRoute("budget", "Anggaran", Icons.Rounded.PieChart, Icons.Outlined.PieChart)
    data object Statistics : AppRoute("statistics", "Statistik", Icons.Rounded.Analytics, Icons.Outlined.Analytics)
    data object Profile : AppRoute("profile", "Profil", Icons.Rounded.Person, Icons.Outlined.Person)
    data object Wallets : AppRoute("wallets", "Dompet")
    data object DebtsBills : AppRoute("debts_bills", "Utang & Tagihan")
    data object Health : AppRoute("health", "Kesehatan")
}

private val BottomNavTabs = listOf(
    AppRoute.Home,
    AppRoute.Transactions,
    AppRoute.Budget,
    AppRoute.Statistics,
    AppRoute.Profile
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PennyTrackRoot()
        }
    }
}

@Composable
private fun PennyTrackRoot(
    viewModel: PennyTrackViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (uiState.profile.darkModePreference) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Storage Access Framework launchers (zero broad storage permissions!)
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsv(it) } }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { viewModel.exportPdf(it) } }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.backupJson(it) } }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.restoreJson(it) } }

    PennyTrackTheme(darkTheme = useDarkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppRoute.Home.route
        val isTopLevelTab = BottomNavTabs.any { it.route == currentRoute }

        var showTxEditor by remember { mutableStateOf(false) }
        var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
        var defaultTxType by remember { mutableStateOf("EXPENSE") }
        var showAlertsSheet by remember { mutableStateOf(false) }
        var showCustomDateSheet by remember { mutableStateOf(false) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (isTopLevelTab && currentRoute != AppRoute.Profile.route && currentRoute != AppRoute.Statistics.route) {
                    FloatingActionButton(
                        onClick = {
                            editingTx = null
                            defaultTxType = "EXPENSE"
                            showTxEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah transaksi"
                        )
                    }
                }
            },
            bottomBar = {
                if (isTopLevelTab) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (icon != null) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Crossfade(targetState = true, label = "nav_host") { _ ->
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Home.route
                    ) {
                        composable(AppRoute.Home.route) {
                            HomeScreen(
                                uiState = uiState,
                                onSelectPeriod = { viewModel.setPeriodFilter(it) },
                                onOpenCustomRange = { showCustomDateSheet = true },
                                onOpenAddTransaction = { initialType ->
                                    editingTx = null
                                    defaultTxType = initialType
                                    showTxEditor = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showTxEditor = true
                                },
                                onOpenAlerts = { showAlertsSheet = true },
                                onNavigateToWallets = { navController.navigate(AppRoute.Wallets.route) },
                                onNavigateToDebtsBills = { navController.navigate(AppRoute.DebtsBills.route) },
                                onNavigateToHealth = { navController.navigate(AppRoute.Health.route) },
                                onNavigateToTransactions = {
                                    navController.navigate(AppRoute.Transactions.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onNavigateToBudget = {
                                    navController.navigate(AppRoute.Budget.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable(AppRoute.Transactions.route) {
                            TransactionsScreen(
                                uiState = uiState,
                                onAddTransaction = { initialType ->
                                    editingTx = null
                                    defaultTxType = initialType
                                    showTxEditor = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showTxEditor = true
                                },
                                onOpenCustomRange = { showCustomDateSheet = true },
                                onSelectPeriod = { viewModel.setPeriodFilter(it) }
                            )
                        }

                        composable(AppRoute.Budget.route) {
                            BudgetAndGoalsScreen(
                                uiState = uiState,
                                onSaveBudget = { viewModel.saveBudget(it) },
                                onDeleteBudget = { viewModel.deleteBudget(it) },
                                onSaveGoal = { viewModel.saveGoal(it) },
                                onDeleteGoal = { viewModel.deleteGoal(it) },
                                onContributeGoal = { gId, wId, amt -> viewModel.contributeGoal(gId, wId, amt) }
                            )
                        }

                        composable(AppRoute.Statistics.route) {
                            StatisticsScreen(
                                uiState = uiState,
                                onSelectPeriod = { viewModel.setPeriodFilter(it) },
                                onOpenCustomRange = { showCustomDateSheet = true },
                                onExportPdf = {
                                    pdfExportLauncher.launch("PennyTrack_Laporan_${DateUtils.currentMonthYear()}.pdf")
                                },
                                onExportCsv = {
                                    csvExportLauncher.launch("PennyTrack_Transaksi_${DateUtils.currentMonthYear()}.csv")
                                }
                            )
                        }

                        composable(AppRoute.Profile.route) {
                            ProfileScreen(
                                uiState = uiState,
                                onUpdateProfile = { viewModel.updateProfile(it) },
                                onNavigateToWallets = { navController.navigate(AppRoute.Wallets.route) },
                                onNavigateToDebtsBills = { navController.navigate(AppRoute.DebtsBills.route) },
                                onNavigateToHealth = { navController.navigate(AppRoute.Health.route) },
                                onBackupJson = {
                                    backupLauncher.launch("PennyTrack_Backup_${DateUtils.currentMonthYear()}.json")
                                },
                                onRestoreJson = {
                                    restoreLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onClearAllData = { viewModel.clearAllData() }
                            )
                        }

                        composable(AppRoute.Wallets.route) {
                            WalletsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onSaveWallet = { viewModel.saveWallet(it) },
                                onArchiveWallet = { viewModel.archiveWallet(it) },
                                onTransfer = { src, dst, amt, title, notes ->
                                    viewModel.transfer(src, dst, amt, title, notes)
                                }
                            )
                        }

                        composable(AppRoute.DebtsBills.route) {
                            DebtsAndBillsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onSaveDebt = { viewModel.saveDebt(it) },
                                onDeleteDebt = { viewModel.deleteDebt(it) },
                                onPayDebt = { dId, wId, amt -> viewModel.payDebt(dId, wId, amt) },
                                onSaveBill = { viewModel.saveBill(it) },
                                onDeleteBill = { viewModel.deleteBill(it) },
                                onPayBill = { bId, wId -> viewModel.payBill(bId, wId) }
                            )
                        }

                        composable(AppRoute.Health.route) {
                            HealthAnalysisScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }

        if (showTxEditor) {
            TransactionEditorSheet(
                existing = editingTx,
                initialType = defaultTxType,
                wallets = uiState.wallets,
                categories = uiState.categories,
                onDismiss = { showTxEditor = false },
                onSave = { tx, isEdit -> viewModel.saveTransaction(tx, isEdit) },
                onDelete = { tx -> viewModel.deleteTransaction(tx) }
            )
        }

        if (showAlertsSheet) {
            AlertsBottomSheet(
                alerts = uiState.alerts,
                onDismiss = { showAlertsSheet = false }
            )
        }

        if (showCustomDateSheet) {
            CustomDateRangeSheet(
                initialStartEpoch = uiState.periodRange.customStartEpoch,
                initialEndEpoch = uiState.periodRange.customEndEpoch,
                onDismiss = { showCustomDateSheet = false },
                onApply = { start, end -> viewModel.setCustomDateRange(start, end) }
            )
        }
    }
}
