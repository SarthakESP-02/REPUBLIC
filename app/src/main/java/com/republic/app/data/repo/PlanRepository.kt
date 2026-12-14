package com.republic.app.data.repo

import com.republic.app.data.db.PlanDao
import com.republic.app.data.db.PlanDayEntity
import com.republic.app.data.db.PlanDayExerciseEntity
import com.republic.app.data.db.TrainingPlanEntity
import com.republic.app.data.seed.PlanTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DayWithExercises(val day: PlanDayEntity, val exercises: List<PlanDayExerciseEntity>)

data class PlanWithDays(val plan: TrainingPlanEntity, val days: List<DayWithExercises>)

class PlanRepository(private val planDao: PlanDao) {

    val plans: Flow<List<PlanWithDays>> = combine(
        planDao.observePlans(),
        planDao.observeAllDays(),
        planDao.observeAllDayExercises(),
    ) { plans, days, exercises ->
        plans.map { plan ->
            PlanWithDays(
                plan = plan,
                days = days.filter { it.planId == plan.id }
                    .sortedBy { it.dayIndex }
                    .map { day ->
                        DayWithExercises(
                            day = day,
                            exercises = exercises.filter { it.planDayId == day.id }.sortedBy { it.orderIndex },
                        )
                    },
            )
        }
    }

    fun observePlan(id: Long): Flow<TrainingPlanEntity?> = planDao.observePlan(id)

    suspend fun seedTemplatesIfEmpty() {
        if (planDao.count() > 0) return
        PlanTemplates.all.forEach { template ->
            val planId = planDao.insertPlan(
                TrainingPlanEntity(
                    name = template.name,
                    description = template.description,
                    daysPerWeek = template.daysPerWeek,
                    level = template.level,
                    isTemplate = true,
                    templateKey = template.key,
                )
            )
            template.days.forEachIndexed { index, day ->
                val dayId = planDao.insertDay(
                    PlanDayEntity(planId = planId, dayIndex = index + 1, title = day.title, focus = day.focus)
                )
                planDao.insertDayExercises(
                    day.exercises.mapIndexed { i, ex ->
                        PlanDayExerciseEntity(
                            planDayId = dayId,
                            exerciseName = ex.name,
                            sets = ex.sets,
                            reps = ex.reps,
                            orderIndex = i,
                        )
                    }
                )
            }
        }
    }

    suspend fun plan(id: Long): TrainingPlanEntity? = planDao.plan(id)

    suspend fun day(id: Long): PlanDayEntity? = planDao.day(id)

    suspend fun dayExercises(dayId: Long): List<PlanDayExerciseEntity> = planDao.dayExercises(dayId)

    suspend fun copyAsMyPlan(planId: Long): Long {
        val source = planDao.plan(planId) ?: return 0L
        val newPlanId = planDao.insertPlan(
            source.copy(
                id = 0,
                name = "${source.name} (My plan)",
                isTemplate = false,
                templateKey = "",
                createdAt = System.currentTimeMillis(),
            )
        )
        planDao.daysFor(planId).forEach { day ->
            val newDayId = planDao.insertDay(day.copy(id = 0, planId = newPlanId))
            val exercises = planDao.dayExercises(day.id)
            if (exercises.isNotEmpty()) {
                planDao.insertDayExercises(
                    exercises.map { it.copy(id = 0, planDayId = newDayId) }
                )
            }
        }
        return newPlanId
    }

    suspend fun createPlan(name: String, description: String, level: String, daysPerWeek: Int): Long =
        planDao.insertPlan(
            TrainingPlanEntity(
                name = name,
                description = description,
                daysPerWeek = daysPerWeek,
                level = level,
                isTemplate = false,
            )
        )

    suspend fun updatePlan(plan: TrainingPlanEntity) = planDao.updatePlan(plan)

    suspend fun deletePlan(id: Long) = planDao.deletePlanById(id)

    suspend fun addDay(planId: Long, title: String, focus: String): Long {
        val existing = planDao.daysFor(planId)
        return planDao.insertDay(
            PlanDayEntity(planId = planId, dayIndex = (existing.maxOfOrNull { it.dayIndex } ?: 0) + 1, title = title, focus = focus)
        )
    }

    suspend fun deleteDay(dayId: Long) = planDao.deleteDay(dayId)

    suspend fun addExercise(dayId: Long, name: String, sets: Int, reps: String) {
        val existing = planDao.dayExercises(dayId)
        planDao.insertDayExercises(
            listOf(
                PlanDayExerciseEntity(
                    planDayId = dayId,
                    exerciseName = name,
                    sets = sets,
                    reps = reps,
                    orderIndex = existing.size,
                )
            )
        )
    }

    suspend fun removeExercise(id: Long) = planDao.deleteDayExercise(id)
}
