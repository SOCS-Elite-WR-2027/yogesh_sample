package com.chittrack.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {

    private val indianLocale = Locale("en", "IN")

    fun formatCurrency(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale)
        formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        formatter.minimumFractionDigits = 0
        return formatter.format(amount)
    }

    fun formatAmountPlain(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(indianLocale)
        formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        formatter.minimumFractionDigits = 0
        return formatter.format(amount)
    }

    fun currentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun currentMonthKey(): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }

    fun currentDayOfMonth(): Int {
        return Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        parser.isLenient = false
        val date = runCatching { parser.parse(monthKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun formatMonthDisplay(monthKey: String): String {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        parser.isLenient = false
        val date = runCatching { parser.parse(monthKey) }.getOrNull() ?: return monthKey
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(date)
    }

    fun formatDateTime(timestampMs: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(timestampMs))
    }

    fun generateMonthsRange(startDate: String, durationMonths: Int): List<String> {
        val startKey = if (startDate.length >= 7) startDate.substring(0, 7) else currentMonthKey()
        val safeDuration = durationMonths.coerceIn(1, 120)
        return (0 until safeDuration).map { shiftMonthKey(startKey, it) }
    }

    fun monthKeyFromDate(dateStr: String): String {
        return if (dateStr.length >= 7) dateStr.substring(0, 7) else currentMonthKey()
    }
}
