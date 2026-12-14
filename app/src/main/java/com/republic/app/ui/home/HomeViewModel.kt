package com.republic.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.republic.app.AppContainer
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.ImportedWorkoutEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.health.HealthAvailability
import com.republic.app.data.health.SyncOutcome
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.containerFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val health = container.healthRepository
    private val workouts = container.workoutRepository

    val prefs: StateFlow<UserPreferences> = container.preferences.state
    val syncing = health.syncing

    private val _availability = MutableStateFlow(health.availability())
    val availability: StateFlow<HealthAvailability> = _availability.asStateFlow()

    private val _permissionsGranted = MutableStateFlow(false)
    val permissionsGranted: StateFlow<Boolean> = _permissionsGranted.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    val days: StateFlow<List<DailyActivityEntity>> = health.dailySince(10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentSessions: StateFlow<List<WorkoutSessionEntity>> = workouts.recentSessions(3)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentImported: StateFlow<List<ImportedWorkoutEntity>> = health.recentImportedWorkouts(3)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshState()
        autoSync()
    }

    fun refreshState() {
        _availability.value = health.availability()
        viewModelScope.launch { _permissionsGranted.value = health.hasPermissions() }
    }

    private fun autoSync() {
        viewModelScope.launch {
            refreshState()
            val lastSync = prefs.value.lastSyncAt
            val stale = System.currentTimeMillis() - lastSync > 15 * 60 * 1000L
            if (health.hasPermissions() && stale) {
                when (val outcome = health.sync(30)) {
                    is SyncOutcome.Failed -> _syncError.value = outcome.message
                    else -> _syncError.value = null
                }
                refreshState()
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncError.value = null
            when (val outcome = health.sync(30)) {
                is SyncOutcome.Failed -> _syncError.value = outcome.message
                is SyncOutcome.PermissionRequired -> _permissionsGranted.value = false
                else -> Unit
            }
            refreshState()
        }
    }

    fun startWorkout(onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val active = workouts.activeSession()
            val id = active?.id ?: workouts.startSession("Quick workout", null, emptyList())
            onReady(id)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { HomeViewModel(it) }
    }
}
