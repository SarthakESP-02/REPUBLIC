package com.republic.app.ui.workout

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.ExerciseEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.db.WorkoutSetEntity
import com.republic.app.data.repo.SessionSummary
import com.republic.app.ui.Routes
import com.republic.app.ui.common.formatClock
import com.republic.app.ui.common.formatDecimal
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicTextField
import com.republic.app.ui.components.Stepper
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ActiveSessionViewModel(private val container: AppContainer, private val sessionId: Long) : ViewModel() {
    private val workouts = container.workoutRepository
    private val prefs = container.preferences

    val session: StateFlow<WorkoutSessionEntity?> = workouts.observeSession(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val sets: StateFlow<List<WorkoutSetEntity>> = workouts.observeSets(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val exercises: StateFlow<List<ExerciseEntity>> = workouts.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _elapsed = MutableStateFlow(0)
    val elapsed: StateFlow<Int> = _elapsed.asStateFlow()

    private val _restRemaining = MutableStateFlow(0)
    val restRemaining: StateFlow<Int> = _restRemaining.asStateFlow()

    private val _restTotal = MutableStateFlow(0)
    val restTotal: StateFlow<Int> = _restTotal.asStateFlow()

    private val _summary = MutableStateFlow<SessionSummary?>(null)
    val summary: StateFlow<SessionSummary?> = _summary.asStateFlow()

    private var restJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                val current = session.value
                if (current != null) {
                    _elapsed.value = ((System.currentTimeMillis() - current.startedAt) / 1000L).toInt().coerceAtLeast(0)
                }
                delay(1000)
            }
        }
    }

    fun toggle(set: WorkoutSetEntity) {
        viewModelScope.launch {
            val completed = workouts.toggleSet(set)
            if (completed && prefs.state.value.autoRestTimer) {
                startRest(prefs.state.value.defaultRestSeconds)
            }
        }
    }

    fun adjustWeight(set: WorkoutSetEntity, delta: Double) {
        viewModelScope.launch {
            workouts.updateSet(set.copy(weightKg = (set.weightKg + delta).coerceIn(0.0, 500.0)))
        }
    }

    fun adjustReps(set: WorkoutSetEntity, delta: Int) {
        viewModelScope.launch {
            workouts.updateSet(set.copy(reps = (set.reps + delta).coerceIn(0, 200)))
        }
    }

    fun addSet(exerciseId: Long, name: String) {
        viewModelScope.launch {
            val group = sets.value.filter { it.exerciseId == exerciseId }
            val last = group.maxByOrNull { it.setIndex }
            workouts.addSet(sessionId, exerciseId, name, last?.weightKg ?: 0.0, last?.reps ?: 10)
        }
    }

    fun removeSet(set: WorkoutSetEntity) {
        viewModelScope.launch { workouts.deleteSet(set.id) }
    }

    fun addExercise(exercise: ExerciseEntity) {
        viewModelScope.launch { workouts.addExerciseToSession(sessionId, exercise) }
    }

    fun startRest(seconds: Int) {
        restJob?.cancel()
        _restTotal.value = seconds
        _restRemaining.value = seconds
        restJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000)
                remaining -= 1
                _restRemaining.value = remaining
            }
        }
    }

    fun extendRest(seconds: Int = 15) {
        _restRemaining.value += seconds
        val current = restJob
        if (current == null || !current.isActive) {
            val target = _restRemaining.value
            _restTotal.value = target
            _restRemaining.value = target
            restJob = viewModelScope.launch {
                var remaining = target
                while (remaining > 0) {
                    delay(1000)
                    remaining -= 1
                    _restRemaining.value = remaining
                }
            }
        }
    }

    fun skipRest() {
        restJob?.cancel()
        _restRemaining.value = 0
        _restTotal.value = 0
    }

    fun finish(onFinished: () -> Unit) {
        viewModelScope.launch {
            val result = workouts.finishSession(sessionId)
            _summary.value = result
            onFinished()
        }
    }

    fun discard(onDiscarded: () -> Unit) {
        viewModelScope.launch {
            workouts.discardSession(sessionId)
            onDiscarded()
        }
    }

    companion object {
        fun factory(sessionId: Long): ViewModelProvider.Factory =
            containerFactory { ActiveSessionViewModel(it, sessionId) }
    }
}

