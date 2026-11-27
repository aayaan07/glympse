package com.glympse.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.glympse.R
import com.glympse.data.local.AppColorTheme
import com.glympse.data.local.AppPreferencesState
import com.glympse.data.local.AppThemeMode
import com.glympse.data.local.BackgroundScanMode
import com.glympse.data.local.CustomCategoryItem
import com.glympse.data.local.MerchantRuleEntity
import com.glympse.data.repository.BatchIngestSummary
import com.glympse.ui.components.AmbientGlowBackdrop
import com.glympse.ui.components.OfflineTrustBadge
import com.glympse.ui.components.OnboardingAndInboxSyncPanel
import com.glympse.ui.components.SapphireHeroStage
import com.glympse.ui.components.categoryIcon
import com.glympse.ui.theme.ActiveAccentSurface
import com.glympse.ui.theme.BrandSapphire
import com.glympse.ui.theme.ExpenseCrimson
import com.glympse.ui.theme.ExpenseRoseSoft
import com.glympse.ui.theme.FixedDarkInk
import com.glympse.ui.theme.GlassSubtitleBlue
import com.glympse.ui.theme.IncomeMint
import com.glympse.ui.theme.InkBlack
import com.glympse.ui.theme.InkSlate
import com.glympse.ui.theme.InterFontFamily
import com.glympse.ui.theme.SapphireDeepest
import com.glympse.ui.theme.SheetPureWhite
import com.glympse.ui.theme.SoftBentoCardBg
import com.glympse.ui.theme.SoftPillBg
import com.glympse.ui.theme.SubtleHairlineLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    merchantRules: List<MerchantRuleEntity>,
    selectedWindowDays: Int?,
    isScanning: Boolean,
    scanSummary: BatchIngestSummary?,
    appPreferences: AppPreferencesState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectColorTheme: (AppColorTheme) -> Unit = {},
    onToggleAmbientGlowAnimation: (Boolean) -> Unit = {},
    onToggleBackgroundSmsScan: (Boolean) -> Unit,
    onSelectBackgroundScanMode: (BackgroundScanMode) -> Unit,
    onToggleMasterNotifications: (Boolean) -> Unit,
    onSendSampleNotification: () -> Unit,
    onSelectWindowDays: (Int?) -> Unit,
    onScanRealInbox: () -> Unit,
    onLoadSampleBatch: () -> Unit,
    onRemoveSampleBatch: () -> Unit = {},
    onDeleteMerchantRule: (String) -> Unit,
    onAddCategory: (name: String, colorHex: Long, iconKey: String) -> Unit = { _, _, _ -> },
    onUpdateCategory: (categoryId: String, newName: String, newColorHex: Long, newIconKey: String) -> Unit = { _, _, _, _ -> },
    onDeleteCategory: (categoryId: String) -> Unit = {},
    onResetCategories: () -> Unit = {},
    onExportJsonRequest: ((String) -> Unit) -> Unit,
    onExportCsvRequest: ((String) -> Unit) -> Unit,
    onImportJsonContent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategoryItem by remember { mutableStateOf<CustomCategoryItem?>(null) }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportJsonRequest { jsonContent ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonContent.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsvRequest { csvContent ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csvContent.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!raw.isNullOrBlank()) {
                    onImportJsonContent(raw)
                }
            }
        }
    }

    AmbientGlowBackdrop(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 114.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        // Upper Sapphire Header Stage
        item(key = "settings_hero", contentType = "hero") {
            SapphireHeroStage {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OfflineTrustBadge(onDarkBackground = true)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Themes, categories, backups & SMS preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassSubtitleBlue
                    )
                }
            }
        }

        // 0. Appearance & Theme Mode Selector (Auto / Light / Dark)
        item(key = "settings_appearance", contentType = "appearance") {
            val systemDark = isSystemInDarkTheme()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
                    .testTag("theme_mode_card")
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Appearance & Theme",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkBlack
                            )
                            Text(
                                text = when (appPreferences.themeMode) {
                                    AppThemeMode.AUTO -> "Auto • Following Android system (${if (systemDark) "Dark" else "Light"} active)"
                                    AppThemeMode.LIGHT -> "Light Mode • Crisp Alabaster sheet"
                                    AppThemeMode.DARK -> "Dark Mode • Deep Obsidian slate"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = appPreferences.themeMode == mode
                            val icon = when (mode) {
                                AppThemeMode.AUTO -> Icons.Default.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) ActiveAccentSurface else SheetPureWhite)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ActiveAccentSurface else SubtleHairlineLight,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectThemeMode(mode) }
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                                    .testTag("theme_mode_${mode.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.label,
                                    tint = if (selected) Color.White else InkBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) Color.White else InkBlack,
                                    maxLines = 1
                                )
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.AUTO -> "System"
                                        AppThemeMode.LIGHT -> "Alabaster"
                                        AppThemeMode.DARK -> "Obsidian"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White.copy(alpha = 0.80f) else InkSlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = SubtleHairlineLight)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Color Theme",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )
                    Text(
                        text = "Active • ${appPreferences.colorTheme.label} (${appPreferences.colorTheme.subtitle})",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppColorTheme.entries.forEach { colorTheme ->
                            val isThemeSelected = appPreferences.colorTheme == colorTheme
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isThemeSelected) ActiveAccentSurface else SheetPureWhite)
                                    .border(
                                        width = if (isThemeSelected) 1.5.dp else 1.dp,
                                        color = if (isThemeSelected) ActiveAccentSurface else SubtleHairlineLight,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectColorTheme(colorTheme) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("color_theme_${colorTheme.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color(colorTheme.previewHeroHex),
                                                    Color(colorTheme.previewMidHex),
                                                    Color(colorTheme.previewAccentHex)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = Color.White.copy(alpha = if (isThemeSelected) 0.85f else 0.45f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isThemeSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected ${colorTheme.label}",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Text(
                                        text = colorTheme.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isThemeSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isThemeSelected) Color.White else InkBlack,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = colorTheme.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isThemeSelected) Color.White.copy(alpha = 0.82f) else InkSlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = SubtleHairlineLight)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onToggleAmbientGlowAnimation(!appPreferences.ambientGlowAnimationEnabled)
                            }
                            .testTag("ambient_glow_animation_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Animate Background Glows",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkBlack
                            )
                            Text(
                                text = if (appPreferences.ambientGlowAnimationEnabled) {
                                    "Subtle background glows drift slowly & smoothly"
                                } else {
                                    "Static mode • Soft background glows stay in place"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSlate
                            )
                        }
                        Switch(
                            checked = appPreferences.ambientGlowAnimationEnabled,
                            onCheckedChange = onToggleAmbientGlowAnimation,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BrandSapphire,
                                uncheckedThumbColor = InkSlate,
                                uncheckedTrackColor = SoftPillBg
                            ),
                            modifier = Modifier.testTag("ambient_glow_animation_switch")
                        )
                    }
            }
        }

        // 1. Historical Inbox Scanner & Background SMS Scan Panel
        item(key = "settings_sms_sync", contentType = "sms_sync") {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                OnboardingAndInboxSyncPanel(
                    selectedWindowDays = selectedWindowDays,
                    isScanning = isScanning,
                    scanSummary = scanSummary,
                    onSelectWindowDays = onSelectWindowDays,
                    onScanRealInbox = onScanRealInbox,
                    backgroundSmsScanEnabled = appPreferences.backgroundSmsScanEnabled,
                    backgroundScanMode = appPreferences.backgroundScanMode,
                    hasCompletedInitialFullScan = appPreferences.hasCompletedInitialFullScan,
                    onToggleBackgroundSmsScan = onToggleBackgroundSmsScan,
                    onSelectBackgroundScanMode = onSelectBackgroundScanMode
                )
            }
        }

        // 2. Expense & Income Categories Manager (Full CRUD: Create, Read, Update, Delete & Reset)
        item(key = "settings_categories", contentType = "categories") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
                    .testTag("manage_categories_card")
            ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Categories (${appPreferences.categories.size})",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Create, rename, recolor, or remove categories synced across Analytics, Ledger filters & Budgets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSlate
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(ActiveAccentSurface)
                                    .clickable { showAddCategoryDialog = true }
                                    .testTag("add_category_button"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = "Add Category",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Category",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(SheetPureWhite)
                                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(22.dp))
                                    .clickable(onClick = onResetCategories)
                                    .testTag("reset_categories_button"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = "Restore Default Categories",
                                    tint = InkBlack,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Restore",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        appPreferences.categories.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SheetPureWhite)
                                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(cat.colorHex).copy(alpha = 0.16f))
                                            .border(1.dp, Color(cat.colorHex).copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(cat.name, iconKey = cat.iconKey),
                                            contentDescription = cat.name,
                                            tint = Color(cat.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = InkBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (cat.isSystemProtected) {
                                                "Default category • Customizable"
                                            } else {
                                                "Used in Analytics, Filters & Budgets"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSlate,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { editingCategoryItem = cat },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("edit_category_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit ${cat.name}",
                                            tint = BrandSapphire,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (!cat.isSystemProtected) {
                                        IconButton(
                                            onClick = { onDeleteCategory(cat.id) },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("delete_category_${cat.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete ${cat.name}",
                                                tint = ExpenseCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }

        // 3. Budget Alerts Notification Card
        item(key = "settings_budget_alerts", contentType = "budget_alerts") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Budget Alerts",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkBlack
                            )
                            Text(
                                text = "100% On-device alerts when your monthly or category spend reaches 80% and 100% of your budget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSlate
                            )
                        }
                        Switch(
                            checked = appPreferences.notificationsEnabled,
                            onCheckedChange = onToggleMasterNotifications,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BrandSapphire,
                                uncheckedThumbColor = InkSlate,
                                uncheckedTrackColor = SoftPillBg
                            ),
                            modifier = Modifier.testTag("master_notifications_switch")
                        )
                    }
            }
        }

        // 4. Zero-Permission SAF Backup & Restore
        item(key = "settings_backup_export", contentType = "backup_export") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                    Text(
                        text = "Backup & Export",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )
                    Text(
                        text = "Export your ledger or restore from a saved backup file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSlate
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(ActiveAccentSurface)
                                .clickable {
                                    createJsonLauncher.launch("glympse_backup_${System.currentTimeMillis()}.json")
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export JSON",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export JSON",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(SheetPureWhite)
                                .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                                .clickable {
                                    createCsvLauncher.launch("glympse_transactions_${System.currentTimeMillis()}.csv")
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export CSV",
                                tint = InkBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export CSV",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBlack
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SheetPureWhite)
                            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                            .clickable {
                                openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = "Restore JSON",
                            tint = BrandSapphire,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore from JSON Backup",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkBlack
                        )
                    }
            }
        }

        // 5. Saved Merchant Categorization Rules
        item(key = "settings_merchant_rules", contentType = "merchant_rules") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                    Text(
                        text = "Merchant Memory Rules (${merchantRules.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (merchantRules.isEmpty()) {
                        Text(
                            text = "No custom rules saved yet. Edit any transaction's category to save a rule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSlate
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            merchantRules.forEach { rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SheetPureWhite)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.merchantPattern,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkBlack
                                        )
                                        Text(
                                            text = "→ ${rule.categoryName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IncomeMint
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteMerchantRule(rule.merchantPattern) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Rule",
                                            tint = ExpenseCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
            }
        }

        // 5.5 Advanced Settings (ONLY the 3 sample/alert test buttons)
        item(key = "settings_advanced", contentType = "advanced") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SoftBentoCardBg)
                    .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                    .padding(18.dp)
                    .testTag("advanced_settings_card")
            ) {
                    Text(
                        text = "Advanced Settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SheetPureWhite)
                            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                            .clickable(enabled = !isScanning, onClick = onLoadSampleBatch)
                            .testTag("load_sample_sms_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "18 Sample SMS",
                            tint = BrandSapphire,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "18 Sample SMS",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = InkBlack
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(ExpenseRoseSoft)
                            .border(1.dp, ExpenseCrimson.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .clickable(enabled = !isScanning, onClick = onRemoveSampleBatch)
                            .testTag("remove_sample_sms_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove 18 Sample SMS",
                            tint = ExpenseCrimson,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Remove 18 Sample SMS",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = ExpenseCrimson
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SheetPureWhite)
                            .border(1.dp, SubtleHairlineLight, RoundedCornerShape(24.dp))
                            .clickable(onClick = onSendSampleNotification)
                            .testTag("send_sample_budget_alert_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Send Sample Budget Alert",
                            tint = BrandSapphire,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Send Sample Budget Alert",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = InkBlack
                        )
                    }
            }
        }

        // 6. About Glympse, Website, GitHub, App Version & "Made by @aayaan_07"
        item(key = "settings_about", contentType = "about") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BrandSapphire, SapphireDeepest)
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_glympse_logo),
                            contentDescription = "Glympse",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Glympse",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )

                                // App Version Pill aligned strictly with the short "Glympse" title
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("app_version_badge")
                                ) {
                                    Text(
                                        text = "v1.0.0",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = "Private On-Device SMS Expense Tracker",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassSubtitleBlue,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Website & GitHub Redirect Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Website Button
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White)
                                .clickable { openExternalUrl("https://glympse.pages.dev/") }
                                .testTag("website_redirect_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Website",
                                tint = FixedDarkInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Website",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = FixedDarkInk
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        // GitHub Button
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                                .clickable { openExternalUrl("https://github.com/aayaan07/glympse") }
                                .testTag("github_redirect_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "GitHub",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "GitHub",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = GlassSubtitleBlue,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Clickable "Made by @aayaan_07" redirecting to X/Twitter

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                            .clickable { openExternalUrl("https://x.com/aayaan_07") }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("made_by_aayaan_button")
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontWeight = FontWeight.Medium
                                    )
                                ) {
                                    append("Made by ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline
                                    )
                                ) {
                                    append("@aayaan_07")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
                        )
                    }
            }
        }
    }
    }

    if (showAddCategoryDialog) {
        CategoryCrudDialog(
            initialCategory = null,
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name, colorHex, iconKey ->
                onAddCategory(name, colorHex, iconKey)
                showAddCategoryDialog = false
            }
        )
    }

    editingCategoryItem?.let { targetCat ->
        CategoryCrudDialog(
            initialCategory = targetCat,
            onDismiss = { editingCategoryItem = null },
            onConfirm = { newName, newColorHex, newIconKey ->
                onUpdateCategory(targetCat.id, newName, newColorHex, newIconKey)
                editingCategoryItem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryCrudDialog(
    initialCategory: CustomCategoryItem?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: Long, iconKey: String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val hideKeyboard = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    val colorOptions = remember {
        listOf(
            0xFFF43F5E, // Rose
            0xFF10B981, // Emerald
            0xFFF59E0B, // Amber
            0xFF8B5CF6, // Violet
            0xFF06B6D4, // Cyan
            0xFFEC4899, // Pink
            0xFF3B82F6, // Royal Blue
            0xFFEF4444, // Red
            0xFF14B8A6, // Teal
            0xFF6366F1  // Indigo
        )
    }

    val iconOptions = remember {
        listOf(
            "Food",
            "Groceries",
            "Transport",
            "Shopping",
            "Bills",
            "Subscriptions",
            "Investments",
            "Health",
            "Transfers",
            "Salary",
            "Receipt"
        )
    }

    var nameText by remember(initialCategory) { mutableStateOf(initialCategory?.name.orEmpty()) }
    var selectedColorHex by remember(initialCategory) {
        mutableLongStateOf(initialCategory?.colorHex ?: colorOptions.first())
    }
    var selectedIconKey by remember(initialCategory) {
        mutableStateOf(initialCategory?.iconKey ?: "Shopping")
    }

    Dialog(onDismissRequest = {
        hideKeyboard()
        onDismiss()
    }) {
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
                    text = if (initialCategory == null) "New Category" else "Edit Category",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkBlack
                )
                Text(
                    text = if (initialCategory == null) {
                        "Create a custom category synced across Analytics, Filters & Budgets"
                    } else {
                        "Renaming automatically updates existing transactions & merchant rules"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSlate
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = nameText,
                    onValueChange = { value ->
                        if (value.contains('\n')) {
                            nameText = value.replace("\n", "")
                            hideKeyboard()
                        } else {
                            nameText = value
                        }
                    },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Travel & Flights, Pets, Education") },
                    enabled = initialCategory?.isSystemProtected != true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { hideKeyboard() },
                        onGo = { hideKeyboard() },
                        onNext = { hideKeyboard() }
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
                        .testTag("category_name_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colorOptions.forEach { hex ->
                        val isSelected = selectedColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) InkBlack else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    hideKeyboard()
                                    selectedColorHex = hex
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected Color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Category Icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    iconOptions.forEach { key ->
                        val isSelected = selectedIconKey.equals(key, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) ActiveAccentSurface else SoftBentoCardBg)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) ActiveAccentSurface else SubtleHairlineLight,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    hideKeyboard()
                                    selectedIconKey = key
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(key, iconKey = key),
                                contentDescription = key,
                                tint = if (isSelected) Color.White else InkBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            hideKeyboard()
                            onDismiss()
                        }
                    ) {
                        Text("Cancel", color = InkSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            hideKeyboard()
                            val trimmed = nameText.trim()
                            if (trimmed.isNotEmpty()) {
                                onConfirm(trimmed, selectedColorHex, selectedIconKey)
                            }
                        },
                        enabled = nameText.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ActiveAccentSurface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("save_category_dialog_button")
                    ) {
                        Text(
                            text = if (initialCategory == null) "Create" else "Save",
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
