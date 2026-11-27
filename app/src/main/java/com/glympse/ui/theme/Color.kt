package com.glympse.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.glympse.data.local.AppColorTheme

// ============================================================================
// MULTI-THEME & LUXURY LIGHT / DARK DESIGN SYSTEM
// ============================================================================

@Immutable
data class GlympsePaletteTokens(
    val heroDeepest: Color,
    val heroNavy: Color,
    val heroRoyal: Color,
    val heroHighlight: Color,
    val glassSubtitle: Color,
    val glassDecimal: Color,
    val activeAccentSurface: Color,
    val sheetPorcelainBg: Color,
    val sheetSurface: Color,
    val softCardBg: Color,
    val softPillBg: Color,
    val subtleHairline: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMutedDecimal: Color,
    val brandAccent: Color,
    val brandAccentSoft: Color,
    val dockSurfaceBg: Color,
    val dockBorder: Color
)

/**
 * Reactive Compose-tracked state that drives dynamic color tokens across all screens,
 * bottom sheets, cards, charts, and floating dock when switching between:
 * - Modes: Auto / Light / Dark
 * - 5 Curated Color Themes: Royal Sapphire (improved dark mode), Emerald Jade, Ruby Ember, Royal Amethyst, Obsidian Gold
 */
object GlympseThemeState {
    var isDarkMode by mutableStateOf(false)
    var colorTheme by mutableStateOf(AppColorTheme.ROYAL_SAPPHIRE)
    var animateAmbientGlows by mutableStateOf(true)

    val palette: GlympsePaletteTokens
        get() = paletteFor(colorTheme, isDarkMode)
}

