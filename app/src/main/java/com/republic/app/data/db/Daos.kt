package com.republic.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun byId(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises ORDER BY name ASC")
    suspend fun all(): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ExerciseEntity>)

    @Insert
    suspend fun insert(item: ExerciseEntity): Long

    @Query("DELETE FROM exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    fun observe(id: Long): Flow<RoutineEntity?>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun byId(id: Long): RoutineEntity?

    @Insert
    suspend fun insert(routine: RoutineEntity): Long

    @Update
    suspend fun update(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    fun observeExercises(routineId: Long): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    suspend fun exercises(routineId: Long): List<RoutineExerciseEntity>

    @Query("SELECT * FROM routine_exercises ORDER BY routineId, orderIndex ASC")
    fun observeAllExercises(): Flow<List<RoutineExerciseEntity>>

    @Insert
    suspend fun insertExercises(items: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun clearExercises(routineId: Long)
}

@Dao
interface SessionDao {
    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun session(id: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeSession(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC")
    fun observeHistory(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' AND startedAt >= :since ORDER BY startedAt DESC")
    suspend fun completedSince(since: Long): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC")
    suspend fun completedAll(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY exerciseName ASC, setIndex ASC")
    fun observeSets(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY exerciseName ASC, setIndex ASC")
    suspend fun sets(sessionId: Long): List<WorkoutSetEntity>

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("UPDATE workout_sets SET completed = 0, completedAt = NULL WHERE sessionId = :sessionId")
    suspend fun resetSessionSets(sessionId: Long)

    @Query("SELECT MAX(weightKg) FROM workout_sets WHERE exerciseId = :exerciseId AND completed = 1")
    suspend fun bestWeight(exerciseId: Long): Double?

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId AND completed = 1 ORDER BY completedAt DESC")
    suspend fun completedSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY completedAt DESC LIMIT 20")
    suspend fun recentSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    @Query("UPDATE workout_sessions SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)
}

@Dao
interface PersonalRecordDao {
    @Query("SELECT * FROM personal_records ORDER BY achievedAt DESC")
    fun observeAll(): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records WHERE exerciseId = :exerciseId AND kind = :kind LIMIT 1")
    suspend fun find(exerciseId: Long, kind: String): PersonalRecordEntity?

    @Query("SELECT * FROM personal_records")
    suspend fun all(): List<PersonalRecordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: PersonalRecordEntity): Long

    @Update
    suspend fun update(record: PersonalRecordEntity)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM training_plans ORDER BY isTemplate DESC, createdAt ASC")
    fun observePlans(): Flow<List<TrainingPlanEntity>>

    @Query("SELECT * FROM training_plans WHERE id = :id")
    fun observePlan(id: Long): Flow<TrainingPlanEntity?>

    @Query("SELECT * FROM training_plans WHERE id = :id")
    suspend fun plan(id: Long): TrainingPlanEntity?

    @Query("SELECT * FROM training_plans WHERE templateKey = :key LIMIT 1")
    suspend fun byTemplateKey(key: String): TrainingPlanEntity?

    @Query("SELECT * FROM plan_days ORDER BY planId ASC, dayIndex ASC")
    fun observeAllDays(): Flow<List<PlanDayEntity>>

    @Query("SELECT * FROM plan_days WHERE planId = :planId ORDER BY dayIndex ASC")
    fun observeDays(planId: Long): Flow<List<PlanDayEntity>>

    @Query("SELECT * FROM plan_days WHERE id = :id")
    suspend fun day(id: Long): PlanDayEntity?

    @Query("SELECT * FROM plan_days WHERE planId = :planId ORDER BY dayIndex ASC")
    suspend fun daysFor(planId: Long): List<PlanDayEntity>

    @Query("DELETE FROM plan_day_exercises WHERE id = :id")
    suspend fun deleteDayExercise(id: Long)

    @Query("SELECT * FROM plan_day_exercises ORDER BY planDayId ASC, orderIndex ASC")
    fun observeAllDayExercises(): Flow<List<PlanDayExerciseEntity>>

    @Query("SELECT * FROM plan_day_exercises WHERE planDayId = :dayId ORDER BY orderIndex ASC")
    suspend fun dayExercises(dayId: Long): List<PlanDayExerciseEntity>

    @Insert
    suspend fun insertPlan(plan: TrainingPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: TrainingPlanEntity)

    @Delete
    suspend fun deletePlan(plan: TrainingPlanEntity)

    @Query("DELETE FROM training_plans WHERE id = :id")
    suspend fun deletePlanById(id: Long)

    @Insert
    suspend fun insertDay(day: PlanDayEntity): Long

    @Insert
    suspend fun insertDayExercises(items: List<PlanDayExerciseEntity>)

    @Query("DELETE FROM plan_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("DELETE FROM plan_day_exercises WHERE planDayId = :dayId")
    suspend fun deleteDayExercises(dayId: Long)

    @Query("SELECT COUNT(*) FROM training_plans")
    suspend fun count(): Int
}

@Dao
interface HealthCacheDao {
    @Query("SELECT * FROM daily_activity WHERE date >= :fromDate ORDER BY date ASC")
    fun observeSince(fromDate: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity ORDER BY date ASC")
    suspend fun all(): List<DailyActivityEntity>

    @Query("SELECT * FROM daily_activity WHERE date = :date")
    suspend fun byDate(date: String): DailyActivityEntity?

    @Upsert
    suspend fun upsert(items: List<DailyActivityEntity>)

    @Query("SELECT * FROM imported_workouts ORDER BY startTime DESC")
    fun observeWorkouts(): Flow<List<ImportedWorkoutEntity>>

    @Query("SELECT * FROM imported_workouts ORDER BY startTime DESC LIMIT :limit")
    fun observeRecentWorkouts(limit: Int): Flow<List<ImportedWorkoutEntity>>

    @Query("SELECT * FROM imported_workouts")
    suspend fun allWorkouts(): List<ImportedWorkoutEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkouts(items: List<ImportedWorkoutEntity>): List<Long>

    @Query("SELECT * FROM heart_rate_samples WHERE timestamp >= :since ORDER BY timestamp ASC")
    fun observeHeartRate(since: Long): Flow<List<HeartRateSampleEntity>>

    @Query("SELECT * FROM heart_rate_samples WHERE timestamp >= :since ORDER BY timestamp ASC")
    suspend fun heartRateSince(since: Long): List<HeartRateSampleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHeartRate(items: List<HeartRateSampleEntity>)

    @Query("DELETE FROM heart_rate_samples WHERE timestamp < :before")
    suspend fun deleteHeartRateBefore(before: Long)

    @Query("SELECT * FROM metric_readings WHERE type = :type AND timestamp >= :since ORDER BY timestamp ASC")
    fun observeMetric(type: String, since: Long): Flow<List<MetricReadingEntity>>

    @Query("SELECT * FROM metric_readings WHERE type = :type ORDER BY timestamp DESC LIMIT 1")
    suspend fun latestMetric(type: String): MetricReadingEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMetrics(items: List<MetricReadingEntity>)

    @Query("DELETE FROM daily_activity")
    suspend fun clearDaily()

    @Query("DELETE FROM imported_workouts")
    suspend fun clearWorkouts()
}

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM preferences")
    fun observeAll(): Flow<List<PreferenceEntity>>

    @Query("SELECT value FROM preferences WHERE key = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun upsert(item: PreferenceEntity)

    @Upsert
    suspend fun upsertAll(items: List<PreferenceEntity>)
}
