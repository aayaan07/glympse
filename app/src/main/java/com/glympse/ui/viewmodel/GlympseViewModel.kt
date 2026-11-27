package com.glympse.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.glympse.data.local.AccountEntity
import com.glympse.data.local.AppColorTheme
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.AppPreferencesState
import com.glympse.data.local.AppThemeMode
import com.glympse.data.local.BackgroundScanMode
import com.glympse.data.local.BudgetEntity
import com.glympse.data.local.CustomCategoryItem
import com.glympse.data.local.MerchantRuleEntity
import com.glympse.data.local.TransactionEntity
import com.glympse.data.notification.BudgetNotificationHelper
import com.glympse.data.repository.BatchIngestSummary
import com.glympse.data.repository.ExpenseRepository
import com.glympse.data.sms.RealisticSmsSamples
import com.glympse.data.sms.SmsBackgroundScheduler
import com.glympse.data.sms.SmsInboxScanner
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import com.glympse.ui.util.CurrencyAndDateFormatter
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DashboardChartMode(val label: String) {
    DAILY_7D("7D Spend"),
    DAILY_30D("30D Trend"),
    CATEGORY("Categories")
}

enum class DateRangeFilter(val label: String, val days: Int?) {
    ALL("All Time", null),
    THIS_MONTH("This Month", -1),
    LAST_30D("Last 30D", 30),
    LAST_7D("Last 7D", 7)
}

