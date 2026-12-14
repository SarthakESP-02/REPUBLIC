package com.republic.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.republic.app.AppContainer
import com.republic.app.data.db.ExerciseEntity
import com.republic.app.data.db.PersonalRecordEntity
import com.republic.app.data.db.RoutineExerciseEntity
import com.republic.app.data.db.RoutineEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.db.WorkoutSetEntity
import com.republic.app.data.repo.PlanWithDays
import com.republic.app.data.repo.StartExercise
import com.republic.app.ui.containerFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WorkoutViewModel(private val container: AppContainer) : ViewModel() {
    private val workouts = container.workoutRepository
    private val plans = container.planRepository

    val exercises: StateFlow<List<ExerciseEntity>> = workouts.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val routines: StateFlow<List<RoutineEntity>> = workouts.routines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val routineExercises: StateFlow<List<RoutineExerciseEntity>> = workouts.routineExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val history: StateFlow<List<WorkoutSessionEntity>> = workouts.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val personalRecords: StateFlow<List<PersonalRecordEntity>> = workouts.personalRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val plansState: StateFlow<List<PlanWithDays>> = plans.plans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun startQuick(onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val active = workouts.activeSession()
            val id = active?.id ?: workouts.startSession("Quick workout", null, emptyList())
            onReady(id)
        }
    }

    fun startRoutine(routineId: Long, onReady: (Long) -> Unit) {
        viewModelScope.launch { onReady(workouts.startFromRoutine(routineId)) }
    }

    fun startPlanDay(dayTitle: String, exercises: List<StartExercise>, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            onReady(workouts.startSession(dayTitle, null, exercises))
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch { workouts.deleteRoutine(id) }
    }

    suspend fun setsFor(sessionId: Long): List<WorkoutSetEntity> = workouts.sessionSets(sessionId)

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { WorkoutViewModel(it) }
    }
}
