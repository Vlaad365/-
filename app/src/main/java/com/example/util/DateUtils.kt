package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val ruLocale = Locale.forLanguageTag("ru")
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("d MMMM, EEEE", ruLocale)
    private val shortDayFormat = SimpleDateFormat("EE", ruLocale)
    private val shortDateFormat = SimpleDateFormat("dd.MM", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun nowTimeLabel(): String = timeFormat.format(Date())

    fun shiftDateKey(baseKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat.parse(baseKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return keyFormat.format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        if (dateKey == todayKey()) return "Сегодня"
        if (dateKey == shiftDateKey(todayKey(), -1)) return "Вчера"
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull() ?: return dateKey
        return displayFormat.format(parsed).replaceFirstChar { it.uppercase() }
    }

    fun lastNDaysKeys(n: Int, anchorKey: String = todayKey()): List<String> {
        return (-(n - 1)..0).map { offset -> shiftDateKey(anchorKey, offset) }
    }

    fun shortDayLabel(dateKey: String): String {
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull() ?: return dateKey
        return shortDayFormat.format(parsed).take(2).replaceFirstChar { it.uppercase() }
    }

    fun shortDateLabel(dateKey: String): String {
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull() ?: return dateKey
        return shortDateFormat.format(parsed)
    }

    fun daysBetween(startDateKey: String, endDateKey: String): Int {
        val d1 = runCatching { keyFormat.parse(startDateKey) }.getOrNull() ?: return 0
        val d2 = runCatching { keyFormat.parse(endDateKey) }.getOrNull() ?: return 0
        val diffMs = d2.time - d1.time
        return (diffMs / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun computeSleepDurationMinutes(bedTime: String, wakeTime: String): Long {
        val bParts = bedTime.split(":")
        val wParts = wakeTime.split(":")
        if (bParts.size != 2 || wParts.size != 2) return 480L
        val bMin = (bParts[0].toIntOrNull() ?: 23) * 60 + (bParts[1].toIntOrNull() ?: 0)
        val wMin = (wParts[0].toIntOrNull() ?: 7) * 60 + (wParts[1].toIntOrNull() ?: 0)
        val diff = if (wMin >= bMin) wMin - bMin else (24 * 60 - bMin) + wMin
        return diff.toLong().coerceIn(15L, 1440L)
    }

    fun formatMinutesAsHours(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${h}ч ${m}м"
    }
}
