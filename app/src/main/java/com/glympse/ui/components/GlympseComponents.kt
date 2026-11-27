package com.glympse.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Atm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glympse.data.local.TransactionEntity
import com.glympse.domain.model.AccountType
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import com.glympse.ui.theme.ActiveAccentSurface
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.ExpenseCrimson
import com.glympse.ui.theme.ExpenseRoseSoft
import com.glympse.ui.theme.FixedDarkInk
import com.glympse.ui.theme.GlassDecimalBlue
import com.glympse.ui.theme.GlassSubtitleBlue
import com.glympse.ui.theme.GlassWhiteBorder
import com.glympse.ui.theme.GlassWhiteFill
import com.glympse.ui.theme.IncomeEmeraldSoft
import com.glympse.ui.theme.IncomeMint
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkMutedDecimal
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.SapphireDeepest
import com.glympse.ui.theme.SapphireHighlight
import com.glympse.ui.theme.SapphireNavy
import com.glympse.ui.theme.SapphireRoyal
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SoftPillBg
import com.glympse.ui.theme.SubtleHairlineLight
import com.glympse.ui.theme.TransferCyan
import com.glympse.ui.theme.GlympseThemeState
import com.glympse.ui.theme.WarningAmber
import com.glympse.ui.theme.WarningAmberSoft
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.AccountCardUiModel
import com.glympse.ui.viewmodel.CategorySpendSummary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Subtle multi-pool ambient radial glow canvas for the lower content area of screens.
 * When [GlympseThemeState.animateAmbientGlows] is enabled, glows drift smoothly along
 * continuous elliptical paths; when disabled, they remain fixed at rest.
 */
@Composable
fun AmbientGlowBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animateGlows = GlympseThemeState.animateAmbientGlows
    val isDark = GlympseThemeState.isDarkMode
    val primaryGlow = BrandSapphire
    val secondaryGlow = SapphireHighlight
    val tertiaryGlow = TransferCyan
    val sheetBg = SheetPureWhite

    val colors1 = androidx.compose.runtime.remember(primaryGlow, isDark) {
        val alpha1 = if (isDark) 0.07f else 0.032f
        listOf(
            primaryGlow.copy(alpha = alpha1),
            primaryGlow.copy(alpha = alpha1 * 0.35f),
            Color.Transparent
        )
    }
    val colors2 = androidx.compose.runtime.remember(secondaryGlow, isDark) {
        val alpha2 = if (isDark) 0.06f else 0.028f
        listOf(
            secondaryGlow.copy(alpha = alpha2),
            secondaryGlow.copy(alpha = alpha2 * 0.35f),
            Color.Transparent
        )
    }
    val colors3 = androidx.compose.runtime.remember(tertiaryGlow, isDark) {
        val alpha3 = if (isDark) 0.055f else 0.025f
        listOf(
            tertiaryGlow.copy(alpha = alpha3),
            tertiaryGlow.copy(alpha = alpha3 * 0.35f),
            Color.Transparent
        )
    }

    val phasePrimary: Float
    val phaseSecondary: Float
    if (animateGlows) {
        val infiniteTransition = rememberInfiniteTransition(label = "ambientGlowTransition")
        val p1 by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambientGlowPhase1"
        )
        val p2 by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 29000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambientGlowPhase2"
        )
        phasePrimary = p1
        phaseSecondary = p2
    } else {
        phasePrimary = 0f
        phaseSecondary = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(sheetBg)
            .drawBehind {
                val minDim = minOf(size.width, size.height)

                val c1 = Offset(
                    x = size.width * (0.20f + 0.14f * cos(phasePrimary)),
                    y = size.height * (0.44f + 0.08f * sin(phaseSecondary))
                )
                val c2 = Offset(
                    x = size.width * (0.82f + 0.12f * sin(phaseSecondary)),
                    y = size.height * (0.66f + 0.09f * cos(phasePrimary))
                )
                val c3 = Offset(
                    x = size.width * (0.34f + 0.15f * sin(phasePrimary + 1.15f)),
                    y = size.height * (0.88f + 0.07f * cos(phaseSecondary + 0.85f))
                )

                val r1 = minDim * 0.34f
                val r2 = minDim * 0.38f
                val r3 = minDim * 0.32f

                drawCircle(
                    brush = Brush.radialGradient(colors = colors1, center = c1, radius = r1),
                    center = c1,
                    radius = r1
                )
                drawCircle(
                    brush = Brush.radialGradient(colors = colors2, center = c2, radius = r2),
                    center = c2,
                    radius = r2
                )
                drawCircle(
                    brush = Brush.radialGradient(colors = colors3, center = c3, radius = r3),
                    center = c3,
                    radius = r3
                )
            },
        content = content
    )
}

