package com.glympse.ui.util

import android.annotation.SuppressLint
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

@SuppressLint("NewApi")
object CurrencyAndDateFormatter {
    private val indiaLocale = Locale.forLanguageTag("en-IN")
    private val currencyFormatterTL = ThreadLocal.withInitial {
        NumberFormat.getCurrencyInstance(indiaLocale)
    }
    private val integerFormatterTL = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(indiaLocale)
    }
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("dd MMM", indiaLocale)
    private val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEE", indiaLocale)
    private val groupCurrentYearFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM", indiaLocale)
    private val groupOtherYearFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", indiaLocale)
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy, hh:mm a", indiaLocale)
    private val rowDayTimeFormatter = DateTimeFormatter.ofPattern("EEE HH:mm", indiaLocale)
    private val rowDateTimeSameYearFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd, HH:mm", indiaLocale)
    private val rowDateTimeOtherYearFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd yyyy, HH:mm", indiaLocale)
    private val shortDayFormatter = DateTimeFormatter.ofPattern("dd/MM", indiaLocale)
    private val monthYearDisplayFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indiaLocale)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MM / yy", indiaLocale)

    /**
     * Formats INR currency using the Indian numbering system (e.g., ₹1,45,200 or ₹485.50).
     */
    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val absAmount = abs(amount)
        val formatter = currencyFormatterTL.get()!!.apply {
            maximumFractionDigits = if (showDecimals || (absAmount % 1.0 != 0.0)) 2 else 0
            minimumFractionDigits = 0
        }
        val formatted = formatter.format(absAmount)
        return if (amount < 0) "-$formatted" else formatted
    }

    /**
     * Splits an INR amount into whole and decimal parts for the signature split-tone typography
     * (e.g., Pair("₹12,680", ".42") or Pair("-₹59", ".99")).
     */
    fun splitInrParts(amount: Double, prefix: String = ""): Pair<String, String> {
        val absAmount = abs(amount)
        val wholePart = absAmount.toLong()
        val centsPart = ((absAmount - wholePart) * 100.0 + 0.5).toInt().coerceIn(0, 99)

        val formattedWhole = integerFormatterTL.get()!!.format(wholePart)
        val sign = if (amount < 0 && !prefix.startsWith("-")) "-" else ""
        val decimalString = ".${centsPart / 10}${centsPart % 10}"
        return "$prefix$sign₹$formattedWhole" to decimalString
    }

    fun formatCompactInr(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000 -> String.format(indiaLocale, "%s₹%.2fCr", sign, absVal / 10_000_000.0)
            absVal >= 100_000 -> String.format(indiaLocale, "%s₹%.1fL", sign, absVal / 100_000.0)
            absVal >= 1_000 -> String.format(indiaLocale, "%s₹%.1fk", sign, absVal / 1_000.0)
            else -> "${sign}₹${absVal.roundToLong()}"
        }
    }

    /**
     * Formats timestamps cleanly with day and year when outside the current year:
     * "Today, Mon 09:42", "Yesterday, Sun 18:15", "Sat, Nov 14, 10:22", or "Tue, Nov 11 2025, 10:22".
     */
    fun formatCleanRowTimestamp(
        timestamp: Long,
        referenceToday: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): String {
        val zone = ZoneId.systemDefault()
        val zoned = Instant.ofEpochMilli(timestamp).atZone(zone)
        val date = zoned.toLocalDate()
        return when {
            date == referenceToday -> "Today, ${zoned.format(rowDayTimeFormatter)}"
            date == referenceToday.minusDays(1) -> "Yesterday, ${zoned.format(rowDayTimeFormatter)}"
            date.year == referenceToday.year -> zoned.format(rowDateTimeSameYearFormatter)
            else -> zoned.format(rowDateTimeOtherYearFormatter)
        }
    }

    /**
     * Formats date section headers with day of week and year whenever the date is not in the current year:
     * "Today, Mon", "Yesterday, Sun", "Sat, 14 Nov", or "Tue, 11 Nov 2025".
     * Guaranteeing each distinct LocalDate maps to a distinct header prevents cross-year bucket merges.
     */
    fun formatDateGroupHeader(
        timestamp: Long,
        referenceToday: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return when {
            date == referenceToday -> "Today, ${date.format(dayOfWeekFormatter)}"
            date == referenceToday.minusDays(1) -> "Yesterday, ${date.format(dayOfWeekFormatter)}"
            date.year == referenceToday.year -> date.format(groupCurrentYearFormatter)
            else -> date.format(groupOtherYearFormatter)
        }
    }

    fun formatFullTimestamp(timestamp: Long): String {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(timestamp).atZone(zone).format(fullDateTimeFormatter)
    }

    fun formatShortDay(date: LocalDate): String = date.format(shortDayFormatter)

    fun formatDayLabel(date: LocalDate): String = date.format(dayMonthFormatter)

    fun formatHeatmapDate(
        date: LocalDate,
        referenceToday: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): String {
        return when (date) {
            referenceToday -> "Today • ${date.format(groupCurrentYearFormatter)}"
            referenceToday.minusDays(1) -> "Yesterday • ${date.format(groupCurrentYearFormatter)}"
            else -> date.format(groupOtherYearFormatter)
        }
    }

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearDisplayFormatter)

    fun formatCardExpiryStyle(yearMonth: YearMonth): String = yearMonth.format(shortMonthYearFormatter)

    fun toLocalDate(timestamp: Long): LocalDate {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}
