package com.glympse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChartOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.glympse.data.local.TransactionEntity
import com.glympse.ui.components.BudgetEditorBottomSheet
import com.glympse.ui.components.ManualCashEntryBottomSheet
import com.glympse.ui.components.NotificationsCenterBottomSheet
import com.glympse.ui.components.TimePeriodPickerDialog
import com.glympse.ui.components.TransactionDetailBottomSheet
import com.glympse.ui.screens.AnalyticsScreen
import com.glympse.ui.screens.HomeDashboardScreen
import com.glympse.ui.screens.SettingsScreen
import com.glympse.ui.screens.TransactionsExplorerScreen
import com.glympse.ui.theme.ActiveAccentSurface
import com.glympse.ui.theme.DockBorderColor
import com.glympse.ui.theme.DockSurfaceBg
import com.glympse.ui.theme.GlympseTheme
import com.glympse.ui.theme.GlympseThemeState
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.SapphireDeepest
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.GlympseViewModel
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

// Type-safe Navigation Compose Routes
@Serializable
object DashboardRoute

@Serializable
object ExplorerRoute

@Serializable
object AnalyticsRoute

@Serializable
object SettingsRoute

private fun NavDestination?.tabOrderIndex(): Int = when {
    this == null -> 0
    hasRoute(DashboardRoute::class) -> 0
    hasRoute(ExplorerRoute::class) -> 1
    hasRoute(AnalyticsRoute::class) -> 3
    hasRoute(SettingsRoute::class) -> 4
    else -> 0
}

class MainActivity : ComponentActivity() {