enum class HomePeriodMode(val shortLabel: String) {
    SPECIFIC_MONTH("Month"),
    THIS_WEEK("This Week (7D)"),
    LAST_30_DAYS("Last 30 Days"),
    LAST_90_DAYS("Last 90 Days"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

data class DailySpendPoint(
    val date: LocalDate,
    val label: String,
    val amount: Double
)

data class CategorySpendSummary(
    val categoryName: String,
    val colorHex: Long,
    val amount: Double,
    val percentage: Float,
    val transactionCount: Int,
    val budgetLimit: Double?,
    val iconKey: String? = null
)

data class MerchantSpendSummary(
    val merchantName: String,
    val vpa: String?,
    val category: String,
    val totalAmount: Double,
    val transactionCount: Int
)

data class AccountCardUiModel(
    val account: AccountEntity,
    val monthlySpend: Double,
    val monthlyIncome: Double,
    val transactionCount: Int
)

data class HeatmapDayCell(
    val date: LocalDate,
    val spendAmount: Double,
    val intensityLevel: Int // 0..4
)

data class TransactionFilterState(
    val searchQuery: String = "",
    val dateRange: DateRangeFilter = DateRangeFilter.THIS_MONTH,
    val tempPeriodOverride: HomePeriodMode? = null,
    val selectedType: TransactionType? = null,
    val selectedChannel: PaymentChannel? = null,
    val selectedCategory: String? = null,
    val selectedAccountKey: String? = null
)

enum class NotificationKind {
    BUDGET_ALERT
}

data class AppNotificationItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val kind: NotificationKind,
    val isRead: Boolean = false
)

@SuppressLint("NewApi")
@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class GlympseViewModel(
    private val repository: ExpenseRepository,
    private val inboxScanner: SmsInboxScanner,
    private val preferencesManager: AppPreferencesManager? = null
) : ViewModel() {

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    // ========================================================================
    // App Preferences (Auto-Scan SMS on Launch & Customizable Notifications)
    // ========================================================================
    private val _fallbackPrefs = MutableStateFlow(AppPreferencesState())
    val appPreferences: StateFlow<AppPreferencesState> =
        preferencesManager?.preferencesFlow ?: _fallbackPrefs.asStateFlow()

    private val _customSampleNotifications = MutableStateFlow<List<AppNotificationItem>>(emptyList())
    private var hasAutoScannedThisSession: Boolean = false

    // ========================================================================
    // Onboarding & Sync State
    // ========================================================================
    private val _selectedScanWindowDays = MutableStateFlow<Int?>(30)
    val selectedScanWindowDays: StateFlow<Int?> = _selectedScanWindowDays.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _lastScanSummary = MutableStateFlow<BatchIngestSummary?>(null)
    val lastScanSummary: StateFlow<BatchIngestSummary?> = _lastScanSummary.asStateFlow()

    private val _showSyncSheet = MutableStateFlow(false)
    val showSyncSheet: StateFlow<Boolean> = _showSyncSheet.asStateFlow()

    // ========================================================================
    // Shared Modals State (Manual Cash Entry, Transaction Detail, Budget, Notifications, Period Picker)
    // ========================================================================
    private val _showManualCashSheet = MutableStateFlow(false)
    val showManualCashSheet: StateFlow<Boolean> = _showManualCashSheet.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<TransactionEntity?>(null)
    val selectedTransaction: StateFlow<TransactionEntity?> = _selectedTransaction.asStateFlow()

    private val _showBudgetEditorSheet = MutableStateFlow(false)
    val showBudgetEditorSheet: StateFlow<Boolean> = _showBudgetEditorSheet.asStateFlow()

    private val _showNotificationsSheet = MutableStateFlow(false)
    val showNotificationsSheet: StateFlow<Boolean> = _showNotificationsSheet.asStateFlow()

    private val _showTimePeriodPicker = MutableStateFlow(false)
    val showTimePeriodPicker: StateFlow<Boolean> = _showTimePeriodPicker.asStateFlow()

    private val _dismissedNotificationIds = MutableStateFlow<Set<String>>(emptySet())

    // ========================================================================
    // Global Synced Time Period & Account Filter
    // ========================================================================
    private val _selectedYearMonth = MutableStateFlow(YearMonth.now())
    val selectedYearMonth: StateFlow<YearMonth> = _selectedYearMonth.asStateFlow()

    private val _homePeriodMode = MutableStateFlow(HomePeriodMode.SPECIFIC_MONTH)
    val homePeriodMode: StateFlow<HomePeriodMode> = _homePeriodMode.asStateFlow()

    private val _selectedDashboardAccountId = MutableStateFlow<String?>(null) // null = All Accounts
    val selectedDashboardAccountId: StateFlow<String?> = _selectedDashboardAccountId.asStateFlow()

    private val _chartMode = MutableStateFlow(DashboardChartMode.DAILY_7D)
    val chartMode: StateFlow<DashboardChartMode> = _chartMode.asStateFlow()

    // ========================================================================
    // Explorer Filter State
    // ========================================================================
    private val _filterState = MutableStateFlow(TransactionFilterState())
    val filterState: StateFlow<TransactionFilterState> = _filterState.asStateFlow()

    private val _rawSearchInput = MutableStateFlow("")
    val rawSearchInput: StateFlow<String> = _rawSearchInput.asStateFlow()

    init {
        viewModelScope.launch {
            // Automatically purge any previously ingested false-positive bill alerts (e.g. Airtel Black overdue)
            // and upgrade existing SMS transactions with the improved 3-stage parser rules
            repository.reconcileStoredSmsTransactions()
        }
        viewModelScope.launch {
            _rawSearchInput
                .debounce(220L)
                .collect { debounced ->
                    _filterState.update { it.copy(searchQuery = debounced) }
                }
        }
    }

    val merchantRules: StateFlow<List<MerchantRuleEntity>> = repository.merchantRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ========================================================================
    // Reactive Database Streams
    // ========================================================================
    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAccounts: StateFlow<List<AccountEntity>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeBudget: StateFlow<BudgetEntity?> = _selectedYearMonth
        .flatMapLatest { ym -> repository.observeBudgetForMonth(ym.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // ========================================================================
    // Derived Dashboard & Analytics State
    // ========================================================================
    data class DashboardMetrics(
        val yearMonth: YearMonth = YearMonth.now(),
        val periodMode: HomePeriodMode = HomePeriodMode.SPECIFIC_MONTH,
        val periodDisplayLabel: String = "",
        val selectedAccountId: String? = null,
        val monthExpense: Double = 0.0,
        val monthIncome: Double = 0.0,
        val monthSelfTransfer: Double = 0.0,
        val netCashflow: Double = 0.0,
        val dailyAverageSpend: Double = 0.0,
        val safeDailySpendAllowance: Double = 0.0,
        val remainingDaysInMonth: Int = 1,
        val baseMonthlyBudgetLimit: Double = 45000.0,
        val baseCategoryBudgetLimits: Map<String, Double> = emptyMap(),
        val overallBudgetLimit: Double = 45000.0,
        val categoryBudgetLimits: Map<String, Double> = emptyMap(),
        val budgetMultiplier: Double = 1.0,
        val budgetCardTitle: String = "Monthly Budget",
        val budgetCeilingLabel: String = "monthly ceiling",
        val budgetFraction: Float = 0f,
        val daily7dPoints: List<DailySpendPoint> = emptyList(),
        val daily30dPoints: List<DailySpendPoint> = emptyList(),
        val categoryBreakdown: List<CategorySpendSummary> = emptyList(),
        val topMerchants: List<MerchantSpendSummary> = emptyList(),
        val accountCards: List<AccountCardUiModel> = emptyList(),
        val heatmapCells: List<HeatmapDayCell> = emptyList(),
        val recentGrouped: Map<String, List<TransactionEntity>> = emptyMap(),
        val notifications: List<AppNotificationItem> = emptyList(),
        val totalTransactionCount: Int = 0
    )

    private data class PeriodControlBundle(
        val ym: YearMonth,
        val mode: HomePeriodMode,
        val accountId: String?,
        val dismissedNotifs: Set<String>,
        val prefs: AppPreferencesState,
        val sampleNotifs: List<AppNotificationItem>
    )

    private val periodControls = combine(
        combine(_selectedYearMonth, _homePeriodMode, _selectedDashboardAccountId) { ym, mode, accId ->
            Triple(ym, mode, accId)
        },
        _dismissedNotificationIds,
        appPreferences,
        _customSampleNotifications
    ) { (ym, mode, accId), dismissed, prefs, sampleNotifs ->
        PeriodControlBundle(ym, mode, accId, dismissed, prefs, sampleNotifs)
    }

    private fun computePeriodWindow(
        periodMode: HomePeriodMode,
        ym: YearMonth
    ): Quad<Long, Long, String, Int> {
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now(zone)

        return when (periodMode) {
            HomePeriodMode.SPECIFIC_MONTH -> {
                val s = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val e = ym.atEndOfMonth().atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                val days = if (ym == YearMonth.from(today)) max(1, today.dayOfMonth) else ym.lengthOfMonth()
                Quad(s, e, CurrencyAndDateFormatter.formatMonthYear(ym), days)
            }
            HomePeriodMode.THIS_WEEK -> {
                val s = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
                Quad(s, nowMs, "This Week (7D)", 7)
            }
            HomePeriodMode.LAST_30_DAYS -> {
                val s = today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
                Quad(s, nowMs, "Last 30 Days", 30)
            }
            HomePeriodMode.LAST_90_DAYS -> {
                val s = today.minusDays(89).atStartOfDay(zone).toInstant().toEpochMilli()
                Quad(s, nowMs, "Last 90 Days", 90)
            }
            HomePeriodMode.THIS_YEAR -> {
                val startOfYear = LocalDate.of(today.year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                Quad(startOfYear, nowMs, "Year ${today.year}", max(1, today.dayOfYear))
            }
            HomePeriodMode.ALL_TIME -> {
                Quad(0L, Long.MAX_VALUE, "All Time", 30)
            }
        }
    }

    /**
     * Robustly matches a transaction to an AccountEntity on real phones where SMS headers
     * or bank names may vary slightly or where accountLast4 is 3 digits (XXX101) vs 4 digits (000009101).
     */
    private fun doesTransactionBelongToAccount(
        txn: TransactionEntity,
        acc: AccountEntity,
        allAccounts: List<AccountEntity>
    ): Boolean {
        if (acc.accountLast4.equals("CASH", ignoreCase = true) || acc.accountType.name == "CASH") {
            return txn.channel == PaymentChannel.CASH ||
                txn.accountLast4.equals("CASH", ignoreCase = true) ||
                txn.bankName.equals("Cash Wallet", ignoreCase = true)
        }

        val accDigits = acc.accountLast4.filter { it.isDigit() }.takeLast(4)
        val txnDigits = txn.accountLast4?.filter { it.isDigit() }?.takeLast(4).orEmpty()
        val sameBank = txn.bankName.equals(acc.bankName, ignoreCase = true) ||
            txn.bankName.contains(acc.bankName, ignoreCase = true) ||
            acc.bankName.contains(txn.bankName, ignoreCase = true)

        // 1. If both have trailing digits, match by exact digits OR by last-3 digits on the same bank (e.g. XXX101 vs 000009101)
        if (accDigits.isNotEmpty() && txnDigits.isNotEmpty()) {
            if (accDigits == txnDigits) {
                val duplicateLast4AcrossDifferentBanks = allAccounts.count {
                    it.accountLast4.filter { ch -> ch.isDigit() }.takeLast(4) == accDigits
                } > 1
                return if (duplicateLast4AcrossDifferentBanks) sameBank else true
            }
            if (sameBank && accDigits.length >= 3 && txnDigits.length >= 3 && accDigits.takeLast(3) == txnDigits.takeLast(3)) {
                return true
            }
            return false
        }

        // 2. If transaction did not include accountLast4 in the SMS body, match by bankName
        if (txnDigits.isEmpty()) {
            return sameBank
        }

        return false
    }

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        allTransactions,
        allAccounts,
        periodControls,
        activeBudget,
        _lastScanSummary
    ) { transactions, accounts, controls, budgetEntity, scanSummary ->
        val ym = controls.ym
        val periodMode = controls.mode
        val selectedAccountId = controls.accountId
        val prefs = controls.prefs
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now(zone)

        val (startMs, endMs, basePeriodLabel, daysDenominator) = computePeriodWindow(periodMode, ym)

        val windowTxnsAllAccounts = transactions.filter { it.timestamp in startMs..endMs }

        // Build Account Pills strictly for the active time period window
        val accountCards = accounts.map { acc ->
            val windowAccTxns = windowTxnsAllAccounts.filter { txn ->
                doesTransactionBelongToAccount(txn, acc, accounts)
            }
            AccountCardUiModel(
                account = acc,
                monthlySpend = windowAccTxns.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
                monthlyIncome = windowAccTxns.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount },
                transactionCount = windowAccTxns.size
            )
        }.sortedWith(
            compareByDescending<AccountCardUiModel> { it.transactionCount }
                .thenByDescending { it.monthlySpend }
                .thenByDescending { it.account.lastUpdatedTimestamp }
        )

        // Filter transactions strictly by the selected time period and selected account pill
        val selectedAccountEntity = accounts.firstOrNull { it.id == selectedAccountId }
        val (periodTxns, periodLabel) = if (selectedAccountEntity == null) {
            windowTxnsAllAccounts to basePeriodLabel
        } else {
            val inWindow = windowTxnsAllAccounts.filter { txn ->
                doesTransactionBelongToAccount(txn, selectedAccountEntity, accounts)
            }
            inWindow to basePeriodLabel
        }

        val debitTxns = periodTxns.filter { it.type == TransactionType.DEBIT }
        val creditTxns = periodTxns.filter { it.type == TransactionType.CREDIT }
        val transferTxns = periodTxns.filter { it.type == TransactionType.SELF_TRANSFER }

        val monthExpense = debitTxns.sumOf { it.amount }
        val monthIncome = creditTxns.sumOf { it.amount }
        val monthSelfTransfer = transferTxns.sumOf { it.amount }
        val netCashflow = monthIncome - monthExpense
        val dailyAverage = monthExpense / daysDenominator.toDouble()

        val baseMonthlyLimit = budgetEntity?.overallLimit ?: 45000.0
        val baseCategoryLimits = budgetEntity?.let { repository.parseCategoryLimits(it.categoryLimitsJson) }
            ?: emptyMap()

        // Scale the monthly budget ceiling proportionally to the active time period:
        // - SPECIFIC_MONTH / LAST_30_DAYS: 1x monthly limit
        // - THIS_WEEK (7D): 0.25x monthly limit
        // - LAST_90_DAYS: 3x monthly limit
        // - THIS_YEAR: 12x monthly limit
        // - ALL_TIME: hidden (no limit card needed)
        val (budgetMultiplier, budgetCardTitle, budgetCeilingLabel) = when (periodMode) {
            HomePeriodMode.SPECIFIC_MONTH -> Triple(1.0, "Monthly Budget", "monthly ceiling")
            HomePeriodMode.THIS_WEEK -> Triple(0.25, "Weekly Budget (0.25x)", "weekly ceiling (0.25x monthly)")
            HomePeriodMode.LAST_30_DAYS -> Triple(1.0, "30-Day Budget (1x)", "30-day ceiling (1x monthly)")
            HomePeriodMode.LAST_90_DAYS -> Triple(3.0, "90-Day Budget (3x)", "90-day ceiling (3x monthly)")
            HomePeriodMode.THIS_YEAR -> Triple(12.0, "Yearly Budget (12x)", "yearly ceiling (12x monthly)")
            HomePeriodMode.ALL_TIME -> Triple(0.0, "All Time", "")
        }

        val overallLimit = if (budgetMultiplier > 0.0) baseMonthlyLimit * budgetMultiplier else baseMonthlyLimit
        val categoryLimits = if (budgetMultiplier > 0.0) {
            baseCategoryLimits.mapValues { (_, v) -> v * budgetMultiplier }
        } else {
            baseCategoryLimits
        }
        val budgetFraction = if (overallLimit > 0.0 && periodMode != HomePeriodMode.ALL_TIME) {
            (monthExpense / overallLimit).toFloat().coerceAtLeast(0f)
        } else {
            0f
        }

        val remainingDays = when (periodMode) {
            HomePeriodMode.SPECIFIC_MONTH -> {
                if (ym == YearMonth.from(today)) {
                    max(1, ym.lengthOfMonth() - today.dayOfMonth + 1)
                } else {
                    1
                }
            }
            HomePeriodMode.THIS_WEEK -> 7
            HomePeriodMode.LAST_30_DAYS -> 30
            HomePeriodMode.LAST_90_DAYS -> 90
            HomePeriodMode.THIS_YEAR -> max(1, today.lengthOfYear() - today.dayOfYear + 1)
            HomePeriodMode.ALL_TIME -> 30
        }
        val remainingBudget = (overallLimit - monthExpense).coerceAtLeast(0.0)
        val safeDailySpend = remainingBudget / remainingDays.toDouble()

        val spendByDate: Map<LocalDate, Double> = transactions
            .asSequence()
            .filter { it.type == TransactionType.DEBIT }
            .filter { txn ->
                selectedAccountEntity == null ||
                    doesTransactionBelongToAccount(txn, selectedAccountEntity, accounts)
            }
            .groupBy { CurrencyAndDateFormatter.toLocalDate(it.timestamp) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val referenceEndDate = if (periodMode == HomePeriodMode.SPECIFIC_MONTH && ym != YearMonth.from(today)) {
            ym.atEndOfMonth()
        } else {
            today
        }

        val daily7dPoints = (6 downTo 0).map { offset ->
            val d = referenceEndDate.minusDays(offset.toLong())
            DailySpendPoint(
                date = d,
                label = CurrencyAndDateFormatter.formatDayLabel(d),
                amount = spendByDate[d] ?: 0.0
            )
        }

        val daily30dPoints = (29 downTo 0).map { offset ->
            val d = referenceEndDate.minusDays(offset.toLong())
            DailySpendPoint(
                date = d,
                label = CurrencyAndDateFormatter.formatShortDay(d),
                amount = spendByDate[d] ?: 0.0
            )
        }

        val categoryBreakdown = debitTxns
            .groupBy { it.category }
            .map { (catName, list) ->
                val catTotal = list.sumOf { it.amount }
                val builtIn = BuiltInCategory.fromDisplayName(catName)
                val pct = if (monthExpense > 0.0) ((catTotal / monthExpense) * 100.0).toFloat() else 0f
                CategorySpendSummary(
                    categoryName = catName,
                    colorHex = builtIn.colorHex,
                    amount = catTotal,
                    percentage = pct,
                    transactionCount = list.size,
                    budgetLimit = categoryLimits[catName]
                )
            }
            .sortedByDescending { it.amount }

        val topMerchants = debitTxns
            .groupBy { it.merchantName.uppercase() }
            .map { (_, list) ->
                val first = list.first()
                MerchantSpendSummary(
                    merchantName = first.merchantName,
                    vpa = first.vpa,
                    category = first.category,
                    totalAmount = list.sumOf { it.amount },
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.totalAmount }
            .take(5)

        val maxDailySpend = (spendByDate.values.maxOrNull() ?: 1.0).coerceAtLeast(500.0)
        val heatmapCells = (83 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val amt = spendByDate[d] ?: 0.0
            val level = when {
                amt <= 0.0 -> 0
                amt < maxDailySpend * 0.15 -> 1
                amt < maxDailySpend * 0.40 -> 2
                amt < maxDailySpend * 0.70 -> 3
                else -> 4
            }
            HeatmapDayCell(date = d, spendAmount = amt, intensityLevel = level)
        }

        // Strictly show only transactions belonging to the active time period (never dump old all-time SMS into Current Month)
        val recentGrouped = periodTxns
            .sortedByDescending { it.timestamp }
            .take(20)
            .groupBy { CurrencyAndDateFormatter.formatDateGroupHeader(it.timestamp) }

        // Build Budget Alerts Only (all other notification categories removed)
        val notifications = if (!prefs.notificationsEnabled || !prefs.notifyBudgetAlerts) {
            controls.sampleNotifs.filterNot { it.id in controls.dismissedNotifs }
        } else {
            buildList {
                addAll(controls.sampleNotifs)
                val pct = (budgetFraction * 100f).roundToInt()
                if (periodMode != HomePeriodMode.ALL_TIME && monthExpense > 0.0 && pct >= 80) {
                    add(
                        AppNotificationItem(
                            id = "budget_alert_${ym}_$pct",
                            title = if (pct >= 100) "$budgetCardTitle Exceeded ($pct%)" else "Budget Threshold Alert ($pct%)",
                            subtitle = "Spent ${CurrencyAndDateFormatter.formatInr(monthExpense)} of ${CurrencyAndDateFormatter.formatInr(overallLimit)} limit.",
                            timestamp = nowMs,
                            kind = NotificationKind.BUDGET_ALERT
                        )
                    )
                }
                categoryBreakdown.forEach { cat ->
                    val limit = cat.budgetLimit
                    if (limit != null && limit > 0.0 && cat.amount >= limit * 0.8) {
                        val catPct = ((cat.amount / limit) * 100.0).roundToInt()
                        add(
                            AppNotificationItem(
                                id = "cat_budget_${cat.categoryName}",
                                title = "${cat.categoryName} at $catPct% of limit",
                                subtitle = "${CurrencyAndDateFormatter.formatInr(cat.amount)} spent of ${CurrencyAndDateFormatter.formatInr(limit)} target.",
                                timestamp = nowMs - 60_000L,
                                kind = NotificationKind.BUDGET_ALERT
                            )
                        )
                    }
                }
            }.filterNot { it.id in controls.dismissedNotifs }
        }

        DashboardMetrics(
            yearMonth = ym,
            periodMode = periodMode,
            periodDisplayLabel = periodLabel,
            selectedAccountId = selectedAccountId,
            monthExpense = monthExpense,
            monthIncome = monthIncome,
            monthSelfTransfer = monthSelfTransfer,
            netCashflow = netCashflow,
            dailyAverageSpend = dailyAverage,
            safeDailySpendAllowance = safeDailySpend,
            remainingDaysInMonth = remainingDays,
            baseMonthlyBudgetLimit = baseMonthlyLimit,
            baseCategoryBudgetLimits = baseCategoryLimits,
            overallBudgetLimit = overallLimit,
            categoryBudgetLimits = categoryLimits,
            budgetMultiplier = budgetMultiplier,
            budgetCardTitle = budgetCardTitle,
            budgetCeilingLabel = budgetCeilingLabel,
            budgetFraction = budgetFraction,
            daily7dPoints = daily7dPoints,
            daily30dPoints = daily30dPoints,
            categoryBreakdown = categoryBreakdown,
            topMerchants = topMerchants,
            accountCards = accountCards,
            heatmapCells = heatmapCells,
            recentGrouped = recentGrouped,
            notifications = notifications,
            totalTransactionCount = transactions.size
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    // ========================================================================
    // Filtered Transactions for Explorer Screen
    // - Synced with Global Time Period (`controls.mode` & `controls.ym`),
    //   unless a temporary Ledger-only period filter (`filter.tempPeriodOverride`) is active!
    // ========================================================================
    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        allAccounts,
        _filterState,
        periodControls
    ) { transactions, accounts, filter, controls ->
        val effectivePeriodMode = filter.tempPeriodOverride ?: controls.mode
        val (startMs, endMs, _, _) = computePeriodWindow(effectivePeriodMode, controls.ym)
        val selectedAccountEntity = accounts.firstOrNull { it.id == controls.accountId }

        val baseList = transactions.filter { txn ->
            val q = filter.searchQuery.trim()
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                txn.merchantName.contains(q, ignoreCase = true) ||
                    (txn.vpa?.contains(q, ignoreCase = true) == true) ||
                    (txn.utrNumber?.contains(q, ignoreCase = true) == true) ||
                    txn.rawSmsBody.contains(q, ignoreCase = true) ||
                    txn.category.contains(q, ignoreCase = true) ||
                    txn.bankName.contains(q, ignoreCase = true) ||
                    txn.amount.toInt().toString().contains(q)
            }

            val matchesType = filter.selectedType == null || txn.type == filter.selectedType
            val matchesChannel = filter.selectedChannel == null || txn.channel == filter.selectedChannel
            val matchesCategory = filter.selectedCategory == null ||
                txn.category.equals(filter.selectedCategory, ignoreCase = true)

            val matchesAccount = if (selectedAccountEntity != null) {
                doesTransactionBelongToAccount(txn, selectedAccountEntity, accounts)
            } else if (filter.selectedAccountKey != null) {
                val txnAccountKey = buildAccountDisplayLabel(txn.bankName, txn.accountLast4)
                txnAccountKey.equals(filter.selectedAccountKey, ignoreCase = true)
            } else {
                true
            }

            matchesQuery && matchesType && matchesChannel && matchesCategory && matchesAccount
        }

        // Strictly filter by the active time period window so clicking Income/Category in Current Month
        // only shows transactions for that selected time period!
        baseList.filter { it.timestamp in startMs..endMs }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun buildAccountDisplayLabel(bankName: String, last4: String?): String {
        return if (!last4.isNullOrBlank() && last4 != "CASH") {
            "$bankName ••$last4"
        } else {
            bankName
        }
    }

    // ========================================================================
    // Preferences, Background Scan & Budget Alert Notification Actions
    // ========================================================================
    fun setThemeMode(mode: AppThemeMode) {
        preferencesManager?.setThemeMode(mode)
        _fallbackPrefs.update { it.copy(themeMode = mode) }
    }

    fun setColorTheme(theme: AppColorTheme) {
        preferencesManager?.setColorTheme(theme)
        _fallbackPrefs.update { it.copy(colorTheme = theme) }
        _snackbarMessage.tryEmit("Theme switched to ${theme.label}")
    }

    fun setAmbientGlowAnimationEnabled(enabled: Boolean) {
        preferencesManager?.setAmbientGlowAnimationEnabled(enabled)
        _fallbackPrefs.update { it.copy(ambientGlowAnimationEnabled = enabled) }
    }

    fun addCustomCategory(name: String, colorHex: Long, iconKey: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val currentList = (preferencesManager?.current ?: _fallbackPrefs.value).categories
        if (currentList.any { it.name.equals(trimmed, ignoreCase = true) }) {
            _snackbarMessage.tryEmit("Category \"$trimmed\" already exists")
            return
        }
        val newItem = CustomCategoryItem(
            id = "CUSTOM_${System.currentTimeMillis()}",
            name = trimmed,
            colorHex = colorHex,
            iconKey = iconKey,
            isSystemProtected = false
        )
        val updated = currentList + newItem
        preferencesManager?.saveCategories(updated)
        _fallbackPrefs.update { it.copy(categories = updated) }
        _snackbarMessage.tryEmit("Created category \"$trimmed\"")
    }

    fun updateCustomCategory(categoryId: String, newName: String, newColorHex: Long, newIconKey: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val currentList = (preferencesManager?.current ?: _fallbackPrefs.value).categories
        val existing = currentList.firstOrNull { it.id == categoryId } ?: return
        val conflict = currentList.any {
            it.id != categoryId && it.name.equals(trimmed, ignoreCase = true)
        }
        if (conflict) {
            _snackbarMessage.tryEmit("Another category with name \"$trimmed\" already exists")
            return
        }
        val finalName = if (existing.isSystemProtected) existing.name else trimmed
        val updated = currentList.map { item ->
            if (item.id == categoryId) {
                item.copy(
                    name = finalName,
                    colorHex = newColorHex,
                    iconKey = newIconKey
                )
            } else {
                item
            }
        }
        preferencesManager?.saveCategories(updated)
        _fallbackPrefs.update { it.copy(categories = updated) }
        if (!existing.name.equals(finalName, ignoreCase = true)) {
            viewModelScope.launch {
                repository.renameOrReassignCategoryAcrossDatabase(existing.name, finalName)
            }
        }
        _snackbarMessage.tryEmit("Updated category \"$finalName\"")
    }

    fun deleteCustomCategory(categoryId: String) {
        val currentList = (preferencesManager?.current ?: _fallbackPrefs.value).categories
        val target = currentList.firstOrNull { it.id == categoryId } ?: return
        if (target.isSystemProtected) {
            _snackbarMessage.tryEmit("\"${target.name}\" is a required system category")
            return
        }
        val updated = currentList.filterNot { it.id == categoryId }
        preferencesManager?.saveCategories(updated)
        _fallbackPrefs.update { it.copy(categories = updated) }
        viewModelScope.launch {
            repository.renameOrReassignCategoryAcrossDatabase(
                target.name,
                BuiltInCategory.UNCATEGORIZED.displayName
            )
            if (_filterState.value.selectedCategory.equals(target.name, ignoreCase = true)) {
                _filterState.update { it.copy(selectedCategory = null) }
            }
        }
        _snackbarMessage.tryEmit("Removed \"${target.name}\" (transactions moved to Uncategorized)")
    }

    fun resetCategoriesToDefault() {
        val defaults = AppPreferencesManager.defaultCategoryItems()
        preferencesManager?.saveCategories(defaults)
        _fallbackPrefs.update { it.copy(categories = defaults) }
        _snackbarMessage.tryEmit("Restored default categories")
    }

    fun setBackgroundSmsScanEnabled(context: Context, enabled: Boolean) {
        preferencesManager?.setBackgroundSmsScanEnabled(enabled)
        _fallbackPrefs.update { it.copy(backgroundSmsScanEnabled = enabled) }
        SmsBackgroundScheduler.syncSchedule(context)
    }

    fun setBackgroundScanMode(context: Context, mode: BackgroundScanMode) {
        preferencesManager?.setBackgroundScanMode(mode)
        _fallbackPrefs.update { it.copy(backgroundScanMode = mode) }
        SmsBackgroundScheduler.syncSchedule(context)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        preferencesManager?.setNotificationsEnabled(enabled)
        _fallbackPrefs.update {
            it.copy(
                notificationsEnabled = enabled,
                notifyBudgetAlerts = enabled
            )
        }
    }

    fun sendSampleTestNotification(context: Context) {
        val sentSystemNotif = BudgetNotificationHelper.sendSampleNotification(context)
        val now = System.currentTimeMillis()
        val sampleItem = AppNotificationItem(
            id = "sample_notif_$now",
            title = "Sample Budget Threshold Alert (85%)",
            subtitle = "You have used ₹38,250 of your ₹45,000 monthly budget ceiling • ₹6,750 remaining.",
            timestamp = now,
            kind = NotificationKind.BUDGET_ALERT
        )
        _customSampleNotifications.update { listOf(sampleItem) + it.take(4) }
        if (sentSystemNotif) {
            _snackbarMessage.tryEmit("Sample Budget Alert sent! Check your status bar & notification bell.")
        } else {
            _snackbarMessage.tryEmit("Added sample Budget Alert to Notification Bell! Grant notification permission for status bar alerts.")
        }
    }

    /**
     * Triggered automatically whenever the app is opened:
     * - Whether Background SMS Scan is enabled or disabled, the app always scans when opened.
     * - First time the app is opened (`!hasCompletedInitialFullScan`): scans ALL messages (`windowDays = null`),
     *   then marks `hasCompletedInitialFullScan = true`.
     * - Every subsequent time the app is opened (`hasCompletedInitialFullScan == true`): scans the last 7 days (`windowDays = 7`).
     */
    fun autoScanOnAppLaunchIfEnabled() {
        if (hasAutoScannedThisSession) return
        hasAutoScannedThisSession = true
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                // Ensure any stored SMS transactions have their true SMS body dates reconciled first
                repository.reconcileStoredSmsTransactions()
                val isFirstFullScan = !(preferencesManager?.current?.hasCompletedInitialFullScan
                    ?: _fallbackPrefs.value.hasCompletedInitialFullScan)
                val scanWindowDays: Int? = if (isFirstFullScan) null else 7

                val summary = inboxScanner.scanInbox(
                    windowDays = scanWindowDays,
                    triggerNotifications = true,
                    onProgress = { progress -> _lastScanSummary.value = progress }
                )
                _lastScanSummary.value = summary

                if (isFirstFullScan) {
                    preferencesManager?.markInitialFullScanCompleted()
                    _fallbackPrefs.update { it.copy(hasCompletedInitialFullScan = true) }
                }

                if (summary.insertedCount > 0) {
                    val scopeLabel = if (isFirstFullScan) "all historical SMS" else "last 7 days"
                    _snackbarMessage.tryEmit(
                        "Scanned $scopeLabel: ${summary.insertedCount} transaction(s) synced"
                    )
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    // ========================================================================
    // Actions & Intent Handlers
    // ========================================================================
    fun setScanWindowDays(days: Int?) {
        _selectedScanWindowDays.value = days
    }

    fun setShowSyncSheet(show: Boolean) {
        _showSyncSheet.value = show
    }

    fun setShowManualCashSheet(show: Boolean) {
        _showManualCashSheet.value = show
    }

    fun selectTransaction(transaction: TransactionEntity?) {
        _selectedTransaction.value = transaction
    }

    fun setShowBudgetEditorSheet(show: Boolean) {
        _showBudgetEditorSheet.value = show
    }

    fun setShowNotificationsSheet(show: Boolean) {
        _showNotificationsSheet.value = show
    }

    fun setShowTimePeriodPicker(show: Boolean) {
        _showTimePeriodPicker.value = show
    }

    fun clearNotifications() {
        val currentIds = dashboardMetrics.value.notifications.map { it.id }.toSet()
        _dismissedNotificationIds.update { it + currentIds }
        _customSampleNotifications.value = emptyList()
    }

    fun setChartMode(mode: DashboardChartMode) {
        _chartMode.value = mode
    }

    fun shiftMonth(deltaMonths: Long) {
        _homePeriodMode.value = HomePeriodMode.SPECIFIC_MONTH
        _selectedYearMonth.update { it.plusMonths(deltaMonths) }
        _filterState.update {
            it.copy(
                dateRange = DateRangeFilter.THIS_MONTH,
                tempPeriodOverride = null
            )
        }
    }

    fun selectSpecificYearMonth(yearMonth: YearMonth) {
        _homePeriodMode.value = HomePeriodMode.SPECIFIC_MONTH
        _selectedYearMonth.value = yearMonth
        _filterState.update {
            it.copy(
                dateRange = DateRangeFilter.THIS_MONTH,
                tempPeriodOverride = null
            )
        }
        _showTimePeriodPicker.value = false
    }

    fun selectHomePeriodMode(mode: HomePeriodMode) {
        _homePeriodMode.value = mode
        if (mode == HomePeriodMode.SPECIFIC_MONTH) {
            _selectedYearMonth.value = YearMonth.now()
        }
        val mappedRange = when (mode) {
            HomePeriodMode.SPECIFIC_MONTH -> DateRangeFilter.THIS_MONTH
            HomePeriodMode.THIS_WEEK -> DateRangeFilter.LAST_7D
            HomePeriodMode.LAST_30_DAYS -> DateRangeFilter.LAST_30D
            HomePeriodMode.LAST_90_DAYS,
            HomePeriodMode.THIS_YEAR,
            HomePeriodMode.ALL_TIME -> DateRangeFilter.ALL
        }
        _filterState.update {
            it.copy(
                dateRange = mappedRange,
                tempPeriodOverride = null
            )
        }
        _showTimePeriodPicker.value = false
    }

    /**
     * Temporary Ledger-only time period filter chip handler.
     * Does NOT overwrite the global `_homePeriodMode` selected in the Time Period Modal.
     */
    fun updateTempPeriodFilter(mode: HomePeriodMode?) {
        _filterState.update { state ->
            val nextOverride = if (state.tempPeriodOverride == mode) null else mode
            state.copy(tempPeriodOverride = nextOverride)
        }
    }

    fun selectDashboardAccount(accountId: String?) {
        val nextId = if (_selectedDashboardAccountId.value == accountId) null else accountId
        _selectedDashboardAccountId.value = nextId
        val acc = allAccounts.value.firstOrNull { it.id == nextId }
        val key = acc?.let { buildAccountDisplayLabel(it.bankName, it.accountLast4) }
        _filterState.update { it.copy(selectedAccountKey = key) }
    }

    fun updateSearchInput(input: String) {
        _rawSearchInput.value = input
    }

    fun updateDateRangeFilter(range: DateRangeFilter) {
        val tempMode = when (range) {
            DateRangeFilter.ALL -> HomePeriodMode.ALL_TIME
            DateRangeFilter.THIS_MONTH -> HomePeriodMode.SPECIFIC_MONTH
            DateRangeFilter.LAST_30D -> HomePeriodMode.LAST_30_DAYS
            DateRangeFilter.LAST_7D -> HomePeriodMode.THIS_WEEK
        }
        _filterState.update { it.copy(dateRange = range, tempPeriodOverride = tempMode) }
    }

    fun updateTypeFilter(type: TransactionType?) {
        _filterState.update {
            it.copy(selectedType = if (it.selectedType == type) null else type)
        }
    }

    /**
     * Called when clicking Income or Self-Transfer on the Home Dashboard:
     * Preserves the currently selected global time period (e.g. Current Month) and account,
     * while filtering strictly to the requested TransactionType.
     */
    fun filterByTypeFromDashboard(type: TransactionType) {
        _rawSearchInput.value = ""
        val currentAccKey = _filterState.value.selectedAccountKey
        _filterState.value = TransactionFilterState(
            searchQuery = "",
            tempPeriodOverride = null,
            selectedType = type,
            selectedChannel = null,
            selectedCategory = null,
            selectedAccountKey = currentAccKey
        )
    }

    /**
     * Called when clicking a Category bubble or bento card on the Analytics screen:
     * Preserves the currently selected global time period and account,
     * while filtering strictly to the requested Category.
     */
    fun filterByCategoryFromAnalytics(category: String) {
        _rawSearchInput.value = ""
        val currentAccKey = _filterState.value.selectedAccountKey
        _filterState.value = TransactionFilterState(
            searchQuery = "",
            tempPeriodOverride = null,
            selectedType = null,
            selectedChannel = null,
            selectedCategory = category,
            selectedAccountKey = currentAccKey
        )
    }

    fun updateChannelFilter(channel: PaymentChannel?) {
        _filterState.update {
            it.copy(selectedChannel = if (it.selectedChannel == channel) null else channel)
        }
    }

    fun updateCategoryFilter(category: String?) {
        _filterState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun updateAccountFilter(accountKey: String?) {
        val nextKey = if (_filterState.value.selectedAccountKey.equals(accountKey, ignoreCase = true)) {
            null
        } else {
            accountKey
        }
        _filterState.update { it.copy(selectedAccountKey = nextKey) }
        val matchedAcc = if (nextKey == null) {
            null
        } else {
            allAccounts.value.firstOrNull {
                buildAccountDisplayLabel(it.bankName, it.accountLast4).equals(nextKey, ignoreCase = true)
            }
        }
        _selectedDashboardAccountId.value = matchedAcc?.id
    }

    /**
     * Clears search, temporary period override, type, channel, category, and account filters
     * WITHOUT wiping out the global synced time period (`_homePeriodMode` & `_selectedYearMonth`).
     */
    fun clearAllFilters() {
        _rawSearchInput.value = ""
        _selectedDashboardAccountId.value = null
        _filterState.value = TransactionFilterState(
            searchQuery = "",
            tempPeriodOverride = null,
            selectedType = null,
            selectedChannel = null,
            selectedCategory = null,
            selectedAccountKey = null
        )
    }

    fun scanDeviceSmsInbox() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val windowDays = _selectedScanWindowDays.value
                val summary = inboxScanner.scanInbox(
                    windowDays = windowDays,
                    triggerNotifications = true,
                    onProgress = { progress -> _lastScanSummary.value = progress }
                )
                _lastScanSummary.value = summary
                if (windowDays == null) {
                    preferencesManager?.markInitialFullScanCompleted()
                    _fallbackPrefs.update { it.copy(hasCompletedInitialFullScan = true) }
                }
                if (summary.totalScanned == 0) {
                    _snackbarMessage.tryEmit("Inbox is empty on this device. Load 18 realistic SMS samples from Settings!")
                } else {
                    _snackbarMessage.tryEmit(
                        "Scanned ${summary.totalScanned} SMS • ${summary.insertedCount} added • ${summary.mergedDuplicatesCount} deduplicated"
                    )
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun loadRealisticSampleBatch() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val summary = repository.ingestSampleBatch(
                    samples = RealisticSmsSamples.batchSamples,
                    onProgress = { progress -> _lastScanSummary.value = progress }
                )
                _lastScanSummary.value = summary
                _selectedYearMonth.value = YearMonth.now()
                _snackbarMessage.tryEmit(
                    "Processed ${summary.totalScanned} SMS: ${summary.insertedCount} saved, ${summary.mergedDuplicatesCount} UTR dupe merged, ${summary.selfTransfersLinkedCount} self-transfer linked, ${summary.rejectedCount} traps blocked!"
                )
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun removeRealisticSampleBatch() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val removedCount = repository.removeSampleTransactions(RealisticSmsSamples.batchSamples)
                _lastScanSummary.value = null
                if (removedCount > 0) {
                    _snackbarMessage.tryEmit("Removed $removedCount sample SMS transaction(s) from ledger")
                } else {
                    _snackbarMessage.tryEmit("No sample SMS transactions found in ledger")
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun addManualCashTransaction(
        amount: Double,
        type: TransactionType,
        category: String,
        merchantName: String,
        channel: PaymentChannel,
        notes: String
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.addManualTransaction(
                amount = amount,
                type = type,
                category = category,
                merchantName = merchantName,
                channel = channel,
                notes = notes
            )
            _showManualCashSheet.value = false
            _snackbarMessage.tryEmit("Saved ${CurrencyAndDateFormatter.formatInr(amount)} to $category")
        }
    }

    fun updateTransactionDetails(
        transaction: TransactionEntity,
        newCategory: String,
        newMerchantName: String,
        newNotes: String,
        newType: TransactionType,
        saveMerchantRule: Boolean
    ) {
        viewModelScope.launch {
            val retroCount = repository.updateTransactionAndMerchantRule(
                transaction = transaction,
                newCategory = newCategory,
                newMerchantName = newMerchantName,
                newNotes = newNotes,
                newType = newType,
                saveRuleForMerchant = saveMerchantRule
            )
            _selectedTransaction.value = null
            if (saveMerchantRule && retroCount > 1) {
                _snackbarMessage.tryEmit("Rule saved • Updated $retroCount transactions from ${newMerchantName.ifBlank { transaction.merchantName }}")
            } else {
                _snackbarMessage.tryEmit("Transaction updated")
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _selectedTransaction.value = null
            _snackbarMessage.tryEmit("Transaction deleted from local database")
        }
    }

    fun saveMonthlyBudget(overallLimit: Double, categoryLimits: Map<String, Double>) {
        viewModelScope.launch {
            repository.saveBudget(
                monthYear = _selectedYearMonth.value.toString(),
                overallLimit = overallLimit,
                categoryLimits = categoryLimits
            )
            _showBudgetEditorSheet.value = false
            _snackbarMessage.tryEmit("Updated budget for ${CurrencyAndDateFormatter.formatMonthYear(_selectedYearMonth.value)}")
        }
    }

    fun adjustOverallBudgetByDelta(delta: Double) {
        viewModelScope.launch {
            val currentBase = dashboardMetrics.value.baseMonthlyBudgetLimit
            val newBaseLimit = (currentBase + delta).coerceAtLeast(5000.0)
            repository.saveBudget(
                monthYear = _selectedYearMonth.value.toString(),
                overallLimit = newBaseLimit,
                categoryLimits = dashboardMetrics.value.baseCategoryBudgetLimits
            )
            val scaledDisplay = newBaseLimit * dashboardMetrics.value.budgetMultiplier.coerceAtLeast(1.0)
            _snackbarMessage.tryEmit("Budget adjusted to ${CurrencyAndDateFormatter.formatInr(scaledDisplay)}")
        }
    }

    fun deleteMerchantRule(pattern: String) {
        viewModelScope.launch {
            repository.deleteMerchantRule(pattern)
            _snackbarMessage.tryEmit("Removed rule for $pattern")
        }
    }

    fun exportJsonToCallback(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val jsonStr = repository.exportFullBackupJson()
            onReady(jsonStr)
            _snackbarMessage.tryEmit("Exported full JSON database backup")
        }
    }

    fun exportCsvToCallback(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val csvStr = repository.exportTransactionsCsv()
            onReady(csvStr)
            _snackbarMessage.tryEmit("Exported CSV ledger")
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val count = repository.importFullBackupJson(rawJson)
                _snackbarMessage.tryEmit("Restored $count transactions from JSON backup")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Backup import failed: ${err.localizedMessage ?: "Invalid format"}")
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: ExpenseRepository,
            inboxScanner: SmsInboxScanner,
            preferencesManager: AppPreferencesManager? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GlympseViewModel(repository, inboxScanner, preferencesManager) as T
            }
        }
    }
}
