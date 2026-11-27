package com.glympse.data.local

import android.content.Context
import android.content.SharedPreferences
import com.glympse.domain.model.BuiltInCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class AppThemeMode(val label: String, val subtitle: String) {
    AUTO("Auto", "Follow Android system theme"),
    LIGHT("Light", "Crisp Alabaster sheet"),
    DARK("Dark", "Deep Obsidian slate")
}

enum class AppColorTheme(
    val label: String,
    val subtitle: String,
    val previewHeroHex: Long,
    val previewMidHex: Long,
    val previewAccentHex: Long
) {
    ROYAL_SAPPHIRE(
        label = "Royal Sapphire",
        subtitle = "Navy & Midnight",
        previewHeroHex = 0xFF071946,
        previewMidHex = 0xFF0F388A,
        previewAccentHex = 0xFF3B82F6
    ),
    EMERALD_JADE(
        label = "Emerald Jade",
        subtitle = "Pine & Mint",
        previewHeroHex = 0xFF022C22,
        previewMidHex = 0xFF059669,
        previewAccentHex = 0xFF34D399
    ),
    CRIMSON_RUBY(
        label = "Ruby Ember",
        subtitle = "Maroon & Rose",
        previewHeroHex = 0xFF4C0519,
        previewMidHex = 0xFFBE123C,
        previewAccentHex = 0xFFFB7185
    ),
    ROYAL_AMETHYST(
        label = "Royal Amethyst",
        subtitle = "Plum & Violet",
        previewHeroHex = 0xFF2E1065,
        previewMidHex = 0xFF6D28D9,
        previewAccentHex = 0xFFA78BFA
    ),
    OBSIDIAN_GOLD(
        label = "Obsidian Gold",
        subtitle = "Carbon & Amber",
        previewHeroHex = 0xFF18181B,
        previewMidHex = 0xFF453219,
        previewAccentHex = 0xFFFBBF24
    )
}

enum class BackgroundScanMode(val label: String, val shortTitle: String, val description: String) {
    REALTIME_NEW_SMS(
        label = "Option 1: On New SMS",
        shortTitle = "When New SMS Arrives",
        description = "Scans automatically when a new SMS arrives + when app is opened"
    ),
    TWICE_DAILY_10AM_10PM(
        label = "Option 2: 10 AM & 10 PM",
        shortTitle = "Twice a Day (10 AM & 10 PM)",
        description = "Scans automatically at 10:00 AM & 10:00 PM daily + when app is opened"
    )
}

@Serializable
data class CustomCategoryItem(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF3B82F6,
    val iconKey: String = "Receipt",
    val isSystemProtected: Boolean = false
)

data class AppPreferencesState(
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val colorTheme: AppColorTheme = AppColorTheme.ROYAL_SAPPHIRE,
    val ambientGlowAnimationEnabled: Boolean = true,
    val backgroundSmsScanEnabled: Boolean = true,
    val backgroundScanMode: BackgroundScanMode = BackgroundScanMode.REALTIME_NEW_SMS,
    val hasCompletedInitialFullScan: Boolean = false,
    val autoScanSmsOnLaunch: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val notifyBudgetAlerts: Boolean = true,
    val categories: List<CustomCategoryItem> = AppPreferencesManager.defaultCategoryItems()
)

/**
 * 100% Offline local SharedPreferences manager for:
 * - Theme Mode (Auto / Light / Dark)
 * - Background SMS Scanning (Enabled/Disabled + Option 1: Real-time on new SMS vs Option 2: Twice daily at 10 AM & 10 PM)
 * - First-time All-Messages Scan vs Subsequent 7-Day Scan tracking (`hasCompletedInitialFullScan`)
 * - Budget Alert Notifications
 * - User-editable Expense & Income Categories (Create, Read, Update, Delete, Reset)
 */
