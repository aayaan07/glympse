package com.glympse.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.BackgroundScanMode
import com.glympse.data.local.CustomCategoryItem
import com.glympse.data.local.TransactionEntity
import com.glympse.data.repository.BatchIngestSummary
import com.glympse.domain.model.BuiltInCategory
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import com.glympse.ui.theme.ActiveAccentSurface
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.ExpenseCrimson
import com.glympse.ui.theme.ExpenseRoseSoft
import com.glympse.ui.theme.IncomeEmeraldSoft
import com.glympse.ui.theme.IncomeMint
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkMutedDecimal
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.JetBrainsMonoFontFamily
import com.glympse.ui.theme.SapphireDeepest
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SoftPillBg
import com.glympse.ui.theme.SubtleHairlineLight
import com.glympse.ui.theme.TransferCyan
import com.glympse.ui.theme.TransferSkySoft
import com.glympse.ui.theme.WarningAmber
import com.glympse.ui.theme.WarningAmberSoft
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.AppNotificationItem
import com.glympse.ui.viewmodel.CategorySpendSummary
import com.glympse.ui.viewmodel.HomePeriodMode
import com.glympse.ui.viewmodel.NotificationKind
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Time Period & Month/Week Picker Popup Dialog (Point 4).
 * Triggered when clicking the center label in the top `< Month / Period >` pill on the Home Screen.
 */
@SuppressLint("NewApi")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimePeriodPickerDialog(
    currentYearMonth: YearMonth,
    currentPeriodMode: HomePeriodMode,
    onSelectPeriodMode: (HomePeriodMode) -> Unit,
    onSelectSpecificMonth: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var pickerYear by remember(currentYearMonth) { mutableIntStateOf(currentYearMonth.year) }

    val currentMonthYm = remember { YearMonth.now() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SheetPureWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, SubtleHairlineLight),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Select Time Period",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkBlack
                )
                Text(
                    text = "Choose a quick time window or any specific month & year",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSlate
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Time Range Pills (Current Month, This Week, Last 30D, Last 90D, This Year, All Time)
                Text(
                    text = "Quick Ranges",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        HomePeriodMode.SPECIFIC_MONTH,
                        HomePeriodMode.THIS_WEEK,
                        HomePeriodMode.LAST_30_DAYS,
                        HomePeriodMode.LAST_90_DAYS,
                        HomePeriodMode.THIS_YEAR,
                        HomePeriodMode.ALL_TIME
                    ).forEach { mode ->
                        val active = if (mode == HomePeriodMode.SPECIFIC_MONTH) {
                            currentPeriodMode == HomePeriodMode.SPECIFIC_MONTH && currentYearMonth == currentMonthYm
                        } else {
                            currentPeriodMode == mode
                        }
                        val label = if (mode == HomePeriodMode.SPECIFIC_MONTH) {
                            "Current Month"
                        } else {
                            mode.shortLabel
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) BrandSapphire else SoftBentoCardBg)
                                .clickable { onSelectPeriodMode(mode) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("quick_range_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else InkBlack
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = SubtleHairlineLight)
                Spacer(modifier = Modifier.height(14.dp))

                // Year Selector Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Month",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkSlate
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SoftBentoCardBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { pickerYear -= 1 },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Year",
                                tint = InkBlack
                            )
                        }
                        Text(
                            text = pickerYear.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { pickerYear += 1 },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Year",
                                tint = InkBlack
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 12-Month Grid (4 rows x 3 columns)
                val months = Month.entries.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    months.forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMonths.forEach { m ->
                                val candidateYm = YearMonth.of(pickerYear, m)
                                val isSelected = currentPeriodMode == HomePeriodMode.SPECIFIC_MONTH &&
                                    currentYearMonth == candidateYm
                                val shortName = m.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) ActiveAccentSurface else SoftBentoCardBg)
                                        .clickable { onSelectSpecificMonth(candidateYm) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) Color.White else InkBlack
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = InkSlate)
                    }
                }
            }
        }
    }
}

/**
 * Reusable in-window bottom sheet container that combines:
 * 1. In-window rendering (sharing Activity's windowToken so software keyboard never gets stuck)
 * 2. Smooth slide-up & slide-down animations ([sheetModifier] for enter/exit transitions + measured full-height drag-to-dismiss)
 */