    private val viewModel: GlympseViewModel by viewModels {
        val app = application as GlympseApplication
        GlympseViewModel.provideFactory(
            repository = app.repository,
            inboxScanner = app.inboxScanner,
            preferencesManager = app.preferencesManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
            GlympseTheme(
                themeMode = appPreferences.themeMode,
                colorTheme = appPreferences.colorTheme,
                animateAmbientGlows = appPreferences.ambientGlowAnimationEnabled
            ) {
                val isDark = GlympseThemeState.isDarkMode
                LaunchedEffect(isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                }
                GlympseApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GlympseApp(viewModel: GlympseViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val chartMode by viewModel.chartMode.collectAsStateWithLifecycle()
    val selectedWindowDays by viewModel.selectedScanWindowDays.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanSummary by viewModel.lastScanSummary.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val rawSearchInput by viewModel.rawSearchInput.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val selectedTransaction by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val showManualCashSheet by viewModel.showManualCashSheet.collectAsStateWithLifecycle()
    val showBudgetEditorSheet by viewModel.showBudgetEditorSheet.collectAsStateWithLifecycle()
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsStateWithLifecycle()
    val showTimePeriodPicker by viewModel.showTimePeriodPicker.collectAsStateWithLifecycle()
    val merchantRules by viewModel.merchantRules.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()

    // Always scan SMS when the app is opened (whether background scan is enabled or disabled):
    // - First time opened: scans ALL messages
    // - Subsequent opens: scans last 7 days
    val autoScanPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val readGranted = grants[Manifest.permission.READ_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        if (readGranted) {
            viewModel.autoScanOnAppLaunchIfEnabled()
        }
    }

    LaunchedEffect(Unit) {
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasSmsPermission) {
            viewModel.autoScanOnAppLaunchIfEnabled()
        } else {
            val perms = buildList {
                add(Manifest.permission.READ_SMS)
                add(Manifest.permission.RECEIVE_SMS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            autoScanPermissionLauncher.launch(perms)
        }
    }

    // Pre-warm deferred UI formatters and icon vectors during idle frames after startup
    // so the very first switch to Ledger, Analytics, or Settings is jank-free.
    LaunchedEffect(Unit) {
        delay(350L)
        withFrameNanos {}
        com.glympse.ui.components.warmUpDeferredUiAssets()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = SapphireDeepest,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Directional Horizontal Slide Screen Switching in NavHost (synced with bottom bar tab order)
            NavHost(
                navController = navController,
                startDestination = DashboardRoute,
                enterTransition = {
                    val fromIdx = initialState.destination.tabOrderIndex()
                    val toIdx = targetState.destination.tabOrderIndex()
                    val direction = if (toIdx >= fromIdx) 1 else -1
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> direction * fullWidth },
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    )
                },
                exitTransition = {
                    val fromIdx = initialState.destination.tabOrderIndex()
                    val toIdx = targetState.destination.tabOrderIndex()
                    val direction = if (toIdx >= fromIdx) -1 else 1
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> direction * fullWidth },
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    )
                },
                popEnterTransition = {
                    val fromIdx = initialState.destination.tabOrderIndex()
                    val toIdx = targetState.destination.tabOrderIndex()
                    val direction = if (toIdx >= fromIdx) 1 else -1
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> direction * fullWidth },
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    )
                },
                popExitTransition = {
                    val fromIdx = initialState.destination.tabOrderIndex()
                    val toIdx = targetState.destination.tabOrderIndex()
                    val direction = if (toIdx >= fromIdx) -1 else 1
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> direction * fullWidth },
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                composable<DashboardRoute> {
                    HomeDashboardScreen(
                        metrics = metrics,
                        chartMode = chartMode,
                        selectedWindowDays = selectedWindowDays,
                        isScanning = isScanning,
                        scanSummary = scanSummary,
                        onShiftMonth = viewModel::shiftMonth,
                        onOpenTimePeriodPicker = { viewModel.setShowTimePeriodPicker(true) },
                        onOpenNotificationsSheet = { viewModel.setShowNotificationsSheet(true) },
                        onChartModeChange = viewModel::setChartMode,
                        onSelectWindowDays = viewModel::setScanWindowDays,
                        onScanRealInbox = viewModel::scanDeviceSmsInbox,
                        onLoadSampleBatch = viewModel::loadRealisticSampleBatch,
                        onOpenBudgetEditor = { viewModel.setShowBudgetEditorSheet(true) },
                        onQuickAddBudget = viewModel::adjustOverallBudgetByDelta,
                        onOpenManualCashSheet = { viewModel.setShowManualCashSheet(true) },
                        onTransactionClick = viewModel::selectTransaction,
                        onViewAllTransactionsClick = {
                            navController.navigate(ExplorerRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onSelectDashboardAccount = viewModel::selectDashboardAccount,
                        onFilterByTransactionType = { txnType ->
                            // Point 1: Preserve the active selected time period when clicking Income / Self-Transfer!
                            viewModel.filterByTypeFromDashboard(txnType)
                            navController.navigate(ExplorerRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable<ExplorerRoute> {
                    TransactionsExplorerScreen(
                        transactions = filteredTransactions,
                        accounts = allAccounts,
                        rawSearchInput = rawSearchInput,
                        filterState = filterState,
                        periodDisplayLabel = metrics.periodDisplayLabel,
                        selectedYearMonthLabel = CurrencyAndDateFormatter.formatMonthYear(metrics.yearMonth),
                        currentPeriodMode = metrics.periodMode,
                        onShiftMonth = viewModel::shiftMonth,
                        onOpenTimePeriodPicker = { viewModel.setShowTimePeriodPicker(true) },
                        onTempPeriodFilterChange = viewModel::updateTempPeriodFilter,
                        onSearchChange = viewModel::updateSearchInput,
                        onTypeFilterChange = viewModel::updateTypeFilter,
                        onChannelFilterChange = viewModel::updateChannelFilter,
                        onCategoryFilterChange = viewModel::updateCategoryFilter,
                        onAccountFilterChange = viewModel::updateAccountFilter,
                        onClearFilters = viewModel::clearAllFilters,
                        onTransactionClick = viewModel::selectTransaction,
                        categories = appPreferences.categories
                    )
                }

                composable<AnalyticsRoute> {
                    AnalyticsScreen(
                        metrics = metrics,
                        onShiftMonth = viewModel::shiftMonth,
                        onOpenTimePeriodPicker = { viewModel.setShowTimePeriodPicker(true) },
                        onCategoryClick = { categoryName ->
                            // Point 1: Preserve the active selected time period when clicking a category bubble/card!
                            viewModel.filterByCategoryFromAnalytics(categoryName)
                            navController.navigate(ExplorerRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        },
                        onViewAllClick = {
                            navController.navigate(ExplorerRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        merchantRules = merchantRules,
                        selectedWindowDays = selectedWindowDays,
                        isScanning = isScanning,
                        scanSummary = scanSummary,
                        appPreferences = appPreferences,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onSelectColorTheme = viewModel::setColorTheme,
                        onToggleAmbientGlowAnimation = viewModel::setAmbientGlowAnimationEnabled,
                        onToggleBackgroundSmsScan = { enabled ->
                            viewModel.setBackgroundSmsScanEnabled(context, enabled)
                        },
                        onSelectBackgroundScanMode = { mode ->
                            viewModel.setBackgroundScanMode(context, mode)
                        },
                        onToggleMasterNotifications = viewModel::setNotificationsEnabled,
                        onSendSampleNotification = {
                            viewModel.sendSampleTestNotification(context)
                        },
                        onSelectWindowDays = viewModel::setScanWindowDays,
                        onScanRealInbox = viewModel::scanDeviceSmsInbox,
                        onLoadSampleBatch = viewModel::loadRealisticSampleBatch,
                        onRemoveSampleBatch = viewModel::removeRealisticSampleBatch,
                        onDeleteMerchantRule = viewModel::deleteMerchantRule,
                        onAddCategory = viewModel::addCustomCategory,
                        onUpdateCategory = viewModel::updateCustomCategory,
                        onDeleteCategory = viewModel::deleteCustomCategory,
                        onResetCategories = viewModel::resetCategoriesToDefault,
                        onExportJsonRequest = viewModel::exportJsonToCallback,
                        onExportCsvRequest = viewModel::exportCsvToCallback,
                        onImportJsonContent = viewModel::importJsonBackup
                    )
                }
            }

            // ================================================================
            // FLOATING BLURRED GLASS CAPSULE BOTTOM DOCK
            // ================================================================
            FloatingCapsuleDock(
                isDashboardSelected = currentDestination?.hasRoute(DashboardRoute::class) == true,
                isExplorerSelected = currentDestination?.hasRoute(ExplorerRoute::class) == true,
                isAnalyticsSelected = currentDestination?.hasRoute(AnalyticsRoute::class) == true,
                isSettingsSelected = currentDestination?.hasRoute(SettingsRoute::class) == true,
                onNavigateDashboard = {
                    navController.navigate(DashboardRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateExplorer = {
                    navController.navigate(ExplorerRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onOpenQuickCashEntry = {
                    viewModel.setShowManualCashSheet(true)
                },
                onNavigateAnalytics = {
                    navController.navigate(AnalyticsRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateSettings = {
                    navController.navigate(SettingsRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 5.dp)
            )

            var cachedTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
            if (selectedTransaction != null) {
                cachedTransaction = selectedTransaction
            }

            val sheetEnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            val sheetEnterTransition = slideInVertically(
                animationSpec = tween(durationMillis = 360, easing = sheetEnterEasing)
            ) { fullHeight -> fullHeight }
            val sheetExitTransition = slideOutVertically(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) { fullHeight -> fullHeight }

            AnimatedVisibility(
                visible = showBudgetEditorSheet,
                enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
            ) {
                BudgetEditorBottomSheet(
                    monthLabel = CurrencyAndDateFormatter.formatMonthYear(metrics.yearMonth),
                    currentOverallLimit = metrics.baseMonthlyBudgetLimit,
                    currentCategoryLimits = metrics.baseCategoryBudgetLimits,
                    currentCategorySpend = metrics.categoryBreakdown,
                    categories = appPreferences.categories,
                    onDismiss = { viewModel.setShowBudgetEditorSheet(false) },
                    onSaveBudget = viewModel::saveMonthlyBudget,
                    sheetModifier = Modifier.animateEnterExit(
                        enter = sheetEnterTransition,
                        exit = sheetExitTransition
                    )
                )
            }

            AnimatedVisibility(
                visible = showManualCashSheet,
                enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
            ) {
                ManualCashEntryBottomSheet(
                    onDismiss = { viewModel.setShowManualCashSheet(false) },
                    onSaveManualTransaction = viewModel::addManualCashTransaction,
                    categories = appPreferences.categories,
                    sheetModifier = Modifier.animateEnterExit(
                        enter = sheetEnterTransition,
                        exit = sheetExitTransition
                    )
                )
            }

            AnimatedVisibility(
                visible = showNotificationsSheet,
                enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
            ) {
                NotificationsCenterBottomSheet(
                    notifications = metrics.notifications,
                    onClearAll = viewModel::clearNotifications,
                    onOpenBudgetSettings = {
                        viewModel.setShowNotificationsSheet(false)
                        viewModel.setShowBudgetEditorSheet(true)
                    },
                    onDismiss = { viewModel.setShowNotificationsSheet(false) },
                    sheetModifier = Modifier.animateEnterExit(
                        enter = sheetEnterTransition,
                        exit = sheetExitTransition
                    )
                )
            }

            AnimatedVisibility(
                visible = selectedTransaction != null,
                enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
            ) {
                cachedTransaction?.let { txn ->
                    TransactionDetailBottomSheet(
                        transaction = txn,
                        onDismiss = { viewModel.selectTransaction(null) },
                        onSaveChanges = { newCategory, newMerchant, newNotes, newType, saveRule ->
                            viewModel.updateTransactionDetails(
                                transaction = txn,
                                newCategory = newCategory,
                                newMerchantName = newMerchant,
                                newNotes = newNotes,
                                newType = newType,
                                saveMerchantRule = saveRule
                            )
                        },
                        onDelete = viewModel::deleteTransaction,
                        categories = appPreferences.categories,
                        sheetModifier = Modifier.animateEnterExit(
                            enter = sheetEnterTransition,
                            exit = sheetExitTransition
                        )
                    )
                }
            }
        }

        // Shared Dialogs
        if (showTimePeriodPicker) {
            TimePeriodPickerDialog(
                currentPeriodMode = metrics.periodMode,
                currentYearMonth = metrics.yearMonth,
                onSelectPeriodMode = viewModel::selectHomePeriodMode,
                onSelectSpecificMonth = viewModel::selectSpecificYearMonth,
                onDismiss = { viewModel.setShowTimePeriodPicker(false) }
            )
        }
    }
}

/**
 * Floating 5-Icon Blurred Frosted Alabaster-White Capsule Navigation Dock:
 * - Background shifted towards pure alabaster white with multi-layer frosted glass blur (`28.dp`)
 * - Animated spring scale & color transitions when switching tabs
 * - Order: 1. Overview | 2. Ledger | 3. Quick Cash Entry (Center) | 4. Analytics | 5. Settings
 */
@Composable
private fun FloatingCapsuleDock(
    isDashboardSelected: Boolean,
    isExplorerSelected: Boolean,
    isAnalyticsSelected: Boolean,
    isSettingsSelected: Boolean,
    onNavigateDashboard: () -> Unit,
    onNavigateExplorer: () -> Unit,
    onOpenQuickCashEntry: () -> Unit,
    onNavigateAnalytics: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = GlympseThemeState.isDarkMode
    val dockBase = DockSurfaceBg
    val capsuleGradientColors = if (isDark) {
        listOf(
            dockBase.copy(alpha = 0.96f),
            dockBase.copy(alpha = 0.92f),
            dockBase.copy(alpha = 0.96f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.95f),
            dockBase.copy(alpha = 0.92f),
            Color.White.copy(alpha = 0.95f)
        )
    }
    val capsuleRowBg = dockBase.copy(alpha = if (isDark) 0.90f else 0.88f)
    val capsuleBorderColor = if (isDark) {
        DockBorderColor.copy(alpha = 0.85f)
    } else {
        DockBorderColor
    }

    // Determine which of the 5 dock slots (0..4) is active so a SINGLE circle smoothly glides across tabs:
    // Slot 0 = Overview | Slot 1 = Ledger | Slot 2 = Quick Cash Entry | Slot 3 = Analytics | Slot 4 = Settings
    val selectedSlotIndex = when {
        isDashboardSelected -> 0
        isExplorerSelected -> 1
        isAnalyticsSelected -> 3
        isSettingsSelected -> 4
        else -> 0
    }
    val itemSize = 56.dp
    val itemSpacing = 6.dp
    val indicatorOffsetX by animateDpAsState(
        targetValue = (itemSize + itemSpacing) * selectedSlotIndex,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "slidingCircleIndicatorOffset"
    )

    Box(
        modifier = modifier
            .height(60.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(50),
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
            )
            .clip(RoundedCornerShape(50))
    ) {
        // Frosted Capsule Backdrop Gradient Layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = capsuleGradientColors
                    )
                )
        )

        // Luminous Frosted Glass Capsule Container with Single Gliding Active Circle
        Box(
            modifier = Modifier
                .height(60.dp)
                .background(capsuleRowBg)
                .border(
                    width = 1.dp,
                    color = capsuleBorderColor,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Single Shared Highlight Circle that smoothly slides horizontally to the selected tab!
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .size(itemSize)
                    .clip(CircleShape)
                    .background(ActiveAccentSurface)
            )

            // Foreground Row of 5 Dock Icons
            Row(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1st: Overview
                DockIconItem(
                    icon = Icons.Outlined.CreditCard,
                    contentDescription = "Overview",
                    selected = isDashboardSelected,
                    onClick = onNavigateDashboard,
                    testTag = "nav_overview"
                )
                // 2nd: Ledger & Raw SMS
                DockIconItem(
                    icon = Icons.Default.SwapVert,
                    contentDescription = "Ledger",
                    selected = isExplorerSelected,
                    onClick = onNavigateExplorer,
                    testTag = "nav_ledger"
                )
                // 3rd (Center): Quick Cash Entry
                DockIconItem(
                    icon = Icons.Default.QrCodeScanner,
                    contentDescription = "Quick Cash Entry",
                    selected = false,
                    onClick = onOpenQuickCashEntry,
                    testTag = "fab_cash_entry"
                )
                // 4th: Analytics / Categories
                DockIconItem(
                    icon = Icons.Default.PieChartOutline,
                    contentDescription = "Analytics",
                    selected = isAnalyticsSelected,
                    onClick = onNavigateAnalytics,
                    testTag = "nav_analytics"
                )
                // 5th: Settings
                DockIconItem(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    selected = isSettingsSelected,
                    onClick = onNavigateSettings,
                    testTag = "nav_settings"
                )
            }
        }
    }
}

@Composable
private fun DockIconItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val animatedIconTint by animateColorAsState(
        targetValue = if (selected) Color.White else InkBlack.copy(alpha = 0.88f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "dockIconTint"
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = animatedIconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}
