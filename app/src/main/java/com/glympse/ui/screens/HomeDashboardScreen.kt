package com.glympse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.glympse.data.local.TransactionEntity
import com.glympse.data.repository.BatchIngestSummary
import com.glympse.domain.model.TransactionType
import com.glympse.ui.components.AmbientGlowBackdrop
import com.glympse.ui.components.EnhancedMonthlyBudgetCard
import com.glympse.ui.components.FrostedCircleIconButton
import com.glympse.ui.components.HeroCashflowAndAccountsDeck
import com.glympse.ui.components.InteractiveDailySpendCanvas
import com.glympse.ui.components.SapphireHeroStage
import com.glympse.ui.components.SplitDecimalAmountText
import com.glympse.ui.components.TransactionRowItem
import com.glympse.ui.theme.ActiveAccentSurface
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.FixedDarkInk
import com.glympse.ui.theme.GlassDecimalBlue
import com.glympse.ui.theme.GlassSubtitleBlue
import com.glympse.ui.theme.GlassWhiteBorder
import com.glympse.ui.theme.GlassWhiteFill
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SoftPillBg
import com.glympse.ui.theme.SubtleHairlineLight
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.DashboardChartMode
import com.glympse.ui.viewmodel.GlympseViewModel
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    metrics: GlympseViewModel.DashboardMetrics,
    chartMode: DashboardChartMode,
    selectedWindowDays: Int?,
    isScanning: Boolean,
    scanSummary: BatchIngestSummary?,
    onShiftMonth: (Long) -> Unit,
    onOpenTimePeriodPicker: () -> Unit,
    onOpenNotificationsSheet: () -> Unit,
    onChartModeChange: (DashboardChartMode) -> Unit,
    onSelectWindowDays: (Int?) -> Unit,
    onScanRealInbox: () -> Unit,
    onLoadSampleBatch: () -> Unit,
    onOpenBudgetEditor: () -> Unit,
    onQuickAddBudget: (Double) -> Unit,
    onOpenManualCashSheet: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onSelectDashboardAccount: (String?) -> Unit,
    onFilterByTransactionType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val readGranted = grants[Manifest.permission.READ_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        if (readGranted) {
            onScanRealInbox()
        }
    }

    val triggerSmsScan = {
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasSmsPermission) {
            onScanRealInbox()
        } else {
            val perms = buildList {
                add(Manifest.permission.READ_SMS)
                add(Manifest.permission.RECEIVE_SMS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }
    }

    val selectedAccountSummary = remember(metrics.accountCards, metrics.selectedAccountId) {
        metrics.accountCards.firstOrNull { it.account.id == metrics.selectedAccountId }
    }

    val heroAmount = metrics.monthExpense

    val heroLabel = buildString {
        append("Total Spend • ${metrics.periodDisplayLabel}")
        if (selectedAccountSummary != null) {
            append(" (${selectedAccountSummary.account.bankName} ••${selectedAccountSummary.account.accountLast4})")
        }
    }

    val flatRecentTransactions = remember(metrics.recentGrouped) {
        metrics.recentGrouped.values.flatten().take(8)
    }

    AmbientGlowBackdrop(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
        // ====================================================================
        // UPPER STAGE: Deep Royal Sapphire Hero + Cashflow & Interactive Accounts Deck
        // ====================================================================
        item {
            SapphireHeroStage {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar: Only App Name "Glympse" on Left + Notification Bell Button on Right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Glympse",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                letterSpacing = (-0.7).sp
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("home_app_title")
                        )

                        // Right Circular Bell Button -> Opens Notifications & SMS Activity Center!
                        FrostedCircleIconButton(
                            icon = Icons.Default.NotificationsNone,
                            contentDescription = "Notifications & SMS Alerts",
                            onClick = onOpenNotificationsSheet,
                            badgeCount = metrics.notifications.size,
                            modifier = Modifier.testTag("notifications_bell_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Centered Month & Time Period Selector Pill positioned slightly below the top header:
                    // Left/Right arrows shift the month; tapping the center opens the TimePeriodPickerDialog!
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GlassWhiteFill)
                            .border(1.dp, GlassWhiteBorder, RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onShiftMonth(-1) }
                                .testTag("prev_month_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenTimePeriodPicker)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("period_selector_center_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Choose Time Period",
                                tint = GlassSubtitleBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = metrics.periodDisplayLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onShiftMonth(1) }
                                .testTag("next_month_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Centered Label ("Total Spend • November 2026")
                    Text(
                        text = heroLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = GlassSubtitleBlue
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Signature Bold Giant Split-Decimal Hero Currency
                    SplitDecimalAmountText(
                        amount = heroAmount,
                        wholeFontSize = 48.sp,
                        decimalFontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        wholeColor = Color.White,
                        decimalColor = GlassDecimalBlue,
                        modifier = Modifier.testTag("hero_month_expense")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Frosted Trend Pill directly below Hero Amount (`↗ 32.3% of ₹45k budget` or Net Cashflow on All Time)
                    val budgetPct = (metrics.budgetFraction * 100f).roundToInt()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GlassWhiteFill)
                            .border(0.8.dp, GlassWhiteBorder, RoundedCornerShape(50))
                            .clickable(onClick = {
                                if (metrics.periodMode == com.glympse.ui.viewmodel.HomePeriodMode.ALL_TIME) {
                                    onViewAllTransactionsClick()
                                } else {
                                    onOpenBudgetEditor()
                                }
                            })
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        val trendLabel = when {
                            metrics.periodMode == com.glympse.ui.viewmodel.HomePeriodMode.ALL_TIME -> {
                                "↗ Net ${CurrencyAndDateFormatter.formatCompactInr(metrics.netCashflow)} • ${metrics.totalTransactionCount} records"
                            }
                            metrics.monthIncome > 0.0 -> {
                                "↗ Net ${CurrencyAndDateFormatter.formatCompactInr(metrics.netCashflow)} • $budgetPct% of budget"
                            }
                            else -> {
                                "↗ $budgetPct% of ${CurrencyAndDateFormatter.formatCompactInr(metrics.overallBudgetLimit)} budget"
                            }
                        }
                        Text(
                            text = trendLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Interactive Cashflow Pulse & Account Filter Strip (replaces the old static stacked card)
                    HeroCashflowAndAccountsDeck(
                        incomeAmount = metrics.monthIncome,
                        dailyAverageAmount = metrics.dailyAverageSpend,
                        selfTransferAmount = metrics.monthSelfTransfer,
                        accounts = metrics.accountCards,
                        selectedAccountId = metrics.selectedAccountId,
                        onSelectAccount = onSelectDashboardAccount,
                        onIncomeClick = { onFilterByTransactionType(TransactionType.CREDIT) },
                        onSelfTransferClick = { onFilterByTransactionType(TransactionType.SELF_TRANSFER) }
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }

        // ====================================================================
        // LOWER STAGE: Transparent Layer Over Ambient Glow Backdrop
        // ====================================================================
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // 2-Pill Action Row (`Scan SMS` + `Cash Entry` — middle Sample SMS button removed per Point 8)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Pill: Scan SMS Inbox
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(SoftPillBg)
                            .clickable(onClick = triggerSmsScan)
                            .testTag("scan_inbox_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CallMade,
                            contentDescription = "Scan SMS",
                            tint = InkBlack,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Scan SMS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = InkBlack
                        )
                    }

                    // Right Pill: + Cash Entry
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(SoftPillBg)
                            .clickable(onClick = onOpenManualCashSheet)
                            .testTag("home_cash_entry_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CallReceived,
                            contentDescription = "Cash Entry",
                            tint = InkBlack,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cash Entry",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = InkBlack
                        )
                    }
                }

                if (isScanning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = BrandSapphire,
                        trackColor = SoftPillBg
                    )
                }

                // Point 3: Hide Monthly Budget card when "All Time" is selected;
                // otherwise show the scaled budget card (e.g., 3x for Last 90 Days)
                if (metrics.periodMode != com.glympse.ui.viewmodel.HomePeriodMode.ALL_TIME) {
                    Spacer(modifier = Modifier.height(18.dp))

                    EnhancedMonthlyBudgetCard(
                        monthLabel = metrics.periodDisplayLabel,
                        spentAmount = metrics.monthExpense,
                        overallLimit = metrics.overallBudgetLimit,
                        budgetFraction = metrics.budgetFraction,
                        safeDailySpend = metrics.safeDailySpendAllowance,
                        remainingDays = metrics.remainingDaysInMonth,
                        topCategories = metrics.categoryBreakdown,
                        onOpenBudgetEditor = onOpenBudgetEditor,
                        onQuickAddBudget = { onQuickAddBudget(5000.0) },
                        budgetTitle = metrics.budgetCardTitle,
                        ceilingLabel = metrics.budgetCeilingLabel
                    )
                }

                // Editorial Showcase Card when 0 Transactions Exist (Inspired by Center Screen of Reference Image)
                if (metrics.totalTransactionCount == 0) {
                    Spacer(modifier = Modifier.height(20.dp))
                    EditorialZeroStateCard(
                        onLoadSampleBatch = onLoadSampleBatch,
                        onScanInbox = triggerSmsScan
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Recent Transactions Header (`Recent Transactions` + `View All`)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Recent Transactions",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = InkBlack,
                            maxLines = 1
                        )
                        if (selectedAccountSummary != null) {
                            Text(
                                text = "Filtered by ${selectedAccountSummary.account.bankName} ••${selectedAccountSummary.account.accountLast4}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandSapphire,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrandSapphire,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onViewAllTransactionsClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Clean Uncongested Recent Transactions Feed
        if (flatRecentTransactions.isNotEmpty()) {
            items(flatRecentTransactions, key = { "recent_${it.id}" }) { txn ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TransactionRowItem(
                        transaction = txn,
                        onClick = { onTransactionClick(txn) }
                    )
                }
            }
        }

        // Clean Spend Trajectory Card at Bottom of Overview
        if (metrics.totalTransactionCount > 0) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SoftBentoCardBg)
                        .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Rhythm",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SheetPureWhite)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(DashboardChartMode.DAILY_7D, DashboardChartMode.DAILY_30D).forEach { mode ->
                                val active = chartMode == mode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) ActiveAccentSurface else Color.Transparent)
                                        .clickable { onChartModeChange(mode) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (mode == DashboardChartMode.DAILY_7D) "7D" else "30D",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else InkSlate
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    InteractiveDailySpendCanvas(
                        points = if (chartMode == DashboardChartMode.DAILY_30D) {
                            metrics.daily30dPoints
                        } else {
                            metrics.daily7dPoints
                        },
                        is30DayAreaMode = chartMode == DashboardChartMode.DAILY_30D
                    )
                }
            }
        }
    }
    }
}

/**
 * Editorial Showcase Card inspired by the Center Screen of the user's reference image
 * ("Modern Tools for Modern Finance" + sleek dark matte card with chip + White Pill CTA + Circle Arrow).
 */
@Composable
private fun EditorialZeroStateCard(
    onLoadSampleBatch: () -> Unit,
    onScanInbox: () -> Unit
) {
    SapphireHeroStage(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, GlassWhiteBorder, RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Modern Tools\nfor Private\nFinance",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    letterSpacing = (-1.0).sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Sleek Dark Matte Card with Metallic EMV Chip (matching Center Screen)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(142.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1E222B),
                                Color(0xFF0D0F14)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(20.dp)
            ) {
                // Metallic Chip on Left
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 26.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                            )
                        )
                )

                // Clean card emblem
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "ON-DEVICE",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassSubtitleBlue
                    )
                    Text(
                        text = "PRIVATE LEDGER",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary White Pill CTA (`Scan SMS Inbox`) + subtle sample preview action below
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(Color.White)
                    .clickable(onClick = onScanInbox),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scan SMS Inbox",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = FixedDarkInk
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Scan SMS Inbox",
                    tint = FixedDarkInk,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Preview with sample transactions",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = GlassSubtitleBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onLoadSampleBatch)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