@Composable
private fun DraggableBottomSheetContainer(
    isKeyboardActive: Boolean,
    onHideKeyboard: () -> Unit,
    onDismiss: () -> Unit,
    sheetModifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val latestIsKeyboardActive by rememberUpdatedState(isKeyboardActive)
    val latestOnHideKeyboard by rememberUpdatedState(onHideKeyboard)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val dismissThresholdFloorPx = remember(density) { with(density) { 110.dp.toPx() } }

    val settleOrDismiss: (Float) -> Unit = { velocityY ->
        val currentTargetExitPx = if (sheetHeightPx > 0f) sheetHeightPx else 1800f
        val dismissThresholdPx = minOf(dismissThresholdFloorPx, currentTargetExitPx * 0.30f)
        if (!isDismissing && (offsetY.value >= dismissThresholdPx || velocityY > 750f)) {
            isDismissing = true
            latestOnHideKeyboard()
            coroutineScope.launch {
                val remainingFraction = ((currentTargetExitPx - offsetY.value) / currentTargetExitPx)
                    .coerceIn(0.15f, 1f)
                val durationMs = (280f * remainingFraction).roundToInt().coerceIn(130, 280)
                offsetY.animateTo(
                    targetValue = currentTargetExitPx,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
                )
                latestOnDismiss()
            }
        } else if (!isDismissing && offsetY.value > 0f) {
            coroutineScope.launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && offsetY.value > 0f && available.y < 0f && !isDismissing) {
                    val consumedY = available.y.coerceAtLeast(-offsetY.value)
                    coroutineScope.launch {
                        offsetY.snapTo((offsetY.value + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && scrollState.value == 0 && !isDismissing) {
                    if (offsetY.value == 0f && latestIsKeyboardActive) {
                        latestOnHideKeyboard()
                    }
                    coroutineScope.launch {
                        offsetY.snapTo((offsetY.value + available.y).coerceAtLeast(0f))
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offsetY.value > 0f && !isDismissing) {
                    settleOrDismiss(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val targetExitPx = if (sheetHeightPx > 0f) sheetHeightPx else 1800f
    val scrimProgress = (offsetY.value / targetExitPx).coerceIn(0f, 1f)
    val scrimAlpha = (0.54f * (1f - scrimProgress)).coerceIn(0f, 0.54f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (latestIsKeyboardActive) {
                    latestOnHideKeyboard()
                } else if (!isDismissing) {
                    isDismissing = true
                    latestOnHideKeyboard()
                    latestOnDismiss()
                }
            }
            .statusBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(sheetModifier)
                .onSizeChanged { size ->
                    if (size.height > 0) {
                        sheetHeightPx = size.height.toFloat()
                    }
                }
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(SheetPureWhite)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    latestOnHideKeyboard()
                }
                .nestedScroll(nestedScrollConnection)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = bottomPadding)
        ) {
            // Dedicated Top Drag Handle Touch Zone (allows dragging the sheet down smoothly from the handle at any scroll position)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                if (latestIsKeyboardActive) latestOnHideKeyboard()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (!isDismissing) {
                                    coroutineScope.launch {
                                        offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))
                                    }
                                }
                            },
                            onDragEnd = {
                                val velocityY = velocityTracker.calculateVelocity().y
                                settleOrDismiss(velocityY)
                            },
                            onDragCancel = {
                                settleOrDismiss(0f)
                            }
                        )
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(SubtleHairlineLight)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            content()
        }
    }
}

/**
 * Dedicated Notifications & SMS Activity Center Sheet (Point 3).
 * Rendered as an in-window bottom sheet overlay inside the Activity's root Box.
 */