private fun paletteFor(theme: AppColorTheme, dark: Boolean): GlympsePaletteTokens = when (theme) {
    AppColorTheme.ROYAL_SAPPHIRE -> if (dark) {
        // Deep Midnight Dark Mode: true dark OLED canvas with crisp elevated cards, pills & high-contrast typography
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF030612),
            heroNavy = Color(0xFF08163B),
            heroRoyal = Color(0xFF102E75),
            heroHighlight = Color(0xFF2563EB),
            glassSubtitle = Color(0xFFBBD2FF),
            glassDecimal = Color(0xFF8AB0F7),
            activeAccentSurface = Color(0xFF2563EB),
            sheetPorcelainBg = Color(0xFF05070E),
            sheetSurface = Color(0xFF080B13),
            softCardBg = Color(0xFF141B2B),
            softPillBg = Color(0xFF1E273D),
            subtleHairline = Color(0xFF2B3854),
            inkPrimary = Color(0xFFF3F6FA),
            inkSecondary = Color(0xFFA8B6CC),
            inkMutedDecimal = Color(0xFF8191AB),
            brandAccent = Color(0xFF6FA8FF),
            brandAccentSoft = Color(0xFF183163).copy(alpha = 0.75f),
            dockSurfaceBg = Color(0xFF121827),
            dockBorder = Color(0xFF2E3C5C)
        )
    } else {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF03081C),
            heroNavy = Color(0xFF071946),
            heroRoyal = Color(0xFF0F388A),
            heroHighlight = Color(0xFF1F58C2),
            glassSubtitle = Color(0xFFA5C0F2),
            glassDecimal = Color(0xFF7B9CD9),
            activeAccentSurface = Color(0xFF0B111E),
            sheetPorcelainBg = Color(0xFFF6F7FA),
            sheetSurface = Color(0xFFFFFFFF),
            softCardBg = Color(0xFFF1F3F8),
            softPillBg = Color(0xFFECEFF4),
            subtleHairline = Color(0xFFE4E8F0),
            inkPrimary = Color(0xFF0B111E),
            inkSecondary = Color(0xFF64748B),
            inkMutedDecimal = Color(0xFF94A3B8),
            brandAccent = Color(0xFF1548A8),
            brandAccentSoft = Color(0xFFDBEAFE),
            dockSurfaceBg = Color(0xFFFAFBFD),
            dockBorder = Color(0xFFD0D8E8)
        )
    }

    AppColorTheme.EMERALD_JADE -> if (dark) {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF03120C),
            heroNavy = Color(0xFF073122),
            heroRoyal = Color(0xFF09593F),
            heroHighlight = Color(0xFF10B981),
            glassSubtitle = Color(0xFFB3F2D7),
            glassDecimal = Color(0xFF79E6BA),
            activeAccentSurface = Color(0xFF059669),
            sheetPorcelainBg = Color(0xFF050907),
            sheetSurface = Color(0xFF070D0A),
            softCardBg = Color(0xFF121E19),
            softPillBg = Color(0xFF1B2B24),
            subtleHairline = Color(0xFF273D33),
            inkPrimary = Color(0xFFF2F7F5),
            inkSecondary = Color(0xFFA6BFB4),
            inkMutedDecimal = Color(0xFF7D9C8E),
            brandAccent = Color(0xFF4ADE80),
            brandAccentSoft = Color(0xFF0B4A35).copy(alpha = 0.75f),
            dockSurfaceBg = Color(0xFF101B16),
            dockBorder = Color(0xFF284237)
        )
    } else {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF021911),
            heroNavy = Color(0xFF06402E),
            heroRoyal = Color(0xFF047857),
            heroHighlight = Color(0xFF10B981),
            glassSubtitle = Color(0xFFA7F3D0),
            glassDecimal = Color(0xFF6EE7B7),
            activeAccentSurface = Color(0xFF052E22),
            sheetPorcelainBg = Color(0xFFF4F8F6),
            sheetSurface = Color(0xFFFFFFFF),
            softCardBg = Color(0xFFEEF6F2),
            softPillBg = Color(0xFFE4EFEA),
            subtleHairline = Color(0xFFD5E5DD),
            inkPrimary = Color(0xFF062118),
            inkSecondary = Color(0xFF527266),
            inkMutedDecimal = Color(0xFF85A397),
            brandAccent = Color(0xFF047857),
            brandAccentSoft = Color(0xFFD1FAE5),
            dockSurfaceBg = Color(0xFFF8FCFA),
            dockBorder = Color(0xFFC4DDD0)
        )
    }

    AppColorTheme.CRIMSON_RUBY -> if (dark) {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF140409),
            heroNavy = Color(0xFF420C1D),
            heroRoyal = Color(0xFF821538),
            heroHighlight = Color(0xFFE11D48),
            glassSubtitle = Color(0xFFFFD1D9),
            glassDecimal = Color(0xFFFDA4AF),
            activeAccentSurface = Color(0xFFE11D48),
            sheetPorcelainBg = Color(0xFF090507),
            sheetSurface = Color(0xFF0E080A),
            softCardBg = Color(0xFF1D1317),
            softPillBg = Color(0xFF291B21),
            subtleHairline = Color(0xFF3D2831),
            inkPrimary = Color(0xFFFAF4F6),
            inkSecondary = Color(0xFFC4ABB4),
            inkMutedDecimal = Color(0xFF9B808A),
            brandAccent = Color(0xFFFB7185),
            brandAccentSoft = Color(0xFF751030).copy(alpha = 0.68f),
            dockSurfaceBg = Color(0xFF191014),
            dockBorder = Color(0xFF422933)
        )
    } else {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF1D040D),
            heroNavy = Color(0xFF5E0D26),
            heroRoyal = Color(0xFF9F1239),
            heroHighlight = Color(0xFFE11D48),
            glassSubtitle = Color(0xFFFECDD3),
            glassDecimal = Color(0xFFFDA4AF),
            activeAccentSurface = Color(0xFF2B0813),
            sheetPorcelainBg = Color(0xFFFAF5F6),
            sheetSurface = Color(0xFFFFFFFF),
            softCardBg = Color(0xFFF9EFF2),
            softPillBg = Color(0xFFF3E4E8),
            subtleHairline = Color(0xFFEAD4DA),
            inkPrimary = Color(0xFF240811),
            inkSecondary = Color(0xFF7B5762),
            inkMutedDecimal = Color(0xFFA98691),
            brandAccent = Color(0xFFBE123C),
            brandAccentSoft = Color(0xFFFFE4E6),
            dockSurfaceBg = Color(0xFFFDF9FA),
            dockBorder = Color(0xFFE2C4CC)
        )
    }

    AppColorTheme.ROYAL_AMETHYST -> if (dark) {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF0C041C),
            heroNavy = Color(0xFF2A0C57),
            heroRoyal = Color(0xFF4D1F99),
            heroHighlight = Color(0xFF8B5CF6),
            glassSubtitle = Color(0xFFE2DBFF),
            glassDecimal = Color(0xFFC4B5FD),
            activeAccentSurface = Color(0xFF7C3AED),
            sheetPorcelainBg = Color(0xFF07050D),
            sheetSurface = Color(0xFF0B0814),
            softCardBg = Color(0xFF181326),
            softPillBg = Color(0xFF231C38),
            subtleHairline = Color(0xFF352B52),
            inkPrimary = Color(0xFFF6F4FC),
            inkSecondary = Color(0xFFB4ABD1),
            inkMutedDecimal = Color(0xFF8E83AD),
            brandAccent = Color(0xFFA78BFA),
            brandAccentSoft = Color(0xFF431A85).copy(alpha = 0.72f),
            dockSurfaceBg = Color(0xFF151122),
            dockBorder = Color(0xFF392E59)
        )
    } else {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF12052C),
            heroNavy = Color(0xFF3B0764),
            heroRoyal = Color(0xFF5B21B6),
            heroHighlight = Color(0xFF8B5CF6),
            glassSubtitle = Color(0xFFDDD6FE),
            glassDecimal = Color(0xFFC4B5FD),
            activeAccentSurface = Color(0xFF1A0933),
            sheetPorcelainBg = Color(0xFFF7F5FB),
            sheetSurface = Color(0xFFFFFFFF),
            softCardBg = Color(0xFFF3EFFB),
            softPillBg = Color(0xFFEAE3F7),
            subtleHairline = Color(0xFFDFD5F2),
            inkPrimary = Color(0xFF180933),
            inkSecondary = Color(0xFF6B5D87),
            inkMutedDecimal = Color(0xFF9C8FB8),
            brandAccent = Color(0xFF6D28D9),
            brandAccentSoft = Color(0xFFEDE9FE),
            dockSurfaceBg = Color(0xFFFAF9FD),
            dockBorder = Color(0xFFD2C6EB)
        )
    }

    AppColorTheme.OBSIDIAN_GOLD -> if (dark) {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF060607),
            heroNavy = Color(0xFF1A150F),
            heroRoyal = Color(0xFF382914),
            heroHighlight = Color(0xFFD97706),
            glassSubtitle = Color(0xFFFDE68A),
            glassDecimal = Color(0xFFFCD34D),
            activeAccentSurface = Color(0xFFD97706),
            sheetPorcelainBg = Color(0xFF060607),
            sheetSurface = Color(0xFF0A0A0B),
            softCardBg = Color(0xFF181613),
            softPillBg = Color(0xFF24211C),
            subtleHairline = Color(0xFF38332B),
            inkPrimary = Color(0xFFF9F7F2),
            inkSecondary = Color(0xFFC2B9AA),
            inkMutedDecimal = Color(0xFF988E7F),
            brandAccent = Color(0xFFFBBF24),
            brandAccentSoft = Color(0xFF6E300D).copy(alpha = 0.68f),
            dockSurfaceBg = Color(0xFF161512),
            dockBorder = Color(0xFF3B362D)
        )
    } else {
        GlympsePaletteTokens(
            heroDeepest = Color(0xFF09090B),
            heroNavy = Color(0xFF1F1A14),
            heroRoyal = Color(0xFF453219),
            heroHighlight = Color(0xFFD97706),
            glassSubtitle = Color(0xFFFDE68A),
            glassDecimal = Color(0xFFFCD34D),
            activeAccentSurface = Color(0xFF18181B),
            sheetPorcelainBg = Color(0xFFF8F7F4),
            sheetSurface = Color(0xFFFFFFFF),
            softCardBg = Color(0xFFF5F3ED),
            softPillBg = Color(0xFFECE8DF),
            subtleHairline = Color(0xFFE2DDD1),
            inkPrimary = Color(0xFF141311),
            inkSecondary = Color(0xFF6E675C),
            inkMutedDecimal = Color(0xFF9C9486),
            brandAccent = Color(0xFFB45309),
            brandAccentSoft = Color(0xFFFEF3C7),
            dockSurfaceBg = Color(0xFFFCFBFA),
            dockBorder = Color(0xFFD8D0C0)
        )
    }
}