/**
 * Luminous Deep Navy to Royal Sapphire stage backdrop that automatically pads for the system
 * status bar so no UI ever overlaps the top status bar clock/icons.
 */
@Composable
fun SapphireHeroStage(
    modifier: Modifier = Modifier,
    applyStatusBarPadding: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(SapphireDeepest)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            SapphireDeepest,
                            SapphireNavy,
                            SapphireRoyal
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SapphireHighlight.copy(alpha = 0.72f),
                            SapphireRoyal.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.68f),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.68f),
                    radius = size.width * 0.85f
                )
            }
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
        content = content
    )
}

/**
 * Signature Split-Decimal Currency Typography (e.g., `₹12,680` in bold primary color + `.42` in muted slate/blue).
 */
@Composable
fun SplitDecimalAmountText(
    amount: Double,
    modifier: Modifier = Modifier,
    prefix: String = "",
    wholeFontSize: TextUnit = 46.sp,
    decimalFontSize: TextUnit = 42.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    wholeColor: Color = Color.White,
    decimalColor: Color = GlassDecimalBlue
) {
    val (wholePart, decimalPart) = CurrencyAndDateFormatter.splitInrParts(amount, prefix)
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = fontWeight,
                    fontSize = wholeFontSize,
                    color = wholeColor,
                    letterSpacing = (-1.2).sp
                )
            ) {
                append(wholePart)
            }
            withStyle(
                SpanStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = fontWeight,
                    fontSize = decimalFontSize,
                    color = decimalColor,
                    letterSpacing = (-0.8).sp
                )
            ) {
                append(decimalPart)
            }
        },
        modifier = modifier,
        maxLines = 1
    )
}

/**
 * Circular Frosted Glass Icon Button used in the top corners of the Sapphire stage,
 * with optional unread notification dot badge.
 */
@Composable
fun FrostedCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(GlassWhiteFill)
            .border(1.dp, GlassWhiteBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background( Color(0xFF38BDF8) )
            )
        }
    }
}

/**
 * High-Utility Frosted Glass Cashflow & Account Filter Command Deck in the Sapphire Hero Stage
 * (Replaces the old static decorative card stack with interactive live filtering and metrics!).
 */