@Composable
fun NotificationsCenterBottomSheet(
    notifications: List<AppNotificationItem>,
    onClearAll: () -> Unit,
    onOpenBudgetSettings: () -> Unit,
    onDismiss: () -> Unit,
    sheetModifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    BackHandler(enabled = true) {
        onDismiss()
    }

    DraggableBottomSheetContainer(
        isKeyboardActive = false,
        onHideKeyboard = {},
        onDismiss = onDismiss,
        sheetModifier = sheetModifier,
        bottomPadding = 24.dp
    ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget Alerts",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkBlack,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notifications.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ActiveAccentSurface)
                                .clickable(onClick = onClearAll)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("mark_as_read_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Mark as read",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Mark as read",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Budget Alerts",
                            tint = InkSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "100% On-device alerts for 80% and 100% monthly & category budget thresholds",
                style = MaterialTheme.typography.bodySmall,
                color = InkSlate
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Local System Alert Permission Banner (if Android 13+ and not granted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (hasNotifPermission) IncomeEmeraldSoft else WarningAmberSoft)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Icon(
                        imageVector = if (hasNotifPermission) {
                            Icons.Default.NotificationsActive
                        } else {
                            Icons.Default.NotificationsOff
                        },
                        contentDescription = "Notification Status",
                        tint = if (hasNotifPermission) IncomeMint else WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (hasNotifPermission) {
                                "Local Budget Alerts Active"
                            } else {
                                "Enable Local Budget Alerts"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = InkBlack
                        )
                        Text(
                            text = "Notifies locally at 80% and 100% monthly spend thresholds",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSlate
                        )
                    }
                }

                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ActiveAccentSurface)
                            .clickable {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (notifications.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SoftBentoCardBg)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "All caught up",
                        tint = InkSlate,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No active budget alerts",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBlack
                    )
                    Text(
                        text = "Alerts appear here when your overall or category spend reaches 80% or 100% of your budget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifications.forEach { item ->
                        val (icon, tint, chipBg) = when (item.kind) {
                            NotificationKind.BUDGET_ALERT -> Triple(
                                Icons.Default.WarningAmber,
                                ExpenseCrimson,
                                ExpenseRoseSoft
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SoftBentoCardBg)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(chipBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = item.title,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = InkBlack,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyAndDateFormatter.formatCleanRowTimestamp(item.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSlate
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSlate
                                )
                            }
                        }
                    }
                }
            }
    }
}