class AppPreferencesManager(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferencesFlow = MutableStateFlow(loadState())
    val preferencesFlow: StateFlow<AppPreferencesState> = _preferencesFlow.asStateFlow()

    val current: AppPreferencesState
        get() = _preferencesFlow.value

    private fun loadState(): AppPreferencesState {
        val savedThemeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.AUTO.name)
        val parsedThemeMode = AppThemeMode.entries.firstOrNull {
            it.name.equals(savedThemeName, ignoreCase = true)
        } ?: AppThemeMode.AUTO

        val savedScanModeName = prefs.getString(KEY_BACKGROUND_SCAN_MODE, BackgroundScanMode.REALTIME_NEW_SMS.name)
        val parsedScanMode = BackgroundScanMode.entries.firstOrNull {
            it.name.equals(savedScanModeName, ignoreCase = true)
        } ?: BackgroundScanMode.REALTIME_NEW_SMS

        val savedCategoriesJson = prefs.getString(KEY_CUSTOM_CATEGORIES_JSON, null)
        val parsedCategories = if (savedCategoriesJson.isNullOrBlank()) {
            defaultCategoryItems()
        } else {
            runCatching {
                val decoded = json.decodeFromString<List<CustomCategoryItem>>(savedCategoriesJson)
                ensureUncategorizedPresent(decoded)
            }.getOrElse { defaultCategoryItems() }
        }

        val savedColorThemeName = prefs.getString(KEY_COLOR_THEME, AppColorTheme.ROYAL_SAPPHIRE.name)
        val parsedColorTheme = AppColorTheme.entries.firstOrNull {
            it.name.equals(savedColorThemeName, ignoreCase = true)
        } ?: AppColorTheme.ROYAL_SAPPHIRE

        val notificationsOn = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        return AppPreferencesState(
            themeMode = parsedThemeMode,
            colorTheme = parsedColorTheme,
            ambientGlowAnimationEnabled = prefs.getBoolean(KEY_AMBIENT_GLOW_ANIMATION_ENABLED, true),
            backgroundSmsScanEnabled = prefs.getBoolean(KEY_BACKGROUND_SMS_SCAN_ENABLED, true),
            backgroundScanMode = parsedScanMode,
            hasCompletedInitialFullScan = prefs.getBoolean(KEY_HAS_COMPLETED_INITIAL_FULL_SCAN, false),
            autoScanSmsOnLaunch = true,
            notificationsEnabled = notificationsOn,
            notifyBudgetAlerts = notificationsOn && prefs.getBoolean(KEY_NOTIFY_BUDGET_ALERTS, true),
            categories = parsedCategories
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _preferencesFlow.value = loadState()
    }

    fun setColorTheme(theme: AppColorTheme) {
        prefs.edit().putString(KEY_COLOR_THEME, theme.name).apply()
        _preferencesFlow.value = loadState()
    }

    fun setAmbientGlowAnimationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMBIENT_GLOW_ANIMATION_ENABLED, enabled).apply()
        _preferencesFlow.value = loadState()
    }

    fun setBackgroundSmsScanEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BACKGROUND_SMS_SCAN_ENABLED, enabled).apply()
        _preferencesFlow.value = loadState()
    }

    fun setBackgroundScanMode(mode: BackgroundScanMode) {
        prefs.edit().putString(KEY_BACKGROUND_SCAN_MODE, mode.name).apply()
        _preferencesFlow.value = loadState()
    }

    fun markInitialFullScanCompleted() {
        prefs.edit().putBoolean(KEY_HAS_COMPLETED_INITIAL_FULL_SCAN, true).apply()
        _preferencesFlow.value = loadState()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled)
            .putBoolean(KEY_NOTIFY_BUDGET_ALERTS, enabled)
            .apply()
        _preferencesFlow.value = loadState()
    }

    fun setNotifyBudgetAlerts(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled)
            .putBoolean(KEY_NOTIFY_BUDGET_ALERTS, enabled)
            .apply()
        _preferencesFlow.value = loadState()
    }

    fun saveCategories(categories: List<CustomCategoryItem>) {
        val normalized = ensureUncategorizedPresent(categories)
        val encoded = json.encodeToString(normalized)
        prefs.edit().putString(KEY_CUSTOM_CATEGORIES_JSON, encoded).apply()
        _preferencesFlow.value = loadState()
    }

    private fun ensureUncategorizedPresent(items: List<CustomCategoryItem>): List<CustomCategoryItem> {
        val distinct = items.distinctBy { it.name.trim().lowercase() }
        val hasUncategorized = distinct.any {
            it.name.equals(BuiltInCategory.UNCATEGORIZED.displayName, ignoreCase = true)
        }
        return if (hasUncategorized) {
            distinct
        } else {
            distinct + CustomCategoryItem(
                id = BuiltInCategory.UNCATEGORIZED.name,
                name = BuiltInCategory.UNCATEGORIZED.displayName,
                colorHex = BuiltInCategory.UNCATEGORIZED.colorHex,
                iconKey = "Receipt",
                isSystemProtected = true
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "glympse_offline_prefs"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_COLOR_THEME = "app_color_theme_v1"
        private const val KEY_AMBIENT_GLOW_ANIMATION_ENABLED = "ambient_glow_animation_enabled"
        private const val KEY_BACKGROUND_SMS_SCAN_ENABLED = "background_sms_scan_enabled"
        private const val KEY_BACKGROUND_SCAN_MODE = "background_sms_scan_mode"
        private const val KEY_HAS_COMPLETED_INITIAL_FULL_SCAN = "has_completed_initial_full_scan_v2"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_NOTIFY_BUDGET_ALERTS = "notify_budget_alerts"
        private const val KEY_CUSTOM_CATEGORIES_JSON = "custom_categories_json_v1"

        fun defaultCategoryItems(): List<CustomCategoryItem> {
            return BuiltInCategory.entries.map { cat ->
                val iconKey = when (cat) {
                    BuiltInCategory.FOOD_DINING -> "Food"
                    BuiltInCategory.GROCERIES -> "Groceries"
                    BuiltInCategory.TRANSPORT_FUEL -> "Transport"
                    BuiltInCategory.SHOPPING -> "Shopping"
                    BuiltInCategory.BILLS_UTILITIES -> "Bills"
                    BuiltInCategory.SUBSCRIPTIONS -> "Subscriptions"
                    BuiltInCategory.INVESTMENTS -> "Investments"
                    BuiltInCategory.HEALTH -> "Health"
                    BuiltInCategory.TRANSFERS -> "Transfers"
                    BuiltInCategory.SALARY_INCOME -> "Salary"
                    BuiltInCategory.UNCATEGORIZED -> "Receipt"
                }
                CustomCategoryItem(
                    id = cat.name,
                    name = cat.displayName,
                    colorHex = cat.colorHex,
                    iconKey = iconKey,
                    isSystemProtected = cat == BuiltInCategory.UNCATEGORIZED ||
                        cat == BuiltInCategory.TRANSFERS
                )
            }
        }

        @Volatile
        private var INSTANCE: AppPreferencesManager? = null

        fun getInstance(context: Context): AppPreferencesManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferencesManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