// Upper Stage Dynamic Backdrop Gradient Tokens
val SapphireDeepest: Color
    get() = GlympseThemeState.palette.heroDeepest
val SapphireNavy: Color
    get() = GlympseThemeState.palette.heroNavy
val SapphireRoyal: Color
    get() = GlympseThemeState.palette.heroRoyal
val SapphireHighlight: Color
    get() = GlympseThemeState.palette.heroHighlight

// Frosted Glass Tokens (for Cards, Bubbles & Top Action Circles on Hero)
val GlassWhiteFill = Color(0x22FFFFFF)
val GlassWhiteStrong = Color(0x36FFFFFF)
val GlassWhiteBorder = Color(0x3DFFFFFF)
val GlassSubtitleBlue: Color
    get() = GlympseThemeState.palette.glassSubtitle
val GlassDecimalBlue: Color
    get() = GlympseThemeState.palette.glassDecimal

// Fixed Dark Ink for elements rendered on top of pure white pills
val FixedDarkInk = Color(0xFF0B111E)

// Active Accent Surface for primary CTA buttons & selected filter chips that pair with Color.White text/icons
val ActiveAccentSurface: Color
    get() = GlympseThemeState.palette.activeAccentSurface

// Lower Sheet Surface & Bento Card Tokens
val SheetPorcelainBg: Color
    get() = GlympseThemeState.palette.sheetPorcelainBg

