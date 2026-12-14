package com.republic.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val difficulty: String,
    val instructions: String,
    val tips: String = "",
    val isCustom: Boolean = false,
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val focus: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("routineId")],
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val orderIndex: Int,
    val targetSets: Int,
    val targetReps: Int,
    val restSeconds: Int,
)

@Entity(tableName = "workout_sessions", indices = [Index("startedAt"), Index("status")])
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long? = null,
    val name: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val totalVolumeKg: Double = 0.0,
    val totalSets: Int = 0,
    val totalReps: Int = 0,
    val notes: String = "",
    val status: String = Status.ACTIVE,
) {
    object Status {
        const val ACTIVE = "ACTIVE"
        const val COMPLETED = "COMPLETED"
        const val DISCARDED = "DISCARDED"
    }
}

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val setIndex: Int,
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val isWarmup: Boolean = false,
)

@Entity(tableName = "personal_records", indices = [Index(value = ["exerciseId", "kind"], unique = true)])
data class PersonalRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val exerciseName: String,
    val kind: String,
    val value: Double,
    val achievedAt: Long,
    val sessionId: Long,
) {
    object Kind {
        const val MAX_WEIGHT = "MAX_WEIGHT"
        const val MAX_REPS = "MAX_REPS"
        const val MAX_VOLUME = "MAX_VOLUME"
    }
}

@Entity(tableName = "training_plans")
data class TrainingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val daysPerWeek: Int,
    val level: String,
    val isTemplate: Boolean,
    val templateKey: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "plan_days",
    foreignKeys = [
        ForeignKey(
            entity = TrainingPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("planId")],
)
data class PlanDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val dayIndex: Int,
    val title: String,
    val focus: String,
)

@Entity(
    tableName = "plan_day_exercises",
    foreignKeys = [
        ForeignKey(
            entity = PlanDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["planDayId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("planDayId")],
)
data class PlanDayExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planDayId: Long,
    val exerciseName: String,
    val sets: Int,
    val reps: String,
    val orderIndex: Int,
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val date: String,
    val steps: Long? = null,
    val distanceMeters: Double? = null,
    val activeCalories: Double? = null,
    val totalCalories: Double? = null,
    val activeMinutes: Int? = null,
    val restingHeartRate: Int? = null,
    val heartRateMin: Int? = null,
    val heartRateAvg: Int? = null,
    val heartRateMax: Int? = null,
    val sleepMinutes: Int? = null,
    val deepSleepMinutes: Int? = null,
    val lightSleepMinutes: Int? = null,
    val remSleepMinutes: Int? = null,
    val awakeSleepMinutes: Int? = null,
    val sleepStart: Long? = null,
    val sleepEnd: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "imported_workouts")
data class ImportedWorkoutEntity(
    @PrimaryKey val externalId: String,
    val title: String,
    val activityType: Int,
    val startTime: Long,
    val endTime: Long,
    val durationMinutes: Int,
    val calories: Double? = null,
    val distanceMeters: Double? = null,
    val sourceName: String,
)

@Entity(tableName = "heart_rate_samples", indices = [Index("timestamp")])
data class HeartRateSampleEntity(
    @PrimaryKey val externalId: String,
    val timestamp: Long,
    val bpm: Int,
    val sourceName: String,
)

@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "metric_readings", indices = [Index(value = ["type", "timestamp"])])
data class MetricReadingEntity(
    @PrimaryKey val externalId: String,
    val type: String,
    val timestamp: Long,
    val value: Double,
    val secondaryValue: Double? = null,
    val sourceName: String,
)
