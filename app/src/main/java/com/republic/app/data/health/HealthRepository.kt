package com.republic.app.data.health

import android.content.Context
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.HealthCacheDao
import com.republic.app.data.db.HeartRateSampleEntity
import com.republic.app.data.db.ImportedWorkoutEntity
import com.republic.app.data.db.MetricReadingEntity
import com.republic.app.data.prefs.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

sealed interface SyncOutcome {
    data class Success(val days: Int, val sources: List<String>, val timestamp: Long) : SyncOutcome
    data object NotInstalled : SyncOutcome
    data object ProviderUpdateRequired : SyncOutcome
    data class PermissionRequired(val missing: Set<String>) : SyncOutcome
    data class Failed(val message: String) : SyncOutcome
}

enum class MetricType { SPO2, RESPIRATORY_RATE, BLOOD_PRESSURE }

class HealthRepository(
    private val context: Context,
    val gateway: HealthConnectGateway,
    private val cache: HealthCacheDao,
    private val prefs: PreferencesRepository,
) {
    private val mutex = Mutex()
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    val requiredPermissions: Set<String> get() = gateway.requiredPermissions

    fun availability(): HealthAvailability = gateway.availability()

    suspend fun grantedPermissions(): Set<String> = gateway.grantedPermissions()

    suspend fun missingPermissions(): Set<String> = gateway.missingPermissions()

    suspend fun hasPermissions(): Boolean =
        gateway.availability() == HealthAvailability.AVAILABLE && gateway.hasAllPermissions()

    suspend fun grantedCount(): Int = gateway.grantedPermissions().size

    fun dailySince(days: Int): Flow<List<DailyActivityEntity>> =
        cache.observeSince(LocalDate.now().minusDays(days.toLong()).toString())

    val importedWorkouts: Flow<List<ImportedWorkoutEntity>> = cache.observeWorkouts()

    fun recentImportedWorkouts(limit: Int): Flow<List<ImportedWorkoutEntity>> = cache.observeRecentWorkouts(limit)

    fun heartRateSince(days: Int): Flow<List<HeartRateSampleEntity>> =
        cache.observeHeartRate(Instant.now().minus(days.toLong(), ChronoUnit.DAYS).toEpochMilli())

    fun metric(type: MetricType, days: Int): Flow<List<MetricReadingEntity>> =
        cache.observeMetric(type.name, Instant.now().minus(days.toLong(), ChronoUnit.DAYS).toEpochMilli())

    suspend fun latestMetric(type: MetricType): MetricReadingEntity? = cache.latestMetric(type.name)

    private fun zone(): ZoneId = ZoneId.systemDefault()

    private fun dayOf(instant: Instant): LocalDate = instant.atZone(zone()).toLocalDate()

    /** Pulls data from the granted Health Connect record types and stores daily aggregates. */
    suspend fun sync(days: Int = 30): SyncOutcome = mutex.withLock {
        withContext(Dispatchers.IO) {
            when (gateway.availability()) {
                HealthAvailability.NOT_INSTALLED -> return@withContext SyncOutcome.NotInstalled
                HealthAvailability.UPDATE_REQUIRED -> return@withContext SyncOutcome.ProviderUpdateRequired
                HealthAvailability.AVAILABLE -> Unit
            }
            val missing = gateway.missingPermissions()
            if (missing.isNotEmpty()) return@withContext SyncOutcome.PermissionRequired(missing)

            _syncing.value = true
            try {
                val end = Instant.now()
                val start = LocalDate.now(zone()).minusDays((days - 1).toLong()).atStartOfDay(zone()).toInstant()
                val sources = mutableSetOf<String>()

                // Steps
                val steps = gateway.read(StepsRecord::class, start, end, maxRecords = 5000)
                val stepsByDay = mutableMapOf<LocalDate, Long>()
                steps.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    val day = dayOf(record.startTime)
                    stepsByDay[day] = (stepsByDay[day] ?: 0L) + record.count
                }

                // Distance
                val distances = gateway.read(DistanceRecord::class, start, end, maxRecords = 5000)
                val distanceByDay = mutableMapOf<LocalDate, Double>()
                distances.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    val day = dayOf(record.startTime)
                    distanceByDay[day] = (distanceByDay[day] ?: 0.0) + record.distance.inMeters
                }

                // Calories
                val activeCalories = gateway.read(ActiveCaloriesBurnedRecord::class, start, end, maxRecords = 5000)
                val activeByDay = mutableMapOf<LocalDate, Double>()
                activeCalories.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    val day = dayOf(record.startTime)
                    activeByDay[day] = (activeByDay[day] ?: 0.0) + record.energy.inKilocalories
                }
                val totalCalories = gateway.read(TotalCaloriesBurnedRecord::class, start, end, maxRecords = 5000)
                val totalByDay = mutableMapOf<LocalDate, Double>()
                totalCalories.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    val day = dayOf(record.startTime)
                    totalByDay[day] = (totalByDay[day] ?: 0.0) + record.energy.inKilocalories
                }

                // Heart rate
                val hrRecords = gateway.read(HeartRateRecord::class, start, end, maxRecords = 30000)
                data class HrAgg(var min: Int, var max: Int, var sum: Long, var count: Int)
                val hrByDay = mutableMapOf<LocalDate, HrAgg>()
                val samples = mutableListOf<HeartRateSampleEntity>()
                hrRecords.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    record.samples.forEachIndexed { index, sample ->
                        val bpm = sample.beatsPerMinute.toInt()
                        val day = dayOf(sample.time)
                        val agg = hrByDay.getOrPut(day) { HrAgg(Int.MAX_VALUE, Int.MIN_VALUE, 0L, 0) }
                        agg.min = minOf(agg.min, bpm)
                        agg.max = maxOf(agg.max, bpm)
                        agg.sum += bpm
                        agg.count += 1
                        samples += HeartRateSampleEntity(
                            externalId = "${record.metadata.id}-$index",
                            timestamp = sample.time.toEpochMilli(),
                            bpm = bpm,
                            sourceName = record.metadata.dataOrigin.packageName,
                        )
                    }
                }

                // Resting heart rate
                val restingRecords = gateway.read(RestingHeartRateRecord::class, start, end, maxRecords = 5000)
                val restingByDay = mutableMapOf<LocalDate, MutableList<Long>>()
                restingRecords.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    restingByDay.getOrPut(dayOf(record.time)) { mutableListOf() } += record.beatsPerMinute
                }

                // Sleep
                val sleepSessions = gateway.read(SleepSessionRecord::class, start, end, maxRecords = 2000)
                class SleepAgg {
                    var total = 0L
                    var deep = 0L
                    var light = 0L
                    var rem = 0L
                    var awake = 0L
                    var start: Long? = null
                    var end: Long? = null
                    var everySessionHasStages = true
                }
                val sleepByDay = mutableMapOf<LocalDate, SleepAgg>()
                sleepSessions.forEach { session ->
                    sources += session.metadata.dataOrigin.packageName
                    val day = dayOf(session.endTime)
                    val agg = sleepByDay.getOrPut(day) { SleepAgg() }
                    agg.total += Duration.between(session.startTime, session.endTime).toMinutes().coerceAtLeast(0)
                    agg.start = minOf(agg.start ?: session.startTime.toEpochMilli(), session.startTime.toEpochMilli())
                    agg.end = maxOf(agg.end ?: session.endTime.toEpochMilli(), session.endTime.toEpochMilli())
                    val stages = session.stages
                    if (stages.isEmpty()) {
                        agg.everySessionHasStages = false
                    } else {
                        stages.forEach { stage ->
                            val minutes = Duration.between(stage.startTime, stage.endTime).toMinutes().coerceAtLeast(0)
                            when (stage.stage) {
                                SleepSessionRecord.STAGE_TYPE_DEEP -> agg.deep += minutes
                                SleepSessionRecord.STAGE_TYPE_LIGHT -> agg.light += minutes
                                SleepSessionRecord.STAGE_TYPE_REM -> agg.rem += minutes
                                SleepSessionRecord.STAGE_TYPE_AWAKE -> agg.awake += minutes
                            }
                        }
                    }
                }

                // Exercise sessions
                val exerciseSessions = gateway.read(ExerciseSessionRecord::class, start, end, maxRecords = 2000)
                val activeMinutesByDay = mutableMapOf<LocalDate, Int>()
                val importedWorkouts = mutableListOf<ImportedWorkoutEntity>()
                exerciseSessions.forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    val minutes = Duration.between(record.startTime, record.endTime).toMinutes().toInt().coerceAtLeast(0)
                    val day = dayOf(record.startTime)
                    activeMinutesByDay[day] = (activeMinutesByDay[day] ?: 0) + minutes
                    importedWorkouts += ImportedWorkoutEntity(
                        externalId = record.metadata.id,
                        title = record.title?.takeIf { it.isNotBlank() } ?: activityName(record.exerciseType),
                        activityType = record.exerciseType,
                        startTime = record.startTime.toEpochMilli(),
                        endTime = record.endTime.toEpochMilli(),
                        durationMinutes = minutes,
                        sourceName = record.metadata.dataOrigin.packageName,
                    )
                }

                // Extra metrics
                val metrics = mutableListOf<MetricReadingEntity>()
                gateway.read(OxygenSaturationRecord::class, start, end, maxRecords = 2000).forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    metrics += MetricReadingEntity(
                        externalId = record.metadata.id,
                        type = MetricType.SPO2.name,
                        timestamp = record.time.toEpochMilli(),
                        value = record.percentage.value,
                        sourceName = record.metadata.dataOrigin.packageName,
                    )
                }
                gateway.read(RespiratoryRateRecord::class, start, end, maxRecords = 2000).forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    metrics += MetricReadingEntity(
                        externalId = record.metadata.id,
                        type = MetricType.RESPIRATORY_RATE.name,
                        timestamp = record.time.toEpochMilli(),
                        value = record.rate,
                        sourceName = record.metadata.dataOrigin.packageName,
                    )
                }
                gateway.read(BloodPressureRecord::class, start, end, maxRecords = 2000).forEach { record ->
                    sources += record.metadata.dataOrigin.packageName
                    metrics += MetricReadingEntity(
                        externalId = record.metadata.id,
                        type = MetricType.BLOOD_PRESSURE.name,
                        timestamp = record.time.toEpochMilli(),
                        value = record.systolic.inMillimetersOfMercury,
                        secondaryValue = record.diastolic.inMillimetersOfMercury,
                        sourceName = record.metadata.dataOrigin.packageName,
                    )
                }

                // Write daily aggregates (one row per day — duplicate-proof by primary key).
                val rows = mutableListOf<DailyActivityEntity>()
                var cursor = start.atZone(zone()).toLocalDate()
                val lastDay = LocalDate.now(zone())
                while (!cursor.isAfter(lastDay)) {
                    val stepsValue = stepsByDay[cursor]
                    val distanceValue = distanceByDay[cursor]
                    val activeValue = activeByDay[cursor]
                    val totalValue = totalByDay[cursor]
                    val hr = hrByDay[cursor]
                    val resting = restingByDay[cursor]?.takeIf { it.isNotEmpty() }?.average()?.toInt()
                    val sleep = sleepByDay[cursor]
                    rows += DailyActivityEntity(
                        date = cursor.toString(),
                        steps = stepsValue,
                        distanceMeters = distanceValue,
                        activeCalories = activeValue,
                        totalCalories = totalValue,
                        activeMinutes = activeMinutesByDay[cursor],
                        restingHeartRate = resting,
                        heartRateMin = hr?.let { if (it.min == Int.MAX_VALUE) null else it.min },
                        heartRateAvg = hr?.let { if (it.count == 0) null else (it.sum / it.count).toInt() },
                        heartRateMax = hr?.let { if (it.max == Int.MIN_VALUE) null else it.max },
                        sleepMinutes = sleep?.total?.toInt(),
                        deepSleepMinutes = sleep?.takeIf { it.everySessionHasStages }?.deep?.toInt(),
                        lightSleepMinutes = sleep?.takeIf { it.everySessionHasStages }?.light?.toInt(),
                        remSleepMinutes = sleep?.takeIf { it.everySessionHasStages }?.rem?.toInt(),
                        awakeSleepMinutes = sleep?.takeIf { it.everySessionHasStages }?.awake?.toInt(),
                        sleepStart = sleep?.start,
                        sleepEnd = sleep?.end,
                        updatedAt = System.currentTimeMillis(),
                    )
                    cursor = cursor.plusDays(1)
                }
                cache.upsert(rows)
                cache.insertWorkouts(importedWorkouts)
                cache.insertMetrics(metrics)

                // Cache heart rate samples for charts: downsample into 10 minute buckets.
                val chartCutoff = Instant.now().minus(7, ChronoUnit.DAYS).toEpochMilli()
                val bucketed = samples
                    .filter { it.timestamp >= chartCutoff }
                    .sortedBy { it.timestamp }
                    .groupBy { it.timestamp / (10 * 60 * 1000L) }
                    .values
                    .mapNotNull { bucket -> bucket.getOrNull(bucket.size / 2) }
                cache.deleteHeartRateBefore(chartCutoff)
                cache.insertHeartRate(bucketed)

                val timestamp = System.currentTimeMillis()
                val sourceList = sources.sorted()
                prefs.markSyncSuccess(timestamp, sourceList)
                SyncOutcome.Success(rows.size, sourceList, timestamp)
            } catch (t: Throwable) {
                val message = t.message ?: "Unknown sync error"
                prefs.markSyncFailed(message, System.currentTimeMillis())
                SyncOutcome.Failed(message)
            } finally {
                _syncing.value = false
            }
        }
    }

    private fun activityName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
        -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
        -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength training"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Pilates"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER,
        -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "Elliptical"
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> "Rowing"
        else -> "Workout"
    }
}
