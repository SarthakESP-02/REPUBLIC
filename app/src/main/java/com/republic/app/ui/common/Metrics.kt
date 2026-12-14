package com.republic.app.ui.common

import com.republic.app.data.db.DailyActivityEntity
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.sqrt

/** Summation helpers return null when no source data exists, so the UI can show "unavailable". */
fun List<DailyActivityEntity>.sumSteps(): Long? =
    mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.sum()

fun List<DailyActivityEntity>.sumDistance(): Double? =
    mapNotNull { it.distanceMeters }.takeIf { it.isNotEmpty() }?.sum()

fun List<DailyActivityEntity>.sumActiveCalories(): Double? =
    mapNotNull { it.activeCalories }.takeIf { it.isNotEmpty() }?.sum()

fun List<DailyActivityEntity>.sumActiveMinutes(): Int? =
    mapNotNull { it.activeMinutes }.takeIf { it.isNotEmpty() }?.sum()

fun List<DailyActivityEntity>.avgRestingHeartRate(): Int? =
    mapNotNull { it.restingHeartRate }.takeIf { it.isNotEmpty() }?.average()?.toInt()

fun List<DailyActivityEntity>.avgHeartRate(): Int? =
    mapNotNull { it.heartRateAvg }.takeIf { it.isNotEmpty() }?.average()?.toInt()

fun List<DailyActivityEntity>.avgSleepMinutes(): Int? =
    mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() }?.average()?.toInt()

fun List<DailyActivityEntity>.stepsValues(): List<Float> =
    map { (it.steps ?: 0L).toFloat() }

fun List<DailyActivityEntity>.fillDays(count: Int): List<DailyActivityEntity> {
    val byDate = associateBy { it.date }
    val today = LocalDate.now()
    return (count - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong()).toString()
        byDate[date] ?: DailyActivityEntity(date = date)
    }
}

fun List<DailyActivityEntity>.hasAnyData(): Boolean = any {
    it.steps != null || it.heartRateAvg != null || it.sleepMinutes != null ||
        it.distanceMeters != null || it.activeCalories != null
}

/** Simple derived 0–100 sleep score. It is an estimate, clearly labelled in the UI. */
fun sleepScore(days: List<DailyActivityEntity>, goalMinutes: Int): Int? {
    val recent = days.takeLast(7).mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() } ?: return null
    val lastNight = recent.last()
    val durationScore = (lastNight.toFloat() / goalMinutes.coerceAtLeast(60)).coerceIn(0.4f, 1.15f)
    val mean = recent.average()
    val deviation = sqrt(recent.sumOf { (it - mean) * (it - mean) } / recent.size)
    val consistencyScore = (1.0 - (deviation / 120.0)).coerceIn(0.3, 1.0)
    return ((durationScore * 0.65f + consistencyScore.toFloat() * 0.35f) * 100f).toInt().coerceIn(0, 100)
}

fun sleepQualityLabel(score: Int): String = when {
    score >= 85 -> "Excellent"
    score >= 70 -> "Good"
    score >= 55 -> "Fair"
    else -> "Low"
}

/** Estimated 1RM (Epley). Labelled as an estimate wherever it is shown. */
fun estimatedOneRepMax(weightKg: Double, reps: Int): Double =
    if (weightKg <= 0 || reps <= 0) 0.0 else weightKg * (1 + reps / 30.0)

fun percentChange(current: Double?, previous: Double?): Int? {
    if (current == null || previous == null || previous == 0.0) return null
    return (((current - previous) / previous) * 100).toInt()
}

fun streakDays(dates: List<LocalDate>): Int {
    if (dates.isEmpty()) return 0
    val sorted = dates.distinct().sortedDescending()
    var streak = 0
    var expected = LocalDate.now()
    for (date in sorted) {
        if (date == expected) {
            streak++
            expected = expected.minusDays(1)
        } else if (date == expected.minusDays(1) && streak == 0) {
            streak++
            expected = date.minusDays(1)
        } else {
            break
        }
    }
    return streak
}

fun formatPercentage(value: Int): String = if (value > 0) "+$value%" else "$value%"

fun safeDivide(value: Double?, divisor: Double?): Double? =
    if (value == null || divisor == null || divisor == 0.0) null else value / divisor

fun absInt(value: Int): Int = abs(value)
