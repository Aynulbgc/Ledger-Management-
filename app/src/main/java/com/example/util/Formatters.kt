package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object Formatters {
    private val currencyFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    fun formatBdt(amount: Double, includePositiveSign: Boolean = false): String {
        val formatted = currencyFormat.format(abs(amount))
        return when {
            amount < 0.0 -> "-৳ $formatted"
            includePositiveSign && amount > 0.0 -> "+৳ $formatted"
            else -> "৳ $formatted"
        }
    }

    fun todayIsoDate(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    fun calculateAgeDays(dateStr: String): Int {
        val parsedDate = parseLocalIsoDate(dateStr) ?: return 0
        val todayStart = startOfLocalDay(Date())
        val diffMillis = todayStart.time - parsedDate.time
        val days = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
        return days.coerceAtLeast(0)
    }

    fun millisToUtcIsoDate(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }

    fun isoDateToUtcMillis(dateStr: String): Long? {
        return try {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            formatter.parse(dateStr.trim())?.time
        } catch (_: Exception) {
            null
        }
    }

    private fun parseLocalIsoDate(dateStr: String): Date? {
        return try {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }
            formatter.parse(dateStr.trim())?.let { startOfLocalDay(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun startOfLocalDay(date: Date): Date {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time
    }
}