@Composable
fun HeroCashflowAndAccountsDeck(
    incomeAmount: Double,
    dailyAverageAmount: Double,
    selfTransferAmount: Double,
    accounts: List<AccountCardUiModel>,
    selectedAccountId: String?,
    onSelectAccount: (String?) -> Unit,
    onIncomeClick: () -> Unit,
    onSelfTransferClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Frosted Glass 3-Column Cashflow Pulse Deck (Fixed padding & alignment so text never clips!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.09f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Column 1: Income
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onIncomeClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Income",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassSubtitleBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "+${CurrencyAndDateFormatter.formatCompactInr(incomeAmount)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF6EE7B7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )

            // Column 2: Daily Average
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Daily Avg",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassSubtitleBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyAndDateFormatter.formatCompactInr(dailyAverageAmount),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )

            // Column 3: Self-Transfers Excluded
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onSelfTransferClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Self-Transfer",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassSubtitleBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "⇄ ${CurrencyAndDateFormatter.formatCompactInr(selfTransferAmount)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF7DD3FC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2. Interactive Bank & Card Filter Pill Strip (Tap any account to filter dashboard live!)
        if (accounts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // "All Accounts" Chip
                val allSelected = selectedAccountId == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (allSelected) Color.White else GlassWhiteFill
                        )
                        .border(
                            1.dp,
                            if (allSelected) Color.White else GlassWhiteBorder,
                            RoundedCornerShape(50)
                        )
                        .clickable { onSelectAccount(null) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "All Accounts (${accounts.size})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (allSelected) FixedDarkInk else Color.White
                    )
                }

                accounts.forEach { accModel ->
                    val acc = accModel.account
                    val isSelected = selectedAccountId == acc.id
                    val icon = when (acc.accountType) {
                        AccountType.BANK -> Icons.Default.AccountBalance
                        AccountType.CREDIT_CARD -> Icons.Default.CreditCard
                        AccountType.CASH -> Icons.Default.Payments
                    }
                    val accTitle = if (acc.accountLast4 != "CASH") {
                        "${acc.bankName} ••${acc.accountLast4}"
                    } else {
                        acc.bankName
                    }
                    val metricSuffix = when {
                        accModel.monthlySpend > 0.0 -> " • ${CurrencyAndDateFormatter.formatCompactInr(accModel.monthlySpend)}"
                        accModel.transactionCount > 0 -> " (${accModel.transactionCount})"
                        else -> ""
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) Color.White else GlassWhiteFill)
                            .border(
                                1.dp,
                                if (isSelected) Color.White else GlassWhiteBorder,
                                RoundedCornerShape(50)
                            )
                            .clickable { onSelectAccount(acc.id) }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = acc.bankName,
                            tint = if (isSelected) BrandSapphire else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$accTitle$metricSuffix",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) FixedDarkInk else Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Spacious, Uncongested Monthly Budget & Safe-to-Spend Card for the Home Dashboard.
 * - Top Row: Clean single-line "Monthly Budget" title + non-wrapping single-line status pill (`On Track • 37%`).
 * - Middle Row: Bold spent amount (`₹16,701.82` of `₹45,000`) + single clean `Limits` button.
 * - Progress Bar: Smooth 10.dp rounded bar with generous vertical breathing room.
 * - Bottom Row: Clean 2-column summary (`Remaining` on left, `Safe Daily Spend` on right) + quick `+₹5k` chip.
 */
@Composable
fun EnhancedMonthlyBudgetCard(
    monthLabel: String,
    spentAmount: Double,
    overallLimit: Double,
    budgetFraction: Float,
    safeDailySpend: Double,
    remainingDays: Int,
    topCategories: List<CategorySpendSummary>,
    onOpenBudgetEditor: () -> Unit,
    onQuickAddBudget: (Double) -> Unit,
    budgetTitle: String = "Monthly Budget",
    ceilingLabel: String = "monthly ceiling",
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = budgetFraction.coerceIn(0f, 1f),
        label = "enhancedBudgetProgress"
    )
    val pct = (budgetFraction * 100f).roundToInt()
    val remaining = (overallLimit - spentAmount).coerceAtLeast(0.0)
    val isOver = spentAmount > overallLimit
    val isWarning = pct in 80..99

    val (statusText, statusColor, statusBg) = when {
        isOver -> Triple("Over Budget • $pct%", ExpenseCrimson, ExpenseRoseSoft)
        isWarning -> Triple("Near Limit • $pct%", WarningAmber, WarningAmberSoft)
        else -> Triple("On Track • $pct%", IncomeMint, IncomeEmeraldSoft)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(SoftBentoCardBg)
            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(26.dp))
            .clickable(onClick = onOpenBudgetEditor)
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("monthly_budget_card")
    ) {
        // 1. Top Header Row: Single-line Title on Left + Single-line Non-Wrapping Status Pill on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = budgetTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                ),
                color = InkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(statusBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isOver || isWarning) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                    contentDescription = statusText,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Spent vs Limit Big Numbers Row + Clean Edit Button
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
                SplitDecimalAmountText(
                    amount = spentAmount,
                    wholeFontSize = 28.sp,
                    decimalFontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    wholeColor = InkBlack,
                    decimalColor = InkMutedDecimal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "of ${CurrencyAndDateFormatter.formatInr(overallLimit)} $ceilingLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action Buttons (`+₹5k` & `Limits`) with strict single-line non-wrapping text
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SheetPureWhite)
                        .border(1.dp, SubtleHairlineLight, RoundedCornerShape(50))
                        .clickable { onQuickAddBudget(5000.0) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add 5k",
                        tint = BrandSapphire,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "₹5k",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InkBlack,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ActiveAccentSurface)
                        .clickable(onClick = onOpenBudgetEditor)
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Edit Budget",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Limits",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Smooth Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(SheetPureWhite)
        ) {
            val fillColor = when {
                isOver -> ExpenseCrimson
                isWarning -> WarningAmber
                else -> BrandSapphire
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Clean 2-Column Footer (Remaining Balance vs Safe Daily Allowance)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SheetPureWhite)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = if (isOver) "Exceeded By" else "Remaining Budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSlate,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isOver) {
                        CurrencyAndDateFormatter.formatInr(spentAmount - overallLimit)
                    } else {
                        CurrencyAndDateFormatter.formatInr(remaining)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isOver) ExpenseCrimson else InkBlack,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(SubtleHairlineLight)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "Safe Daily Spend (${remainingDays}d)",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSlate,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${CurrencyAndDateFormatter.formatInr(safeDailySpend)} / day",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrandSapphire,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OfflineTrustBadge(
    modifier: Modifier = Modifier,
    onDarkBackground: Boolean = false
) {
    val bgColor = if (onDarkBackground) GlassWhiteFill else IncomeEmeraldSoft
    val borderColor = if (onDarkBackground) GlassWhiteBorder else IncomeMint.copy(alpha = 0.3f)
    val textColor = if (onDarkBackground) Color.White else IncomeMint

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = "Offline Shield",
            tint = textColor,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "100% On-Device • Private",
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}