@Composable
fun ActiveSessionRoute(container: AppContainer, navController: NavController, sessionId: Long) {
    val viewModel: ActiveSessionViewModel = viewModel(factory = ActiveSessionViewModel.factory(sessionId))
    val session by viewModel.session.collectAsStateWithLifecycle()
    val sets by viewModel.sets.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    val restRemaining by viewModel.restRemaining.collectAsStateWithLifecycle()
    val restTotal by viewModel.restTotal.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddExercise by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var lastRest by remember { mutableIntStateOf(0) }

    LaunchedEffect(restRemaining) {
        if (lastRest > 0 && restRemaining == 0) vibrate(context)
        lastRest = restRemaining
    }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    if (summary != null) {
        val result = summary!!
        AlertDialog(
            onDismissRequest = {
                navController.navigate(Routes.WORKOUT) { popUpTo(Routes.WORKOUT) { inclusive = true } }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Workout saved", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "${result.sets} completed sets · ${result.reps} reps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Text(
                        "${formatInt(result.volumeKg.roundToInt())} kg total volume",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    if (result.newRecords > 0) {
                        Spacer(Modifier.height(8.dp))
                        LimeTag("${result.newRecords} new personal record(s)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    navController.navigate(Routes.WORKOUT) { popUpTo(Routes.WORKOUT) { inclusive = true } }
                }) { Text("Done", color = Lime) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .clickable { showDiscardDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close session", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(session?.name ?: "Workout", style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1)
                Text("In progress", style = MaterialTheme.typography.labelSmall, color = Lime)
            }
            Text(
                formatClock(elapsed),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
        }

        if (restRemaining > 0) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                    .background(Lime.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Lime, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Rest ${formatClock(restRemaining)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                Text(
                    "+15s",
                    style = MaterialTheme.typography.labelLarge,
                    color = Lime,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .clickable { viewModel.extendRest(15) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { viewModel.skipRest() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        if (sets.isEmpty()) {
            RepublicCard(modifier = Modifier.fillMaxWidth()) {
                Text("No exercises yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Add an exercise to start logging sets. Your session is saved automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        val groups = sets.groupBy { it.exerciseId to it.exerciseName }
        groups.forEach { (key, groupSets) ->
            val (exerciseId, name) = key
            SessionExerciseCard(
                name = name,
                sets = groupSets.sortedBy { it.setIndex },
                onToggle = { viewModel.toggle(it) },
                onWeightChange = { set, delta -> viewModel.adjustWeight(set, delta) },
                onRepsChange = { set, delta -> viewModel.adjustReps(set, delta) },
                onAddSet = { viewModel.addSet(exerciseId, name) },
                onRemoveSet = { viewModel.removeSet(it) },
            )
            Spacer(Modifier.height(12.dp))
        }

        PrimaryButton(
            text = "Add exercise",
            onClick = { showAddExercise = true },
            icon = Icons.Rounded.Add,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = "Finish workout",
            onClick = {
                viewModel.finish {
                    // Summary dialog handles navigation.
                }
            },
            icon = Icons.Rounded.Check,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        SurfaceInfo("Sets are stored on this phone. Rest timer: ${restTotal.coerceAtLeast(1)} seconds (change it in Profile → Preferences).")
        Spacer(Modifier.height(24.dp))
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Discard workout?", color = TextPrimary) },
            text = { Text("This session will not be saved to your history.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    viewModel.discard {
                        navController.navigate(Routes.WORKOUT) { popUpTo(Routes.WORKOUT) { inclusive = true } }
                    }
                }) { Text("Discard", color = com.republic.app.ui.theme.HeartRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep training", color = TextSecondary) }
            },
        )
    }

    if (showAddExercise) {
        ModalBottomSheet(onDismissRequest = { showAddExercise = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Add exercise", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                RepublicTextField(value = search, onValueChange = { search = it }, label = "Search")
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    exercises.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }
                        .forEach { exercise ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.addExercise(exercise)
                                        showAddExercise = false
                                        search = ""
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(exercise.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "${exercise.muscleGroup} · ${exercise.equipment}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                    )
                                }
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Lime, modifier = Modifier.size(18.dp))
                            }
                        }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SessionExerciseCard(
    name: String,
    sets: List<WorkoutSetEntity>,
    onToggle: (WorkoutSetEntity) -> Unit,
    onWeightChange: (WorkoutSetEntity, Double) -> Unit,
    onRepsChange: (WorkoutSetEntity, Int) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (WorkoutSetEntity) -> Unit,
) {
    RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 30.dp)
            Spacer(Modifier.width(10.dp))
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(
                "Add set",
                style = MaterialTheme.typography.labelMedium,
                color = Lime,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Lime.copy(alpha = 0.12f))
                    .clickable { onAddSet() }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        sets.forEach { set ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${set.setIndex}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                    modifier = Modifier.width(16.dp),
                )
                Stepper(
                    value = "${formatDecimal(set.weightKg, 1)}",
                    onDecrease = { onWeightChange(set, -2.5) },
                    onIncrease = { onWeightChange(set, 2.5) },
                    modifier = Modifier.weight(1f),
                )
                Stepper(
                    value = "${set.reps}",
                    onDecrease = { onRepsChange(set, -1) },
                    onIncrease = { onRepsChange(set, 1) },
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (set.completed) Lime else SurfaceRaised)
                        .clickable { onToggle(set) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (set.completed) Icons.Rounded.Check else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (set.completed) "Mark incomplete" else "Mark complete",
                        tint = if (set.completed) androidx.compose.ui.graphics.Color(0xFF0A0C07) else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onRemoveSet(set) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove set", tint = TextTertiary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Weight (kg) · reps",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
    }
}

private fun vibrate(context: Context) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(300)
        }
    }
}