val SheetPureWhite: Color
    get() = GlympseThemeState.palette.sheetSurface

val SoftBentoCardBg: Color
    get() = GlympseThemeState.palette.softCardBg

val SoftPillBg: Color
    get() = GlympseThemeState.palette.softPillBg

val SubtleHairlineLight: Color
    get() = GlympseThemeState.palette.subtleHairline

// Dock Tokens
val DockSurfaceBg: Color
    get() = GlympseThemeState.palette.dockSurfaceBg

val DockBorderColor: Color
    get() = GlympseThemeState.palette.dockBorder

// Typography Ink Colors on Sheet
val InkBlack: Color
    get() = GlympseThemeState.palette.inkPrimary

val InkSlate: Color
    get() = GlympseThemeState.palette.inkSecondary

val InkMutedDecimal: Color
    get() = GlympseThemeState.palette.inkMutedDecimal

// Semantic Accents
val BrandSapphire: Color
    get() = GlympseThemeState.palette.brandAccent

val ExpenseCrimson: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFFFB7185) else Color(0xFFE11D48)

val IncomeMint: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF4ADE80) else Color(0xFF059669)

val TransferCyan: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF56CCF2) else Color(0xFF0284C7)

// Compatibility Aliases for Existing Components & Modals
val ZincBackground: Color
    get() = SapphireDeepest
val ZincSurface: Color
    get() = SheetPureWhite
val ZincSurfaceElevated: Color
    get() = SoftBentoCardBg
val ZincBorder: Color
    get() = SubtleHairlineLight
val ZincBorderSubtle: Color
    get() = SoftPillBg

val TextPrimary: Color
    get() = InkBlack
val TextSecondary: Color
    get() = InkSlate
val TextMuted: Color
    get() = InkMutedDecimal

val BrandIndigo: Color
    get() = BrandSapphire
val BrandIndigoSoft: Color
    get() = GlympseThemeState.palette.brandAccentSoft
val BrandIndigoGlow: Color
    get() = SapphireHighlight.copy(alpha = 0.20f)

val ExpenseRose: Color
    get() = ExpenseCrimson
val ExpenseRoseSoft: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF59182C).copy(alpha = 0.85f) else Color(0xFFFFE4E6)

val IncomeEmerald: Color
    get() = IncomeMint
val IncomeEmeraldSoft: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF144F39).copy(alpha = 0.85f) else Color(0xFFD1FAE5)

val TransferSky: Color
    get() = TransferCyan
val TransferSkySoft: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF164A6E).copy(alpha = 0.85f) else Color(0xFFE0F2FE)

val WarningAmber: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFFFBBF24) else Color(0xFFD97706)
val WarningAmberSoft: Color
    get() = if (GlympseThemeState.isDarkMode) Color(0xFF59320F).copy(alpha = 0.85f) else Color(0xFFFEF3C7)