@Composable
fun GlympseCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SubtleHairlineLight,
    backgroundColor: Color = SheetPureWhite,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = if (onClick != null) {
            modifier
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            modifier
        },
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefix = when (transaction.type) {
        TransactionType.DEBIT -> "-"
        TransactionType.CREDIT -> ""
        TransactionType.SELF_TRANSFER -> "⇄ "
    }
    val wholeColor = when (transaction.type) {
        TransactionType.DEBIT -> InkBlack
        TransactionType.CREDIT -> IncomeMint
        TransactionType.SELF_TRANSFER -> TransferCyan
    }

    val timeSubtitle = CurrencyAndDateFormatter.formatCleanRowTimestamp(transaction.timestamp)
    val accountHint = if (!transaction.accountLast4.isNullOrBlank() && transaction.accountLast4 != "CASH") {
        " • ${transaction.bankName} ••${transaction.accountLast4}"
    } else if (transaction.channel == PaymentChannel.CASH) {
        " • Cash"
    } else {
        ""
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag("transaction_item_${transaction.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(SoftBentoCardBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(transaction.category, transaction.type),
                contentDescription = transaction.category,
                tint = InkBlack.copy(alpha = 0.78f),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.merchantName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.5.sp
                ),
                color = InkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$timeSubtitle$accountHint",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp
                ),
                color = InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        SplitDecimalAmountText(
            amount = transaction.amount,
            prefix = prefix,
            wholeFontSize = 16.sp,
            decimalFontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            wholeColor = wholeColor,
            decimalColor = InkMutedDecimal
        )
    }
}

