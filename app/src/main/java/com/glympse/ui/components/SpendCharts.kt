package com.glympse.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glympse.domain.model.BuiltInCategory
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkMutedDecimal
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.SapphireHighlight
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SubtleHairlineLight
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.CategorySpendSummary
import com.glympse.ui.viewmodel.DailySpendPoint
import com.glympse.ui.viewmodel.HeatmapDayCell
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class BubbleSlotSpec(
    val xFraction: Float,
    val yFraction: Float
)

/**
 * Static 3D-Rimmed Glassmorphic Category Bubble Cluster:
 * - Sizes are dynamically computed from each category's percentage so the largest percentage always
 *   has the largest circle (`~154.dp`), intermediate percentages scale proportionally and monotonically,
 *   and even a small `1%` category remains a readable `~84.dp` circle that is clearly smaller than
 *   higher-percentage categories.
 */
@Composable
fun GlassCategoryBubbleCluster(
    categories: List<CategorySpendSummary>,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Sort strictly by descending percentage (and amount) so Rank 0 is always the biggest percentage
    val displayItems: List<CategorySpendSummary> = remember(categories) {
        if (categories.isNotEmpty()) {
            categories
                .sortedWith(
                    compareByDescending<CategorySpendSummary> { it.percentage }
                        .thenByDescending { it.amount }
                )
                .take(6)
        } else {
            listOf(
                CategorySpendSummary(BuiltInCategory.SHOPPING.displayName, 0xFF8B5CF6, 0.0, 28.4f, 0, null),
                CategorySpendSummary(BuiltInCategory.FOOD_DINING.displayName, 0xFFF43F5E, 0.0, 21.6f, 0, null),
                CategorySpendSummary(BuiltInCategory.TRANSPORT_FUEL.displayName, 0xFFF59E0B, 0.0, 16.2f, 0, null),
                CategorySpendSummary(BuiltInCategory.BILLS_UTILITIES.displayName, 0xFF06B6D4, 0.0, 14.0f, 0, null),
                CategorySpendSummary(BuiltInCategory.GROCERIES.displayName, 0xFF10B981, 0.0, 11.3f, 0, null),
                CategorySpendSummary(BuiltInCategory.HEALTH.displayName, 0xFFEF4444, 0.0, 8.5f, 0, null)
            )
        }
    }

    // Compute percentage-driven diameters with strict monotonic ordering:
    // - Biggest percentage -> up to 154.dp
    // - Smallest percentage -> at least 84.dp (never tiny even for 1%, yet strictly smaller than >1% bubbles)
    val computedDiametersDp: List<Float> = remember(displayItems) {
        val n = displayItems.size
        if (n == 0) {
            emptyList()
        } else if (n == 1) {
            listOf(152f)
        } else {
            val minD = 84f
            val maxD = 154f
            val maxPct = displayItems.maxOf { it.percentage }.coerceAtLeast(0.1f)
            val minPct = displayItems.minOf { it.percentage }.coerceAtLeast(0f)
            val pctSpan = (maxPct - minPct).coerceAtLeast(0.01f)

            val rawSizes = displayItems.mapIndexed { idx, item ->
                // Normalized 0..1 within the displayed set (using damped sqrt so 1% doesn't collapse to 0)
                val normalized = if (maxPct - minPct < 0.05f) {
                    1f - (idx.toFloat() / (n - 1).coerceAtLeast(1))
                } else {
                    val linearNorm = ((item.percentage - minPct) / pctSpan).coerceIn(0f, 1f)
                    sqrt(linearNorm)
                }
                // Blend 65% percentage curve + 35% rank progression so every rank step is well-proportioned
                val rankNorm = 1f - (idx.toFloat() / (n - 1).coerceAtLeast(1))
                val blended = (normalized * 0.65f) + (rankNorm * 0.35f)
                minD + (maxD - minD) * blended
            }.toMutableList()

            // Guarantee strict monotonic ordering: if item[i].percentage < item[i-1].percentage,
            // ensure diameter[i] is at least 5.dp smaller than diameter[i-1]
            for (i in 1 until n) {
                val prevDiameter = rawSizes[i - 1]
                if (displayItems[i].percentage < displayItems[i - 1].percentage - 0.01f) {
                    val maxAllowed = prevDiameter - 5f
                    if (rawSizes[i] > maxAllowed) {
                        rawSizes[i] = maxAllowed
                    }
                } else if (rawSizes[i] > prevDiameter) {
                    rawSizes[i] = prevDiameter
                }
            }

            // If the smallest bubble dipped below minD after monotonic clamping, rescale smoothly into [minD, maxD]
            val currentMin = rawSizes.minOrNull() ?: minD
            val currentMax = rawSizes.maxOrNull() ?: maxD
            if (currentMin < minD && currentMax > currentMin) {
                rawSizes.map { d ->
                    minD + ((d - currentMin) / (currentMax - currentMin)) * (maxD - minD)
                }
            } else {
                rawSizes.map { it.coerceIn(minD, maxD) }
            }
        }
    }

    // Balanced 6-slot spatial layout ordered from largest slot to smallest slot so circles never collide
    val slots = remember {
        listOf(
            BubbleSlotSpec(xFraction = 0.63f, yFraction = 0.49f),
            BubbleSlotSpec(xFraction = 0.26f, yFraction = 0.22f),
            BubbleSlotSpec(xFraction = 0.29f, yFraction = 0.79f),
            BubbleSlotSpec(xFraction = 0.72f, yFraction = 0.16f),
            BubbleSlotSpec(xFraction = 0.70f, yFraction = 0.83f),
            BubbleSlotSpec(xFraction = 0.20f, yFraction = 0.51f)
        )
    }

    Layout(
        content = {
            displayItems.forEachIndexed { idx, item ->
                val diameter = computedDiametersDp.getOrElse(idx) { 100f }.dp
                GlassSphereBubble(
                    categoryName = item.categoryName,
                    iconKey = item.iconKey,
                    percentage = item.percentage,
                    diameter = diameter,
                    onClick = { onCategoryClick(item.categoryName) }
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(390.dp)
    ) { measurables, constraints ->
        val widthPx = constraints.maxWidth
        val heightPx = 390.dp.roundToPx()
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        layout(widthPx, heightPx) {
            placeables.forEachIndexed { idx, placeable ->
                val slot = slots.getOrNull(idx) ?: return@forEachIndexed
                val x = (widthPx * slot.xFraction - placeable.width / 2f).roundToInt()
                val y = (heightPx * slot.yFraction - placeable.height / 2f).roundToInt()
                placeable.placeRelative(x, y)
            }
        }
    }
}

@Composable
private fun GlassSphereBubble(
    categoryName: String,
    iconKey: String?,
    percentage: Float,
    diameter: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pctFormatted = String.format(Locale.US, "%.1f%%", percentage)
    val isLarge = diameter >= 120.dp

    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .drawBehind {
                val r = size.minDimension / 2f
                // 1. Uniform translucent 3D glass sphere body (no different category colors behind text)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.05f),
                            SapphireHighlight.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.24f)
                        ),
                        center = Offset(size.width * 0.55f, size.height * 0.55f),
                        radius = r
                    ),
                    radius = r
                )
                // 2. Soft inner rim glow
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f),
                    radius = r - 1.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
                // 3. Signature Specular Top-Left White Arc Highlight
                val strokePx = if (isLarge) 2.6.dp.toPx() else 2.dp.toPx()
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.38f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.7f, size.height * 0.7f)
                    ),
                    startAngle = 192f,
                    sweepAngle = 96f,
                    useCenter = false,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = categoryIcon(categoryName, iconKey = iconKey),
                contentDescription = categoryName,
                tint = Color.White,
                modifier = Modifier.size(if (isLarge) 22.dp else 17.dp)
            )
            Spacer(modifier = Modifier.height(if (isLarge) 5.dp else 2.dp))
            Text(
                text = categoryName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InterFontFamily,
                    fontSize = if (isLarge) 11.5.sp else 9.5.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Color.White.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = pctFormatted,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = InterFontFamily,
                    fontSize = if (isLarge) 16.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Clean Interactive Daily Spend Chart styled for the Alabaster Light Sheet.
 */
@Composable
fun InteractiveDailySpendCanvas(
    points: List<DailySpendPoint>,
    is30DayAreaMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points.size, is30DayAreaMode) {
        mutableIntStateOf(points.lastIndex.coerceAtLeast(0))
    }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[safeIndex]
    val maxAmount = (points.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(100.0)

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "chartProgress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = selectedPoint.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSlate
                )
                SplitDecimalAmountText(
                    amount = selectedPoint.amount,
                    wholeFontSize = 20.sp,
                    decimalFontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    wholeColor = InkBlack,
                    decimalColor = InkMutedDecimal
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SoftBentoCardBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Tap bars to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSlate
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val idx = ((offset.x / width) * points.size)
                            .toInt()
                            .coerceIn(0, points.lastIndex)
                        selectedIndex = idx
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableHeight = (canvasHeight - topPad - bottomPad).coerceAtLeast(10f)

                for (step in 0..2) {
                    val y = topPad + (usableHeight * step / 2f)
                    drawLine(
                        color = SubtleHairlineLight,
                        start = Offset(0f, y),
                        end = Offset(canvasWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (!is30DayAreaMode) {
                    val slotWidth = canvasWidth / points.size
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(30.dp.toPx())

                    points.forEachIndexed { idx, pt ->
                        val ratio = ((pt.amount / maxAmount).toFloat() * animProgress).coerceIn(0.06f, 1f)
                        val barHeight = usableHeight * ratio
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = topPad + usableHeight - barHeight
                        val isSelected = idx == safeIndex

                        drawRoundRect(
                            color = if (isSelected) BrandSapphire else BrandSapphire.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                } else {
                    val count = points.size
                    val stepX = if (count > 1) canvasWidth / (count - 1) else canvasWidth
                    val linePath = Path()
                    val fillPath = Path()

                    points.forEachIndexed { idx, pt ->
                        val ratio = ((pt.amount / maxAmount).toFloat() * animProgress).coerceIn(0f, 1f)
                        val x = idx * stepX
                        val y = topPad + usableHeight * (1f - ratio)
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, topPad + usableHeight)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }

                    fillPath.lineTo(canvasWidth, topPad + usableHeight)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                BrandSapphire.copy(alpha = 0.26f),
                                BrandSapphire.copy(alpha = 0.01f)
                            ),
                            startY = topPad,
                            endY = topPad + usableHeight
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = BrandSapphire,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    val activeX = safeIndex * stepX
                    val activeRatio = ((points[safeIndex].amount / maxAmount).toFloat() * animProgress).coerceIn(0f, 1f)
                    val activeY = topPad + usableHeight * (1f - activeRatio)

                    drawCircle(
                        color = BrandSapphire,
                        radius = 5.dp.toPx(),
                        center = Offset(activeX, activeY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.2.dp.toPx(),
                        center = Offset(activeX, activeY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!is30DayAreaMode) {
                points.forEachIndexed { idx, pt ->
                    Text(
                        text = pt.label.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == safeIndex) InkBlack else InkMutedDecimal
                    )
                }
            } else {
                val indices = listOf(0, points.size / 4, points.size / 2, (points.size * 3) / 4, points.lastIndex)
                    .distinct()
                indices.forEach { i ->
                    Text(
                        text = points[i].label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMutedDecimal
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategorySpendSummary>,
    totalSpend: Double,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(124.dp)) {
                val strokeWidth = 16.dp.toPx()
                if (categories.isEmpty() || totalSpend <= 0.0) {
                    drawArc(
                        color = SubtleHairlineLight,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                } else {
                    var startAngle = -90f
                    categories.forEach { cat ->
                        val sweep = ((cat.percentage / 100f) * 360f).coerceAtLeast(4f)
                        drawArc(
                            color = Color(cat.colorHex),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2.5f).coerceAtLeast(2f),
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSlate
                )
                Text(
                    text = CurrencyAndDateFormatter.formatCompactInr(totalSpend),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = InkBlack
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.take(4).forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cat.categoryName,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkBlack,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${cat.percentage.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSlate
                    )
                }
            }
        }
    }
}

@Composable
fun DailySpendHeatmapGrid(
    cells: List<HeatmapDayCell>,
    modifier: Modifier = Modifier
) {
    if (cells.isEmpty()) return
    val weeks = remember(cells) { cells.chunked(7) }
    val maxRows = remember(weeks) { (weeks.maxOfOrNull { it.size } ?: 7).coerceAtLeast(1) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val selectedCell = remember(cells, selectedDate) {
        selectedDate?.let { d -> cells.firstOrNull { it.date == d } }
    }
    val cellDp = 18.dp
    val gapYDp = 4.dp
    val gridHeight = cellDp * maxRows + gapYDp * (maxRows - 1).coerceAtLeast(0)
    val sheetColor = SheetPureWhite
    val brandColor = BrandSapphire
    val borderLight = SubtleHairlineLight
    val borderSelected = InkBlack

    Column(modifier = modifier.fillMaxWidth()) {
        // Interactive Selected Mark Details Readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SheetPureWhite)
                .border(1.dp, SubtleHairlineLight, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("heatmap_selected_readout"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedCell != null) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = CurrencyAndDateFormatter.formatHeatmapDate(selectedCell.date),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedCell.spendAmount > 0.0) {
                            "Daily debit total"
                        } else {
                            "No debit spend recorded"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSlate,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                SplitDecimalAmountText(
                    amount = selectedCell.spendAmount,
                    wholeFontSize = 18.sp,
                    decimalFontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    wholeColor = if (selectedCell.spendAmount > 0.0) BrandSapphire else InkBlack,
                    decimalColor = InkMutedDecimal
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = InkSlate,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tap any square to view date & spend",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(gridHeight)
                .semantics { contentDescription = "12-week daily spend intensity heatmap" }
                .pointerInput(weeks) {
                    detectTapGestures { offset ->
                        val colCount = weeks.size
                        if (colCount == 0) return@detectTapGestures
                        val cellPx = cellDp.toPx().coerceAtMost(size.width / colCount.toFloat())
                        val gapYPx = gapYDp.toPx()
                        val gapXPx = if (colCount > 1) {
                            ((size.width - colCount * cellPx) / (colCount - 1)).coerceAtLeast(0f)
                        } else {
                            0f
                        }
                        val col = (offset.x / (cellPx + gapXPx).coerceAtLeast(1f))
                            .toInt()
                            .coerceIn(0, weeks.lastIndex)
                        val week = weeks[col]
                        if (week.isEmpty()) return@detectTapGestures
                        val row = (offset.y / (cellPx + gapYPx).coerceAtLeast(1f))
                            .toInt()
                            .coerceIn(0, week.lastIndex)
                        selectedDate = week[row].date
                    }
                }
        ) {
            val colCount = weeks.size
            if (colCount == 0) return@Canvas
            val cellPx = cellDp.toPx().coerceAtMost(size.width / colCount.toFloat())
            val gapYPx = gapYDp.toPx()
            val gapXPx = if (colCount > 1) {
                ((size.width - colCount * cellPx) / (colCount - 1)).coerceAtLeast(0f)
            } else {
                0f
            }
            val radiusPx = 4.dp.toPx()
            val cornerRadius = CornerRadius(radiusPx, radiusPx)
            val cellSize = Size(cellPx, cellPx)
            val level1Color = brandColor.copy(alpha = 0.20f)
            val level2Color = brandColor.copy(alpha = 0.45f)
            val level3Color = brandColor.copy(alpha = 0.75f)
            val lightStroke = Stroke(width = 0.75.dp.toPx())
            val selectedStroke = Stroke(width = 1.8.dp.toPx())

            weeks.forEachIndexed { colIdx, week ->
                val x = colIdx * (cellPx + gapXPx)
                week.forEachIndexed { rowIdx, cell ->
                    val y = rowIdx * (cellPx + gapYPx)
                    val topLeft = Offset(x, y)
                    val cellColor = when (cell.intensityLevel) {
                        0 -> sheetColor
                        1 -> level1Color
                        2 -> level2Color
                        3 -> level3Color
                        else -> brandColor
                    }
                    drawRoundRect(
                        color = cellColor,
                        topLeft = topLeft,
                        size = cellSize,
                        cornerRadius = cornerRadius
                    )
                    if (selectedCell?.date == cell.date) {
                        drawRoundRect(
                            color = borderSelected,
                            topLeft = topLeft,
                            size = cellSize,
                            cornerRadius = cornerRadius,
                            style = selectedStroke
                        )
                    } else if (cell.intensityLevel == 0) {
                        drawRoundRect(
                            color = borderLight,
                            topLeft = topLeft,
                            size = cellSize,
                            cornerRadius = cornerRadius,
                            style = lightStroke
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = InkMutedDecimal)
            Spacer(modifier = Modifier.width(6.dp))
            listOf(
                SheetPureWhite,
                BrandSapphire.copy(alpha = 0.20f),
                BrandSapphire.copy(alpha = 0.45f),
                BrandSapphire.copy(alpha = 0.75f),
                BrandSapphire
            ).forEachIndexed { idx, c ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(11.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c)
                        .then(
                            if (idx == 0) {
                                Modifier.border(0.75.dp, SubtleHairlineLight, RoundedCornerShape(3.dp))
                            } else {
                                Modifier
                            }
                        )
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Peak", style = MaterialTheme.typography.labelSmall, color = InkMutedDecimal)
        }
    }
}
