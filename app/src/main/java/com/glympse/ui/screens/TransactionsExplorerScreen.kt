package com.glympse.ui.screens

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glympse.data.local.AccountEntity
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.CustomCategoryItem
import com.glympse.data.local.TransactionEntity
import com.glympse.domain.model.PaymentChannel
import com.glympse.domain.model.TransactionType
import com.glympse.ui.components.AmbientGlowBackdrop
import com.glympse.ui.components.SapphireHeroStage
import com.glympse.ui.components.SplitDecimalAmountText
import com.glympse.ui.components.TransactionRowItem
import com.glympse.ui.theme.ActiveAccentSurface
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
import com.glympse.ui.util.CurrencyAndDateFormatter
import com.glympse.ui.viewmodel.HomePeriodMode
import com.glympse.ui.viewmodel.TransactionFilterState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsExplorerScreen(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    rawSearchInput: String,
    filterState: TransactionFilterState,
    periodDisplayLabel: String,
    selectedYearMonthLabel: String,
    currentPeriodMode: HomePeriodMode,
    onShiftMonth: (Long) -> Unit,
    onOpenTimePeriodPicker: () -> Unit,
    onTempPeriodFilterChange: (HomePeriodMode?) -> Unit,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onChannelFilterChange: (PaymentChannel?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onAccountFilterChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    categories: List<CustomCategoryItem> = AppPreferencesManager.defaultCategoryItems(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    var isSearchFocused by remember { mutableStateOf(false) }

    val hideKeyboardAndClearFocus = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
        isSearchFocused = false
    }

    DisposableEffect(Unit) {
        onDispose { hideKeyboardAndClearFocus() }
    }

    // Intercept Back press when the software keyboard is open or the search input is focused
    BackHandler(enabled = isImeVisible || isSearchFocused) {
        hideKeyboardAndClearFocus()
    }

    val activePeriodChip = filterState.tempPeriodOverride ?: currentPeriodMode

    val hasActiveFilters = rawSearchInput.isNotBlank() ||
        filterState.tempPeriodOverride != null ||
        filterState.selectedType != null ||
        filterState.selectedChannel != null ||
        filterState.selectedCategory != null ||
        filterState.selectedAccountKey != null

    val filteredDebitTotal = remember(transactions) {
        transactions
            .filter { it.type == TransactionType.DEBIT }
            .sumOf { it.amount }
    }

    val effectiveHeaderPeriodLabel = when (val temp = filterState.tempPeriodOverride) {
        null -> periodDisplayLabel
        HomePeriodMode.SPECIFIC_MONTH -> "$selectedYearMonthLabel (Filter)"
        else -> "${temp.shortLabel} (Filter)"
    }

    AmbientGlowBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    hideKeyboardAndClearFocus()
                }
                .navigationBarsPadding()
        ) {
        // Upper Sapphire Stage with Synced Time Period Selector, Filtered Total & Search Bar
        SapphireHeroStage {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ledger & Raw SMS",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    if (hasActiveFilters) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GlassWhiteFill)
                                .clickable(onClick = onClearFilters)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("reset_filters_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterAltOff,
                                contentDescription = "Reset",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset (${transactions.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    } else {
                        Text(
                            text = "${transactions.size} entries",
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassSubtitleBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Time Period Selector Pill (Synced globally with Home & Analytics!)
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
                            .testTag("ledger_period_selector_button"),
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
                            text = effectiveHeaderPeriodLabel,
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

                Spacer(modifier = Modifier.height(10.dp))

                SplitDecimalAmountText(
                    amount = filteredDebitTotal,
                    wholeFontSize = 34.sp,
                    decimalFontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    wholeColor = Color.White,
                    decimalColor = GlassDecimalBlue
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Frosted Glass Search Input
                OutlinedTextField(
                    value = rawSearchInput,
                    onValueChange = { newValue ->
                        if (newValue.contains('\n')) {
                            onSearchChange(newValue.replace("\n", ""))
                            hideKeyboardAndClearFocus()
                        } else {
                            onSearchChange(newValue)
                        }
                    },
                    placeholder = {
                        Text(
                            text = "Search merchant, VPA, UTR, or SMS…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GlassSubtitleBlue
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White
                        )
                    },
                    trailingIcon = {
                        if (rawSearchInput.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    hideKeyboardAndClearFocus()
                                    onSearchChange("")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { hideKeyboardAndClearFocus() },
                        onDone = { hideKeyboardAndClearFocus() },
                        onNext = { hideKeyboardAndClearFocus() },
                        onGo = { hideKeyboardAndClearFocus() },
                        onSend = { hideKeyboardAndClearFocus() }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White.copy(alpha = 0.65f),
                        unfocusedBorderColor = GlassWhiteBorder,
                        focusedContainerColor = GlassWhiteFill,
                        unfocusedContainerColor = GlassWhiteFill,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            isSearchFocused = state.isFocused
                        }
                        .testTag("explorer_search_bar")
                )
            }
        }

        // Lower Sheet Filter Pills & Grouped Feed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            // Pill Row 1: Temporary Time Period Filter Chips + Transaction Types + Accounts
            // (Fixed: SPECIFIC_MONTH always displays `selectedYearMonthLabel` so there are NEVER two "All Time" pills,
            // and tapping any period pill here sets a temporary Ledger filter without overwriting the global period!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomePeriodMode.entries.forEach { mode ->
                    val pillLabel = if (mode == HomePeriodMode.SPECIFIC_MONTH) {
                        selectedYearMonthLabel
                    } else {
                        mode.shortLabel
                    }
                    CleanFilterPill(
                        label = pillLabel,
                        selected = activePeriodChip == mode,
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onTempPeriodFilterChange(mode)
                        }
                    )
                }

                TransactionType.entries.forEach { t ->
                    CleanFilterPill(
                        label = t.label,
                        selected = filterState.selectedType == t,
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onTypeFilterChange(t)
                        }
                    )
                }

                accounts.forEach { acc ->
                    val key = if (acc.accountLast4 != "CASH") {
                        "${acc.bankName} ••${acc.accountLast4}"
                    } else {
                        acc.bankName
                    }
                    CleanFilterPill(
                        label = key,
                        selected = filterState.selectedAccountKey.equals(key, ignoreCase = true),
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onAccountFilterChange(key)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pill Row 2: Channels + Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentChannel.entries.forEach { ch ->
                    CleanFilterPill(
                        label = ch.shortBadge,
                        selected = filterState.selectedChannel == ch,
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onChannelFilterChange(ch)
                        }
                    )
                }

                categories.forEach { cat ->
                    CleanFilterPill(
                        label = cat.name,
                        selected = filterState.selectedCategory.equals(cat.name, ignoreCase = true),
                        onClick = {
                            hideKeyboardAndClearFocus()
                            onCategoryFilterChange(cat.name)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SoftBentoCardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = "Empty",
                                tint = InkSlate,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No matching transactions",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBlack
                        )
                        Text(
                            text = "Try adjusting your filters or scan your SMS inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSlate
                        )
                    }
                }
            } else {
                val groupedEntries = remember(transactions) {
                    transactions
                        .sortedByDescending { it.timestamp }
                        .groupBy { CurrencyAndDateFormatter.toLocalDate(it.timestamp) }
                        .entries
                        .map { (localDate, dayList) ->
                            Triple(
                                localDate,
                                CurrencyAndDateFormatter.formatDateGroupHeader(dayList.first().timestamp),
                                dayList
                            )
                        }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    groupedEntries.forEach { (localDate, dateHeader, dayList) ->
                        item(key = "exp_header_${localDate}", contentType = "header") {
                            Text(
                                text = dateHeader,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = InkSlate,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 6.dp)
                            )
                        }
                        items(dayList, key = { "exp_${it.id}" }, contentType = { "transaction" }) { txn ->
                            TransactionRowItem(
                                transaction = txn,
                                onClick = {
                                    hideKeyboardAndClearFocus()
                                    onTransactionClick(txn)
                                }
                            )
                        }
                    }
                    item(key = "exp_bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(110.dp))
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun CleanFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ActiveAccentSurface else SoftPillBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else InkBlack
        )
    }
}
