package com.republic.app.data.repo

import com.republic.app.data.db.ExerciseDao
import com.republic.app.data.db.ExerciseEntity
import com.republic.app.data.db.PersonalRecordDao
import com.republic.app.data.db.PersonalRecordEntity
import com.republic.app.data.db.RoutineDao
import com.republic.app.data.db.RoutineEntity
import com.republic.app.data.db.RoutineExerciseEntity
import com.republic.app.data.db.SessionDao
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.db.WorkoutSetEntity
import com.republic.app.data.seed.ExerciseSeeder
import kotlinx.coroutines.flow.Flow

data class StartExercise(
    val exerciseId: Long,
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double = 0.0,
)

data class SessionSummary(
    val sessionId: Long,
    val sets: Int,
    val reps: Int,
    val volumeKg: Double,
    val newRecords: Int,
)

class WorkoutRepository(
    private val exerciseDao: ExerciseDao,
    private val routineDao: RoutineDao,
    private val sessionDao: SessionDao,
    private val prDao: PersonalRecordDao,
) {
    val exercises: Flow<List<ExerciseEntity>> = exerciseDao.observeAll()
    val routines: Flow<List<RoutineEntity>> = routineDao.observeAll()
    val routineExercises: Flow<List<RoutineExerciseEntity>> = routineDao.observeAllExercises()
    val history: Flow<List<WorkoutSessionEntity>> = sessionDao.observeHistory()
    val personalRecords: Flow<List<PersonalRecordEntity>> = prDao.observeAll()

    fun recentSessions(limit: Int): Flow<List<WorkoutSessionEntity>> = sessionDao.observeRecent(limit)

    fun observeSession(id: Long): Flow<WorkoutSessionEntity?> = sessionDao.observeSession(id)

    fun observeSets(sessionId: Long): Flow<List<WorkoutSetEntity>> = sessionDao.observeSets(sessionId)

    fun observeExercise(id: Long): Flow<ExerciseEntity?> = exerciseDao.observeById(id)

    suspend fun seedLibraryIfEmpty() {
        if (exerciseDao.count() == 0) exerciseDao.insertAll(ExerciseSeeder.all())
    }

    suspend fun activeSession(): WorkoutSessionEntity? = sessionDao.activeSession()

    suspend fun exerciseById(id: Long): ExerciseEntity? = exerciseDao.byId(id)

    suspend fun addCustomExercise(name: String, group: String, equipment: String, difficulty: String, instructions: String): Long =
        exerciseDao.insert(
            ExerciseEntity(
                name = name.trim(),
                muscleGroup = group,
                equipment = equipment,
                difficulty = difficulty,
                instructions = instructions.trim().ifBlank { "No instructions added yet." },
                isCustom = true,
            )
        )

    suspend fun deleteCustomExercise(id: Long) = exerciseDao.deleteCustom(id)

    suspend fun startSession(name: String, routineId: Long?, planned: List<StartExercise>): Long {
        sessionDao.activeSession()?.let { sessionDao.setStatus(it.id, WorkoutSessionEntity.Status.DISCARDED) }
        val sessionId = sessionDao.insertSession(
            WorkoutSessionEntity(routineId = routineId, name = name, startedAt = System.currentTimeMillis())
        )
        if (planned.isNotEmpty()) {
            val lookup = exerciseDao.all().associateBy { it.name.lowercase() }
            val sets = mutableListOf<WorkoutSetEntity>()
            planned.forEach { item ->
                val resolvedId = if (item.exerciseId > 0) item.exerciseId else lookup[item.name.lowercase()]?.id ?: 0L
                repeat(item.sets.coerceIn(1, 12)) { index ->
                    sets += WorkoutSetEntity(
                        sessionId = sessionId,
                        exerciseId = resolvedId,
                        exerciseName = item.name,
                        setIndex = index + 1,
                        weightKg = item.weightKg,
                        reps = item.reps,
                    )
                }
            }
            sessionDao.insertSets(sets)
        }
        return sessionId
    }

    suspend fun startFromRoutine(routineId: Long): Long {
        val routine = routineDao.byId(routineId) ?: return 0L
        val items = routineDao.exercises(routineId).map {
            StartExercise(it.exerciseId, it.exerciseName, it.targetSets, it.targetReps)
        }
        return startSession(routine.name, routine.id, items)
    }

    suspend fun addExerciseToSession(sessionId: Long, exercise: ExerciseEntity, sets: Int = 3, reps: Int = 8) {
        val existing = sessionDao.sets(sessionId).filter { it.exerciseId == exercise.id }
        val start = (existing.maxOfOrNull { it.setIndex } ?: 0)
        val count = if (existing.isEmpty()) sets.coerceIn(1, 6) else 1
        sessionDao.insertSets(
            (1..count).map { offset ->
                WorkoutSetEntity(
                    sessionId = sessionId,
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    setIndex = start + offset,
                    reps = reps,
                )
            }
        )
    }

    suspend fun addSet(sessionId: Long, exerciseId: Long, exerciseName: String, weightKg: Double, reps: Int) {
        val existing = sessionDao.sets(sessionId).filter { it.exerciseId == exerciseId }
        val nextIndex = (existing.maxOfOrNull { it.setIndex } ?: 0) + 1
        sessionDao.insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                setIndex = nextIndex,
                weightKg = weightKg,
                reps = reps,
            )
        )
    }

    suspend fun updateSet(set: WorkoutSetEntity) = sessionDao.updateSet(set)

    suspend fun toggleSet(set: WorkoutSetEntity): Boolean {
        val complete = !set.completed
        sessionDao.updateSet(
            set.copy(completed = complete, completedAt = if (complete) System.currentTimeMillis() else null)
        )
        return complete
    }

    suspend fun deleteSet(id: Long) = sessionDao.deleteSet(id)

    suspend fun discardSession(sessionId: Long) = sessionDao.setStatus(sessionId, WorkoutSessionEntity.Status.DISCARDED)

    suspend fun finishSession(sessionId: Long, notes: String = ""): SessionSummary? {
        val session = sessionDao.session(sessionId) ?: return null
        val completed = sessionDao.sets(sessionId).filter { it.completed && it.reps > 0 }
        val volume = completed.sumOf { it.weightKg * it.reps }
        sessionDao.updateSession(
            session.copy(
                endedAt = System.currentTimeMillis(),
                totalVolumeKg = volume,
                totalSets = completed.size,
                totalReps = completed.sumOf { it.reps },
                notes = notes,
                status = WorkoutSessionEntity.Status.COMPLETED,
            )
        )
        var newRecords = 0
        completed.groupBy { it.exerciseId }.forEach { (exerciseId, group) ->
            if (exerciseId <= 0L || group.isEmpty()) return@forEach
            val name = group.first().exerciseName
            val bestWeight = group.maxOf { it.weightKg }
            val bestReps = group.maxOf { it.reps }
            val bestVolume = group.maxOf { it.weightKg * it.reps }
            if (bestWeight > 0) {
                if (upsertRecord(exerciseId, name, PersonalRecordEntity.Kind.MAX_WEIGHT, bestWeight, sessionId)) newRecords++
                if (upsertRecord(exerciseId, name, PersonalRecordEntity.Kind.MAX_VOLUME, bestVolume, sessionId)) newRecords++
            }
            if (bestReps > 0) {
                if (upsertRecord(exerciseId, name, PersonalRecordEntity.Kind.MAX_REPS, bestReps.toDouble(), sessionId)) newRecords++
            }
        }
        return SessionSummary(sessionId, completed.size, completed.sumOf { it.reps }, volume, newRecords)
    }

    private suspend fun upsertRecord(
        exerciseId: Long,
        exerciseName: String,
        kind: String,
        value: Double,
        sessionId: Long,
    ): Boolean {
        val existing = prDao.find(exerciseId, kind)
        val now = System.currentTimeMillis()
        return if (existing == null) {
            prDao.insert(PersonalRecordEntity(exerciseId = exerciseId, exerciseName = exerciseName, kind = kind, value = value, achievedAt = now, sessionId = sessionId))
            true
        } else if (value > existing.value) {
            prDao.update(existing.copy(value = value, achievedAt = now, sessionId = sessionId, exerciseName = exerciseName))
            true
        } else {
            false
        }
    }

    suspend fun saveRoutine(
        routineId: Long?,
        name: String,
        focus: String,
        notes: String,
        items: List<StartExercise>,
    ): Long {
        val now = System.currentTimeMillis()
        val id = if (routineId == null) {
            routineDao.insert(RoutineEntity(name = name.trim(), focus = focus, notes = notes, createdAt = now, updatedAt = now))
        } else {
            routineDao.byId(routineId)?.let {
                routineDao.update(it.copy(name = name.trim(), focus = focus, notes = notes, updatedAt = now))
            }
            routineId
        }
        routineDao.clearExercises(id)
        val lookup = exerciseDao.all().associateBy { it.name.lowercase() }
        routineDao.insertExercises(
            items.mapIndexed { index, item ->
                RoutineExerciseEntity(
                    routineId = id,
                    exerciseId = if (item.exerciseId > 0) item.exerciseId else lookup[item.name.lowercase()]?.id ?: 0L,
                    exerciseName = item.name,
                    orderIndex = index,
                    targetSets = item.sets,
                    targetReps = item.reps,
                    restSeconds = 90,
                )
            }
        )
        return id
    }

    suspend fun deleteRoutine(id: Long) = routineDao.delete(id)

    suspend fun routineDetail(routineId: Long): Pair<RoutineEntity?, List<RoutineExerciseEntity>> =
        routineDao.byId(routineId) to routineDao.exercises(routineId)

    suspend fun completedSessions(): List<WorkoutSessionEntity> = sessionDao.completedAll()

    suspend fun sessionsSince(since: Long): List<WorkoutSessionEntity> = sessionDao.completedSince(since)

    suspend fun sessionSets(sessionId: Long): List<WorkoutSetEntity> = sessionDao.sets(sessionId)

    suspend fun recordsFor(exerciseId: Long): List<WorkoutSetEntity> = sessionDao.recentSetsForExercise(exerciseId)

    suspend fun recentSets(exerciseId: Long): List<WorkoutSetEntity> = sessionDao.recentSetsForExercise(exerciseId)
}