@Composable
fun OnboardingAndInboxSyncPanel(
    selectedWindowDays: Int?,
    isScanning: Boolean,
    scanSummary: BatchIngestSummary?,
    onSelectWindowDays: (Int?) -> Unit,
    onScanRealInbox: () -> Unit,
    backgroundSmsScanEnabled: Boolean = true,
    backgroundScanMode: BackgroundScanMode = BackgroundScanMode.REALTIME_NEW_SMS,
    hasCompletedInitialFullScan: Boolean = false,
    onToggleBackgroundSmsScan: (Boolean) -> Unit = {},
    onSelectBackgroundScanMode: (BackgroundScanMode) -> Unit = {},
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SoftBentoCardBg)
            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "SMS Sync & Auto-Scan",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = InkBlack
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Automatically reads bank & UPI transaction SMS on-device. Enable background sync for instant updates.",
            style = MaterialTheme.typography.bodySmall,
            color = InkSlate
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Background SMS Scan Master Toggle + 2 Mode Options
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SheetPureWhite)
                .border(1.dp, SubtleHairlineLight, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleBackgroundSmsScan(!backgroundSmsScanEnabled) }
                    .testTag("background_scan_sms_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Scan SMS in Background",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = InkBlack
                    )
                    Text(
                        text = if (backgroundSmsScanEnabled) {
                            when (backgroundScanMode) {
                                BackgroundScanMode.REALTIME_NEW_SMS ->
                                    "Active • Scans on new SMS arrival + when app is opened"
                                BackgroundScanMode.TWICE_DAILY_10AM_10PM ->
                                    "Active • Scans twice daily (10 AM & 10 PM) + when app is opened"
                            }
                        } else {
                            "Disabled • Only scans when the app is opened"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
                Switch(
                    checked = backgroundSmsScanEnabled,
                    onCheckedChange = onToggleBackgroundSmsScan,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandSapphire,
                        uncheckedThumbColor = InkSlate,
                        uncheckedTrackColor = SoftPillBg
                    )
                )
            }

            AnimatedVisibility(visible = backgroundSmsScanEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = SubtleHairlineLight)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Background Scan Mode",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InkSlate
                    )

                    val modeOptions = listOf(
                        Triple(
                            BackgroundScanMode.REALTIME_NEW_SMS,
                            "On New SMS Arrival",
                            "Automatically updates whenever a transaction SMS arrives"
                        ),
                        Triple(
                            BackgroundScanMode.TWICE_DAILY_10AM_10PM,
                            "Twice Daily (10 AM & 10 PM)",
                            "Automatically scans at 10:00 AM and 10:00 PM each day"
                        )
                    )

                    modeOptions.forEach { (mode, title, subtitle) ->
                        val isSelected = backgroundScanMode == mode
                        val icon = if (mode == BackgroundScanMode.REALTIME_NEW_SMS) {
                            Icons.Default.Sms
                        } else {
                            Icons.Default.Schedule
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) ActiveAccentSurface else SoftBentoCardBg)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) ActiveAccentSurface else SubtleHairlineLight,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectBackgroundScanMode(mode) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("bg_scan_mode_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = if (isSelected) Color.White else BrandSapphire,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) Color.White else InkBlack
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.82f) else InkSlate
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftBentoCardBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (hasCompletedInitialFullScan) {
                        "Auto-sync on open: Last 7 days"
                    } else {
                        "Auto-sync on open: Full SMS history"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSlate,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = listOf(
                "90D" to 90,
                "6M" to 180,
                "1Y" to 365,
                "All Time" to null
            )
            options.forEach { (label, days) ->
                val selected = selectedWindowDays == days
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ActiveAccentSurface else SheetPureWhite)
                        .clickable { onSelectWindowDays(days) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else InkBlack
                    )
                }
            }
        }

        AnimatedVisibility(visible = isScanning || scanSummary != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SheetPureWhite)
                    .padding(14.dp)
            ) {
                if (isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = BrandSapphire,
                        trackColor = SoftPillBg
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                scanSummary?.let { summary ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FunnelStatBox("Scanned", summary.totalScanned.toString(), InkBlack)
                        FunnelStatBox("Bank SMS", summary.dltMatched.toString(), BrandSapphire)
                        FunnelStatBox("Saved", summary.insertedCount.toString(), IncomeMint)
                        FunnelStatBox("Skipped", "${summary.mergedDuplicatesCount + summary.rejectedCount}", ExpenseCrimson)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ActiveAccentSurface)
                .clickable(enabled = !isScanning) {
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
                .testTag("scan_inbox_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Sync,
                contentDescription = "Scan SMS",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Scan Inbox",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FunnelStatBox(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSlate
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualCashEntryBottomSheet(
    onDismiss: () -> Unit,
    onSaveManualTransaction: (
        amount: Double,
        type: TransactionType,
        category: String,
        merchantName: String,
        channel: PaymentChannel,
        notes: String
    ) -> Unit,
    categories: List<CustomCategoryItem> = AppPreferencesManager.defaultCategoryItems(),
    sheetModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    var isNoteFieldFocused by remember { mutableStateOf(false) }

    val hideKeyboardAndClearFocus = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
        isNoteFieldFocused = false
    }

    DisposableEffect(Unit) {
        onDispose { hideKeyboardAndClearFocus() }
    }

    val selectableCategories = remember(categories) {
        categories.filter { !it.name.equals(BuiltInCategory.UNCATEGORIZED.displayName, ignoreCase = true) }
            .ifEmpty { AppPreferencesManager.defaultCategoryItems() }
    }

    var expression by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransactionType.DEBIT) }
    var selectedChannel by remember { mutableStateOf(PaymentChannel.CASH) }
    var selectedCategory by remember(selectableCategories) {
        mutableStateOf(selectableCategories.firstOrNull()?.name ?: BuiltInCategory.FOOD_DINING.displayName)
    }
    var merchantOrNote by remember { mutableStateOf("") }

    val evaluatedAmount = remember(expression) {
        evaluateSimpleExpression(expression)
    }

    // Back press handler inside the Activity's window:
    // - If keyboard is open or input field is focused -> hide keyboard & clear focus first without closing Quick Entry!
    // - Otherwise -> cleanly close Quick Entry!
    BackHandler(enabled = true) {
        if (isImeVisible || isNoteFieldFocused) {
            hideKeyboardAndClearFocus()
        } else {
            hideKeyboardAndClearFocus()
            onDismiss()
        }
    }

    DraggableBottomSheetContainer(
        isKeyboardActive = isImeVisible || isNoteFieldFocused,
        onHideKeyboard = hideKeyboardAndClearFocus,
        onDismiss = onDismiss,
        sheetModifier = sheetModifier,
        bottomPadding = 18.dp
    ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Entry",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(TransactionType.DEBIT, TransactionType.CREDIT).forEach { type ->
                        val active = selectedType == type
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) ActiveAccentSurface else SoftPillBg)
                                .clickable {
                                    hideKeyboardAndClearFocus()
                                    selectedType = type
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else InkBlack
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Quick Entry",
                            tint = InkSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SoftBentoCardBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        hideKeyboardAndClearFocus()
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (expression.isNotBlank()) {
                    Text(
                        text = expression,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
                SplitDecimalAmountText(
                    amount = evaluatedAmount,
                    wholeFontSize = 38.sp,
                    decimalFontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    wholeColor = InkBlack,
                    decimalColor = InkMutedDecimal
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PaymentChannel.CASH, PaymentChannel.UPI, PaymentChannel.CARD).forEach { ch ->
                        val active = selectedChannel == ch
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) BrandSapphire else SheetPureWhite)
                                .clickable {
                                    hideKeyboardAndClearFocus()
                                    selectedChannel = ch
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = ch.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else InkBlack
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectableCategories.forEach { cat ->
                    val active = selectedCategory.equals(cat.name, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) ActiveAccentSurface else SoftPillBg)
                            .clickable {
                                hideKeyboardAndClearFocus()
                                selectedCategory = cat.name
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else InkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = merchantOrNote,
                onValueChange = { newValue ->
                    if (newValue.contains('\n')) {
                        merchantOrNote = newValue.replace("\n", "")
                        hideKeyboardAndClearFocus()
                    } else {
                        merchantOrNote = newValue
                    }
                },
                placeholder = {
                    Text(
                        text = "Payee or note (e.g. Coffee, Auto Rickshaw)…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSlate
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { hideKeyboardAndClearFocus() },
                    onNext = { hideKeyboardAndClearFocus() },
                    onGo = { hideKeyboardAndClearFocus() },
                    onSend = { hideKeyboardAndClearFocus() },
                    onSearch = { hideKeyboardAndClearFocus() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandSapphire,
                    unfocusedBorderColor = SubtleHairlineLight,
                    focusedContainerColor = SoftBentoCardBg,
                    unfocusedContainerColor = SoftBentoCardBg,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        isNoteFieldFocused = state.isFocused
                    }
                    .testTag("manual_note_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            val rows = listOf(
                listOf("7", "8", "9", "+"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "C"),
                listOf("00", "0", ".", "⌫")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SoftPillBg)
                                    .clickable {
                                        hideKeyboardAndClearFocus()
                                        when (key) {
                                            "C" -> expression = ""
                                            "⌫" -> if (expression.isNotEmpty()) {
                                                expression = expression.dropLast(1)
                                            }
                                            else -> if (expression.length < 14) {
                                                expression += key
                                            }
                                        }
                                    }
                                    .testTag("keypad_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "⌫") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = InkBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (key in listOf("+", "-", "C")) BrandSapphire else InkBlack,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    hideKeyboardAndClearFocus()
                    if (evaluatedAmount > 0.0) {
                        onSaveManualTransaction(
                            evaluatedAmount,
                            selectedType,
                            selectedCategory,
                            merchantOrNote.ifBlank { selectedCategory },
                            selectedChannel,
                            merchantOrNote
                        )
                    }
                },
                enabled = evaluatedAmount > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = ActiveAccentSurface),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_manual_entry_button")
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = "Save", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save ${CurrencyAndDateFormatter.formatInr(evaluatedAmount)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
    }
}

private fun evaluateSimpleExpression(expr: String): Double {
    if (expr.isBlank()) return 0.0
    return runCatching {
        var total = 0.0
        var currentSign = 1.0
        var token = ""
        for (ch in expr) {
            when (ch) {
                '+' -> {
                    total += currentSign * (token.toDoubleOrNull() ?: 0.0)
                    token = ""
                    currentSign = 1.0
                }
                '-' -> {
                    total += currentSign * (token.toDoubleOrNull() ?: 0.0)
                    token = ""
                    currentSign = -1.0
                }
                else -> token += ch
            }
        }
        total += currentSign * (token.toDoubleOrNull() ?: 0.0)
        total.coerceAtLeast(0.0)
    }.getOrDefault(0.0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailBottomSheet(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    onSaveChanges: (
        newCategory: String,
        newMerchantName: String,
        newNotes: String,
        newType: TransactionType,
        saveRuleForMerchant: Boolean
    ) -> Unit,
    onDelete: (Long) -> Unit,
    categories: List<CustomCategoryItem> = AppPreferencesManager.defaultCategoryItems(),
    sheetModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    var focusedFieldKey by remember { mutableStateOf<String?>(null) }

    val hideKeyboardAndClearFocus = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
        focusedFieldKey = null
    }

    DisposableEffect(Unit) {
        onDispose { hideKeyboardAndClearFocus() }
    }

    var merchantName by remember(transaction.id) { mutableStateOf(transaction.merchantName) }
    var selectedCategory by remember(transaction.id) { mutableStateOf(transaction.category) }
    var selectedType by remember(transaction.id) { mutableStateOf(transaction.type) }
    var notes by remember(transaction.id) { mutableStateOf(transaction.notes) }
    var rememberMerchantRule by remember(transaction.id) { mutableStateOf(true) }

    // Back press handler inside the Activity's window:
    // - If keyboard is open or any input field is focused -> hide keyboard & unfocus field first!
    // - Otherwise -> cleanly close Transaction Detail sheet!
    BackHandler(enabled = true) {
        if (isImeVisible || focusedFieldKey != null) {
            hideKeyboardAndClearFocus()
        } else {
            hideKeyboardAndClearFocus()
            onDismiss()
        }
    }

    DraggableBottomSheetContainer(
        isKeyboardActive = isImeVisible || focusedFieldKey != null,
        onHideKeyboard = hideKeyboardAndClearFocus,
        onDismiss = onDismiss,
        sheetModifier = sheetModifier,
        bottomPadding = 20.dp
    ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SplitDecimalAmountText(
                        amount = transaction.amount,
                        prefix = if (selectedType == TransactionType.DEBIT) "-" else "",
                        wholeFontSize = 36.sp,
                        decimalFontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        wholeColor = InkBlack,
                        decimalColor = InkMutedDecimal
                    )
                    Text(
                        text = CurrencyAndDateFormatter.formatFullTimestamp(transaction.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onDelete(transaction.id)
                        },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete",
                            tint = ExpenseCrimson
                        )
                    }
                    IconButton(
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Details",
                            tint = InkSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetadataChip(
                    label = "Account",
                    value = if (!transaction.accountLast4.isNullOrBlank()) {
                        "${transaction.bankName} ••${transaction.accountLast4}"
                    } else {
                        transaction.bankName
                    }
                )
                MetadataChip(label = "Channel", value = transaction.channel.label)
                if (!transaction.utrNumber.isNullOrBlank()) {
                    MetadataChip(label = "12-Digit UTR", value = transaction.utrNumber)
                }
                if (!transaction.vpa.isNullOrBlank()) {
                    MetadataChip(label = "VPA", value = transaction.vpa)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SapphireDeepest)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        hideKeyboardAndClearFocus()
                    }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = "Raw SMS",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RAW SMS RECORD",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = transaction.senderHeader,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = transaction.rawSmsBody,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        lineHeight = 19.sp
                    ),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionType.entries.forEach { t ->
                    val isSelected = selectedType == t
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) ActiveAccentSurface else SoftPillBg)
                            .clickable {
                                hideKeyboardAndClearFocus()
                                selectedType = t
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = t.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else InkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = merchantName,
                onValueChange = { newValue ->
                    if (newValue.contains('\n')) {
                        merchantName = newValue.replace("\n", "")
                        hideKeyboardAndClearFocus()
                    } else {
                        merchantName = newValue
                    }
                },
                label = { Text("Merchant Display Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { hideKeyboardAndClearFocus() },
                    onNext = { hideKeyboardAndClearFocus() },
                    onGo = { hideKeyboardAndClearFocus() },
                    onSend = { hideKeyboardAndClearFocus() },
                    onSearch = { hideKeyboardAndClearFocus() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandSapphire,
                    unfocusedBorderColor = SubtleHairlineLight,
                    focusedContainerColor = SoftBentoCardBg,
                    unfocusedContainerColor = SoftBentoCardBg,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            focusedFieldKey = "merchant_name"
                        } else if (focusedFieldKey == "merchant_name") {
                            focusedFieldKey = null
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = InkSlate
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val active = selectedCategory.equals(cat.name, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) ActiveAccentSurface else SoftPillBg)
                            .clickable {
                                hideKeyboardAndClearFocus()
                                selectedCategory = cat.name
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else InkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { newValue ->
                    if (newValue.contains('\n')) {
                        notes = newValue.replace("\n", "")
                        hideKeyboardAndClearFocus()
                    } else {
                        notes = newValue
                    }
                },
                label = { Text("Notes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { hideKeyboardAndClearFocus() },
                    onNext = { hideKeyboardAndClearFocus() },
                    onGo = { hideKeyboardAndClearFocus() },
                    onSend = { hideKeyboardAndClearFocus() },
                    onSearch = { hideKeyboardAndClearFocus() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandSapphire,
                    unfocusedBorderColor = SubtleHairlineLight,
                    focusedContainerColor = SoftBentoCardBg,
                    unfocusedContainerColor = SoftBentoCardBg,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            focusedFieldKey = "notes"
                        } else if (focusedFieldKey == "notes") {
                            focusedFieldKey = null
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SoftBentoCardBg)
                    .clickable {
                        hideKeyboardAndClearFocus()
                        rememberMerchantRule = !rememberMerchantRule
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberMerchantRule,
                    onCheckedChange = {
                        hideKeyboardAndClearFocus()
                        rememberMerchantRule = it
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ActiveAccentSurface,
                        checkmarkColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Remember rule for ${transaction.vpa ?: transaction.merchantName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkBlack
                    )
                    Text(
                        text = "Retroactively updates all matching merchant transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    hideKeyboardAndClearFocus()
                    onSaveChanges(
                        selectedCategory,
                        merchantName,
                        notes,
                        selectedType,
                        rememberMerchantRule
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveAccentSurface),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_detail_button")
            ) {
                Text(
                    text = "Save Changes",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
    }
}

@Composable
private fun MetadataChip(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SoftBentoCardBg)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = InkBlack
        )
    }
}

/**
 * Enhanced Monthly Budget & Category Sub-Limit Editor Sheet (Point 5 & Point 7).
 * Implemented as an in-window bottom sheet overlay inside the Activity's main window
 * (avoiding ModalBottomSheet's separate Dialog window bug where sheetState.hide() hides the sheet
 * while leaving the dialog & software keyboard stuck on screen).
 * - Pressing Back while the keyboard or any input field is active hides the keyboard & clears focus first.
 * - Pressing Enter / Done (✓) on the keyboard immediately hides the keyboard & clears focus.
 * - Pressing Back when the keyboard is closed cleanly dismisses Budget Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorBottomSheet(
    monthLabel: String,
    currentOverallLimit: Double,
    currentCategoryLimits: Map<String, Double>,
    currentCategorySpend: List<CategorySpendSummary> = emptyList(),
    categories: List<CustomCategoryItem> = AppPreferencesManager.defaultCategoryItems(),
    onDismiss: () -> Unit,
    onSaveBudget: (overall: Double, categoryLimits: Map<String, Double>) -> Unit,
    sheetModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    var focusedFieldKey by remember { mutableStateOf<String?>(null) }

    val hideKeyboardAndClearFocus = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
        focusedFieldKey = null
    }

    DisposableEffect(Unit) {
        onDispose {
            hideKeyboardAndClearFocus()
        }
    }

    var overallText by remember(currentOverallLimit) {
        mutableStateOf(currentOverallLimit.toInt().toString())
    }
    val categoryInputs = remember(currentCategoryLimits, categories) {
        mutableStateMapOf<String, String>().apply {
            categories
                .filter {
                    !it.name.equals(BuiltInCategory.UNCATEGORIZED.displayName, ignoreCase = true) &&
                        !it.name.equals(BuiltInCategory.SALARY_INCOME.displayName, ignoreCase = true) &&
                        !it.name.equals(BuiltInCategory.TRANSFERS.displayName, ignoreCase = true)
                }
                .forEach { cat ->
                    val existing = currentCategoryLimits[cat.name]
                    put(cat.name, existing?.toInt()?.toString().orEmpty())
                }
        }
    }

    val spendByCatMap = remember(currentCategorySpend) {
        currentCategorySpend.associateBy { it.categoryName }
    }

    // Back press handler inside the Activity's window:
    // - If keyboard is open or any input field is focused -> hide keyboard & unfocus field first!
    // - Otherwise -> cleanly close Budget Studio!
    BackHandler(enabled = true) {
        if (isImeVisible || focusedFieldKey != null) {
            hideKeyboardAndClearFocus()
        } else {
            hideKeyboardAndClearFocus()
            onDismiss()
        }
    }

    DraggableBottomSheetContainer(
        isKeyboardActive = isImeVisible || focusedFieldKey != null,
        onHideKeyboard = hideKeyboardAndClearFocus,
        onDismiss = onDismiss,
        sheetModifier = sheetModifier,
        bottomPadding = 24.dp
    ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Budget Studio • $monthLabel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )
                    Text(
                        text = "Configure your monthly ceiling and smart category allocations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )
                }
                IconButton(
                    onClick = {
                        hideKeyboardAndClearFocus()
                        onDismiss()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Budget Studio",
                        tint = InkSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Preset Chips (`₹25k`, `₹35k`, `₹45k`, `₹60k`, `₹80k`, `₹1L`)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25000, 35000, 45000, 60000, 80000, 100000).forEach { preset ->
                    val active = overallText == preset.toString()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) ActiveAccentSurface else SoftBentoCardBg)
                            .clickable {
                                hideKeyboardAndClearFocus()
                                overallText = preset.toString()
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = CurrencyAndDateFormatter.formatInr(preset.toDouble()),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) Color.White else InkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = overallText,
                onValueChange = { value ->
                    overallText = value.filter { ch -> ch.isDigit() }
                    if (value.contains('\n')) {
                        hideKeyboardAndClearFocus()
                    }
                },
                label = { Text("Overall Monthly Limit (₹)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { hideKeyboardAndClearFocus() },
                    onNext = { hideKeyboardAndClearFocus() },
                    onGo = { hideKeyboardAndClearFocus() },
                    onSend = { hideKeyboardAndClearFocus() },
                    onSearch = { hideKeyboardAndClearFocus() }
                ),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandSapphire,
                    unfocusedBorderColor = SubtleHairlineLight,
                    focusedContainerColor = SoftBentoCardBg,
                    unfocusedContainerColor = SoftBentoCardBg,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            focusedFieldKey = "overall_limit"
                        } else if (focusedFieldKey == "overall_limit") {
                            focusedFieldKey = null
                        }
                    }
                    .testTag("budget_overall_limit_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SubtleHairlineLight)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Category Sub-Limits",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = InkBlack
                )

                // Smart Auto-Allocate Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SoftBentoCardBg)
                        .clickable {
                            hideKeyboardAndClearFocus()
                            val base = overallText.toDoubleOrNull() ?: 45000.0
                            categoryInputs[BuiltInCategory.FOOD_DINING.displayName] = (base * 0.18).toInt().toString()
                            categoryInputs[BuiltInCategory.GROCERIES.displayName] = (base * 0.15).toInt().toString()
                            categoryInputs[BuiltInCategory.SHOPPING.displayName] = (base * 0.22).toInt().toString()
                            categoryInputs[BuiltInCategory.TRANSPORT_FUEL.displayName] = (base * 0.12).toInt().toString()
                            categoryInputs[BuiltInCategory.BILLS_UTILITIES.displayName] = (base * 0.15).toInt().toString()
                            categoryInputs[BuiltInCategory.SUBSCRIPTIONS.displayName] = (base * 0.05).toInt().toString()
                            categoryInputs[BuiltInCategory.HEALTH.displayName] = (base * 0.08).toInt().toString()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Auto-Split",
                        tint = BrandSapphire,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Smart Auto-Split",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = BrandSapphire
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            categoryInputs.keys.toList().forEach { catName ->
                val spentInCat = spendByCatMap[catName]?.amount ?: 0.0
                val limitVal = categoryInputs[catName]?.toDoubleOrNull() ?: 0.0
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    OutlinedTextField(
                        value = categoryInputs[catName].orEmpty(),
                        onValueChange = { value ->
                            categoryInputs[catName] = value.filter { ch -> ch.isDigit() }
                            if (value.contains('\n')) {
                                hideKeyboardAndClearFocus()
                            }
                        },
                        label = {
                            val spentHint = if (spentInCat > 0.0) {
                                "$catName (Spent: ${CurrencyAndDateFormatter.formatInr(spentInCat)})"
                            } else {
                                catName
                            }
                            Text(spentHint)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { hideKeyboardAndClearFocus() },
                            onNext = { hideKeyboardAndClearFocus() },
                            onGo = { hideKeyboardAndClearFocus() },
                            onSend = { hideKeyboardAndClearFocus() },
                            onSearch = { hideKeyboardAndClearFocus() }
                        ),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandSapphire,
                            unfocusedBorderColor = SubtleHairlineLight,
                            focusedContainerColor = SoftBentoCardBg,
                            unfocusedContainerColor = SoftBentoCardBg,
                            focusedTextColor = InkBlack,
                            unfocusedTextColor = InkBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    focusedFieldKey = catName
                                } else if (focusedFieldKey == catName) {
                                    focusedFieldKey = null
                                }
                            }
                    )
                    if (limitVal > 0.0 && spentInCat > 0.0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val frac = (spentInCat / limitVal).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (spentInCat > limitVal) ExpenseCrimson else BrandSapphire,
                            trackColor = SoftPillBg
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    hideKeyboardAndClearFocus()
                    val overall = overallText.toDoubleOrNull() ?: 45000.0
                    val catMap = categoryInputs.mapNotNull { (k, v) ->
                        val parsed = v.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) k to parsed else null
                    }.toMap()
                    onSaveBudget(overall, catMap)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveAccentSurface),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Save Monthly Budget",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
    }
}