fun categoryIcon(
    categoryName: String,
    type: TransactionType = TransactionType.DEBIT,
    iconKey: String? = null
): ImageVector {
    if (type == TransactionType.SELF_TRANSFER) return Icons.AutoMirrored.Filled.CompareArrows
    if (!iconKey.isNullOrBlank()) {
        when (iconKey.lowercase()) {
            "food" -> return Icons.Default.Fastfood
            "groceries" -> return Icons.Default.LocalGroceryStore
            "transport" -> return Icons.Default.DirectionsCar
            "shopping" -> return Icons.Default.ShoppingBag
            "bills" -> return Icons.Default.ElectricBolt
            "subscriptions" -> return Icons.Default.Subscriptions
            "investments" -> return Icons.AutoMirrored.Filled.TrendingUp
            "health" -> return Icons.Default.MedicalServices
            "transfers" -> return Icons.AutoMirrored.Filled.CompareArrows
            "salary" -> return Icons.Default.Work
            "receipt" -> return Icons.AutoMirrored.Filled.ReceiptLong
        }
    }
    return when (BuiltInCategory.fromDisplayName(categoryName)) {
        BuiltInCategory.FOOD_DINING -> Icons.Default.Fastfood
        BuiltInCategory.GROCERIES -> Icons.Default.LocalGroceryStore
        BuiltInCategory.TRANSPORT_FUEL -> Icons.Default.DirectionsCar
        BuiltInCategory.SHOPPING -> Icons.Default.ShoppingBag
        BuiltInCategory.BILLS_UTILITIES -> Icons.Default.ElectricBolt
        BuiltInCategory.SUBSCRIPTIONS -> Icons.Default.Subscriptions
        BuiltInCategory.INVESTMENTS -> Icons.AutoMirrored.Filled.TrendingUp
        BuiltInCategory.HEALTH -> Icons.Default.MedicalServices
        BuiltInCategory.TRANSFERS -> Icons.AutoMirrored.Filled.CompareArrows
        BuiltInCategory.SALARY_INCOME -> Icons.Default.Work
        BuiltInCategory.UNCATEGORIZED -> Icons.AutoMirrored.Filled.ReceiptLong
    }
}

fun channelIcon(channel: PaymentChannel): ImageVector {
    return when (channel) {
        PaymentChannel.UPI -> Icons.Default.QrCode2
        PaymentChannel.CARD -> Icons.Default.CreditCard
        PaymentChannel.BANK_TRANSFER -> Icons.Default.AccountBalance
        PaymentChannel.ATM -> Icons.Default.Atm
        PaymentChannel.CASH -> Icons.Default.Payments
    }
}

/**
 * Pre-warms ThreadLocal currency/date formatters and extended Material icon vectors across idle
 * frames after launch so the first navigation to Ledger, Analytics, or Settings does not stall.
 */
suspend fun warmUpDeferredUiAssets() {
    CurrencyAndDateFormatter.formatInr(0.0)
    BuiltInCategory.entries.forEach { categoryIcon(it.displayName) }
    PaymentChannel.entries.forEach { channelIcon(it) }
    androidx.compose.runtime.withFrameNanos {}
    listOf(
        Icons.Default.Search,
        Icons.Default.Clear,
        Icons.Default.FilterAltOff,
        Icons.Default.Sms,
        Icons.Default.CalendarToday
    )
    androidx.compose.runtime.withFrameNanos {}
    listOf(
        Icons.Default.BrightnessAuto,
        Icons.Default.LightMode,
        Icons.Default.DarkMode,
        Icons.Default.Check,
        Icons.Default.AddCircleOutline,
        Icons.Default.RestartAlt,
        Icons.Default.Edit,
        Icons.Default.DeleteOutline,
        Icons.Default.FileDownload,
        Icons.Default.FileUpload,
        Icons.Default.AutoAwesome,
        Icons.Default.NotificationsActive,
        Icons.Default.Language,
        Icons.Default.Code,
        Icons.AutoMirrored.Filled.OpenInNew
    )
}
