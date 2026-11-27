package com.glympse.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glympse.ui.components.AmbientGlowBackdrop
import com.glympse.ui.components.DailySpendHeatmapGrid
import com.glympse.ui.components.FrostedCircleIconButton
import com.glympse.ui.components.GlassCategoryBubbleCluster
import com.glympse.ui.components.SapphireHeroStage
import com.glympse.ui.components.SplitDecimalAmountText
import com.glympse.ui.components.categoryIcon
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.GlassSubtitleBlue
import com.glympse.ui.theme.GlassWhiteBorder
import com.glympse.ui.theme.GlassWhiteFill
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkMutedDecimal
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SubtleHairlineLight
import com.glympse.ui.viewmodel.CategorySpendSummary
import com.glympse.ui.viewmodel.MerchantSpendSummary
import com.glympse.ui.viewmodel.GlympseViewModel

/**
 * Analytics Screen directly inspired by the Right Screen of the user's reference image:
 * - Upper Stage: Deep Royal Sapphire backdrop with synced interactive `< Month / Time Period >` selector
 *   and the 6 floating 3D glass category bubbles (`Groceries 32.8%`, `Clothes 16.1%`, etc.).
 * - Lower Stage: Crisp Alabaster White rounded sheet (`32.dp` top corners) with `"Expenses"` + `"View All"`,
 *   centered split-decimal total (`₹1,842.56` style), and 2-column soft bento category cards!
 */
@Composable
fun AnalyticsScreen(
    metrics: GlympseViewModel.DashboardMetrics,
    onShiftMonth: (Long) -> Unit,
    onOpenTimePeriodPicker: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onViewAllClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val categoryRows = remember(metrics.categoryBreakdown) {
        metrics.categoryBreakdown.chunked(2)
    }

    AmbientGlowBackdrop(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
        // ====================================================================
        // UPPER STAGE: Deep Royal Sapphire + Floating 3D Glass Category Bubbles
        // ====================================================================
        item(key = "analytics_hero", contentType = "hero") {
            SapphireHeroStage {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar: Centered Time Period & Month Selector Pill (Left & Right redundant icons removed per Point 4)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                    .clickable { onShiftMonth(-1) },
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
                                    .testTag("analytics_period_selector_button"),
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
                                    .clickable { onShiftMonth(1) },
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
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Floating 3D Glass Category Bubble Cluster
                    GlassCategoryBubbleCluster(
                        categories = metrics.categoryBreakdown,
                        onCategoryClick = onCategoryClick
                    )
                }
            }
        }

        // ====================================================================
        // LOWER STAGE: Transparent Layer Over Ambient Glow Backdrop
        // ====================================================================
        item(key = "analytics_expenses_header", contentType = "expenses_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Row: "Expenses" + "View All"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Expenses",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        ),
                        color = InkBlack
                    )
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrandSapphire,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onViewAllClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Centered Large Split-Decimal Total (`₹1,842.56` style from Right Screen)
                SplitDecimalAmountText(
                    amount = metrics.monthExpense,
                    wholeFontSize = 38.sp,
                    decimalFontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    wholeColor = InkBlack,
                    decimalColor = InkMutedDecimal
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (categoryRows.isEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Scan your SMS inbox or add an entry to view category insights.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
            }
        }

        // 2-Column Soft Category Bento Grid rows (lazily composed)
        itemsIndexed(
            items = categoryRows,
            key = { idx, _ -> "analytics_cat_row_$idx" },
            contentType = { _, _ -> "cat_row" }
        ) { _, pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { cat ->
                    CategoryBentoCard(
                        item = cat,
                        onClick = { onCategoryClick(cat.categoryName) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Top 5 Merchants Section
        if (metrics.topMerchants.isNotEmpty()) {
            item(key = "analytics_top_merchants", contentType = "top_merchants") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SoftBentoCardBg)
                        .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Top Merchants & VPAs",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBlack
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxMerchantSpend = (metrics.topMerchants.firstOrNull()?.totalAmount ?: 1.0)
                        .coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        metrics.topMerchants.forEachIndexed { idx, merchant ->
                            TopMerchantCleanRow(
                                rank = idx + 1,
                                merchant = merchant,
                                fraction = (merchant.totalAmount / maxMerchantSpend).toFloat().coerceIn(0.06f, 1f)
                            )
                        }
                    }
                }
            }
        }

        // 12-Week Spend Intensity Heatmap
        item(key = "analytics_heatmap", contentType = "heatmap") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "12-Week Spend Intensity",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Daily debit activity across the last 84 days",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSlate
                )
                Spacer(modifier = Modifier.height(14.dp))
                DailySpendHeatmapGrid(cells = metrics.heatmapCells)
            }
        }
    }
    }
}

/**
 * Soft Category Bento Card matching the bottom cards of the Right Screen in the reference image:
 * - Top row: Category Name (`Groceries`) on left + subtle icon on right
 * - Bottom row: Split-decimal amount (`₹604.36`)
 */
@Composable
private fun CategoryBentoCard(
    item: CategorySpendSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SoftBentoCardBg)
            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.categoryName,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                ),
                color = InkSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = categoryIcon(item.categoryName, iconKey = item.iconKey),
                contentDescription = item.categoryName,
                tint = InkSlate,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SplitDecimalAmountText(
            amount = item.amount,
            wholeFontSize = 19.sp,
            decimalFontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            wholeColor = InkBlack,
            decimalColor = InkMutedDecimal
        )
    }
}

@Composable
private fun TopMerchantCleanRow(
    rank: Int,
    merchant: MerchantSpendSummary,
    fraction: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(SheetPureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandSapphire
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = merchant.merchantName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBlack,
                        maxLines = 1
                    )
                    Text(
                        text = "${merchant.category} • ${merchant.transactionCount} txns",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
            }
            SplitDecimalAmountText(
                amount = merchant.totalAmount,
                wholeFontSize = 15.sp,
                decimalFontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                wholeColor = InkBlack,
                decimalColor = InkMutedDecimal
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(SheetPureWhite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BrandSapphire)
            )
        }
    }
}
