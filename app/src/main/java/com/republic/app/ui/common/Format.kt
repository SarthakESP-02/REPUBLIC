package com.republic.app.ui.common

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private val integerFormat = NumberFormat.getIntegerInstance(Locale.US)
private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
private val dateFormat = SimpleDateFormat("d MMM", Locale.getDefault())
private val dateTimeFormat = SimpleDateFormat("d MMM · HH:mm", Locale.getDefault())
private val weekdayFormat = SimpleDateFormat("EEE", Locale.getDefault())

fun formatInt(value: Long): String = integerFormat.format(value)

fun formatInt(value: Int): String = integerFormat.format(value.toLong())

fun formatDecimal(value: Double, decimals: Int = 1): String = String.format(Locale.US, "%.${decimals}f", value)

fun stepsCompact(value: Long): String =
    if (value >= 100_000) "${value / 1000}k" else if (value >= 10_000) "${formatDecimal(value / 1000.0, 1)}k" else formatInt(value)

fun formatDistance(meters: Double?): String? = meters?.let {
    if (it >= 1000.0) "${formatDecimal(it / 1000.0, 1)} km" else "${it.toInt()} m"
}

fun formatDistanceShort(meters: Double): String =
    if (meters >= 1000.0) "${formatDecimal(meters / 1000.0, 1)} km" else "${meters.toInt()} m"

fun formatSleepDuration(minutes: Int?): String? = minutes?.let {
    val h = it / 60
    val m = it % 60
    if (h <= 0) "${m}m" else "${h}h ${m}m"
}

fun formatMinutes(minutes: Int?): String? = minutes?.let {
    if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m"
}

fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

fun formatTime(epochMillis: Long): String = timeFormat.format(Date(epochMillis))

fun formatDate(epochMillis: Long): String = dateFormat.format(Date(epochMillis))

fun formatDateTime(epochMillis: Long): String = dateTimeFormat.format(Date(epochMillis))

fun formatWeekday(epochMillis: Long): String = weekdayFormat.format(Date(epochMillis))

fun dayLabelOf(date: String): String = runCatching {
    formatWeekday(LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
}.getOrDefault("—")

fun formatRelative(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return "never"
    val diff = now - epochMillis
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 60 * 24 -> "${minutes / 60}h ago"
        minutes < 60 * 48 -> "yesterday"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)}d ago"
        else -> formatDate(epochMillis)
    }
}

fun localDateOf(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

fun todayIso(): String = LocalDate.now().toString()

fun weekdayLabels(count: Int): List<String> {
    val today = LocalDate.now()
    return (count - 1 downTo 0).map { offset ->
        weekdayFormat.format(Date(today.minusDays(offset.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()))
            .take(2)
            .replace(".", "")
    }
}

fun plural(count: Int, singular: String, plural: String = "${singular}s"): String =
    if (count == 1) "$count $singular" else "$count $plural"
