package com.indiamileage.tracker.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    val INDIA_LOCALE: Locale = Locale("en", "IN")

    private val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", INDIA_LOCALE)
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", INDIA_LOCALE)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a", INDIA_LOCALE)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", INDIA_LOCALE)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", INDIA_LOCALE)
    private val yearMonthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)

    private fun formatIndianNumber(value: Double, minDecimals: Int, maxDecimals: Int): String {
        val bd = BigDecimal.valueOf(value).setScale(maxDecimals, RoundingMode.HALF_UP)
        val isNegative = bd < BigDecimal.ZERO
        val plain = bd.abs().toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val rawFrac = if (parts.size > 1) parts[1] else ""

        // Indian grouping: last 3 digits, then groups of 2
        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$restGrouped,$lastThree"
        }

        val trimmedFrac = if (maxDecimals == 0) {
            ""
        } else {
            val stripped = rawFrac.trimEnd('0')
            if (stripped.length < minDecimals) rawFrac.take(minDecimals) else stripped
        }

        val sign = if (isNegative) "-" else ""
        return if (trimmedFrac.isNotEmpty()) "$sign$groupedInt.$trimmedFrac" else "$sign$groupedInt"
    }

    /** Formats monetary amount using Indian grouping and ₹ symbol with 2 decimal places (e.g., ₹1,23,456.78). */
    fun formatCurrency(amount: Double): String {
        if (!amount.isFinite()) return "₹0.00"
        val isNegative = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP) < BigDecimal.ZERO
        val formatted = formatIndianNumber(kotlin.math.abs(amount), 2, 2)
        return if (isNegative) "-₹$formatted" else "₹$formatted"
    }

    fun formatCurrencyCompact(amount: Double): String {
        if (!amount.isFinite()) return "₹0"
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 100000.0 -> "$sign₹${String.format(INDIA_LOCALE, "%.1fL", abs / 100000.0)}"
            abs >= 1000.0 -> "$sign₹${String.format(INDIA_LOCALE, "%.1fk", abs / 1000.0)}"
            else -> "$sign₹${formatIndianNumber(abs, 0, 0)}"
        }
    }

    /** Formats fuel quantity up to 3 decimal places (e.g., 4.831 L). */
    fun formatQuantity(quantity: Double, unit: String = "L", showTrailingZeros: Boolean = false): String {
        if (!quantity.isFinite()) return "0 $unit"
        return "${formatIndianNumber(quantity, if (showTrailingZeros) 3 else 0, 3)} $unit"
    }

    fun formatQuantityValue(quantity: Double, minDecimals: Int = 0, maxDecimals: Int = 3): String {
        if (!quantity.isFinite()) return "0"
        return formatIndianNumber(quantity, minDecimals, maxDecimals)
    }

    /** Formats distance in KM with Indian number grouping (e.g., 25,200 KM). */
    fun formatDistance(km: Double, showDecimalIfNeeded: Boolean = true): String {
        if (!km.isFinite()) return "0 KM"
        val maxDec = if (showDecimalIfNeeded && km % 1.0 != 0.0) 1 else 0
        return "${formatIndianNumber(km, 0, maxDec)} KM"
    }

    fun formatOdometer(km: Double): String = formatDistance(km, showDecimalIfNeeded = true)

    /** Formats mileage up to 2 decimal places (e.g., 20.45 KM/L). */
    fun formatMileage(mileage: Double?, unit: String = "KM/L"): String {
        if (mileage == null || !mileage.isFinite() || mileage <= 0.0) return "—"
        return "${formatIndianNumber(mileage, 1, 2)} $unit"
    }

    fun formatCostPerKm(costPerKm: Double?): String {
        if (costPerKm == null || !costPerKm.isFinite() || costPerKm < 0.0) return "—"
        return "₹${formatIndianNumber(costPerKm, 2, 2)}/KM"
    }

    fun formatDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate().format(dateFormatter)
    }

    fun formatTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime().format(timeFormatter)
    }

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDateTime().format(dateTimeFormatter)
    }

    fun formatMonthYear(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate().format(monthYearFormatter)
    }

    fun formatShortMonth(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate().format(shortMonthFormatter)
    }

    fun formatYearMonthKey(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate().format(yearMonthKeyFormatter)
    }

    fun toPlainDecimalString(value: Double, scale: Int = 3): String {
        if (!value.isFinite()) return ""
        return BigDecimal.valueOf(value)
            .setScale(scale, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun combineDateAndTime(date: LocalDate, time: LocalTime, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun startOfMonthMillis(year: Int, month: Int, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.of(year, month, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun endOfMonthMillis(year: Int, month: Int, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val last = LocalDate.of(year, month, 1).plusMonths(1).minusDays(1)
        return LocalDateTime.of(last, LocalTime.MAX).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun startOfYearMillis(year: Int, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.of(year, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun endOfYearMillis(year: Int, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDateTime.of(LocalDate.of(year, 12, 31), LocalTime.MAX).atZone(zoneId).toInstant().toEpochMilli()
    }
}
