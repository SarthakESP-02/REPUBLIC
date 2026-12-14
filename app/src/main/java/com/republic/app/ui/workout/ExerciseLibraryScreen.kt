package com.republic.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.ExerciseEntity
import com.republic.app.ui.Routes
import com.republic.app.ui.components.Chip
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicTextField
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val muscleGroups = listOf("Chest", "Back", "Shoulders", "Biceps", "Triceps", "Legs", "Glutes", "Core", "Cardio", "Mobility")

class ExerciseLibraryViewModel(private val container: AppContainer) : ViewModel() {
    private val workouts = container.workoutRepository
    private val query = MutableStateFlow("")
    private val group = MutableStateFlow("All")

    val exercises: StateFlow<List<ExerciseEntity>> = workouts.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filtered: StateFlow<List<ExerciseEntity>> = combine(workouts.exercises, query, group) { all, q, selectedGroup ->
        all.filter { exercise ->
            (selectedGroup == "All" || exercise.muscleGroup == selectedGroup) &&
                (q.isBlank() || exercise.name.contains(q, ignoreCase = true) ||
                    exercise.muscleGroup.contains(q, ignoreCase = true) ||
                    exercise.equipment.contains(q, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedGroup: StateFlow<String> = group
    val searchQuery: StateFlow<String> = query

    fun setQuery(value: String) {
        query.value = value
    }

    fun setGroup(value: String) {
        group.value = value
    }

    fun addCustom(name: String, groupName: String, equipment: String, difficulty: String, instructions: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            workouts.addCustomExercise(name, groupName, equipment, difficulty, instructions)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { ExerciseLibraryViewModel(it) }
    }
}

@Composable
fun ExerciseLibraryRoute(container: AppContainer, navController: NavController, initialGroup: String) {
    val viewModel: ExerciseLibraryViewModel = viewModel(factory = ExerciseLibraryViewModel.Factory)
    val filtered by viewModel.filtered.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val group by viewModel.selectedGroup.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedInit(initialGroup) { viewModel.setGroup(initialGroup) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Exercise library",
            subtitle = "${filtered.size} exercises",
            onBack = { navController.popBackStack() },
            actions = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .clickable { showAddDialog = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add exercise", tint = Lime, modifier = Modifier.size(20.dp))
                }
            },
        )

        RepublicTextField(
            value = query,
            onValueChange = { viewModel.setQuery(it) },
            label = "Search exercises",
            placeholder = "Bench press, squat, mobility…",
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(text = "All", selected = group == "All", onClick = { viewModel.setGroup("All") })
            muscleGroups.forEach { muscle ->
                Chip(text = muscle, selected = group == muscle, onClick = { viewModel.setGroup(muscle) })
            }
        }

        Spacer(Modifier.height(14.dp))
        if (filtered.isEmpty()) {
            RepublicCard(modifier = Modifier.fillMaxWidth()) {
                Text("No exercises match", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Try another search or add a custom exercise.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            filtered.forEach { exercise ->
                RepublicCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { navController.navigate(Routes.exercise(exercise.id)) },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    exercise.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (exercise.isCustom) {
                                    Spacer(Modifier.width(6.dp))
                                    LimeTag("Custom")
                                }
                            }
                            Text(
                                "${exercise.muscleGroup} · ${exercise.equipment} · ${exercise.difficulty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showAddDialog) {
        AddExerciseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, muscle, equipment, instructions ->
                viewModel.addCustom(name, muscle, equipment, "Beginner", instructions)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf(muscleGroups.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add custom exercise", color = TextPrimary) },
        text = {
            Column {
                RepublicTextField(value = name, onValueChange = { name = it }, label = "Name")
                Spacer(Modifier.height(10.dp))
                RepublicTextField(value = equipment, onValueChange = { equipment = it }, label = "Equipment")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    muscleGroups.forEach { option ->
                        Chip(text = option, selected = muscle == option, onClick = { muscle = option })
                    }
                }
                Spacer(Modifier.height(10.dp))
                RepublicTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = "Instructions",
                    singleLine = false,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, muscle, equipment.ifBlank { "Other" }, instructions) }) {
                Text("Save", color = Lime)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}

@Composable
private fun LaunchedInit(key: Any, action: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(key) { action() }
}

@Composable
fun ExerciseDetailRoute(container: AppContainer, navController: NavController, exerciseId: Long) {
    val viewModel: ExerciseDetailViewModel = viewModel(
        factory = containerFactory { ExerciseDetailViewModel(it, exerciseId) },
    )
    val exercise by viewModel.exercise.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val recentSets by viewModel.recentSets.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = exercise?.name ?: "Exercise",
            subtitle = exercise?.let { "${it.muscleGroup} · ${it.equipment}" },
            onBack = { navController.popBackStack() },
        )

        val current = exercise
        if (current == null) {
            Text("Loading…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LimeTag(current.difficulty)
            LimeTag(current.equipment, color = com.republic.app.ui.theme.OxygenBlue)
            if (current.isCustom) LimeTag("Custom")
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("How to perform", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            current.instructions.split("\n").filter { it.isNotBlank() }.forEachIndexed { index, step ->
                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        "${index + 1}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Lime,
                        modifier = Modifier.width(18.dp),
                    )
                    Text(step, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
            if (current.tips.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Tip: ${current.tips}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("Your records", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            if (records.isEmpty()) {
                Text(
                    "No personal records yet. Complete a set to set your first record.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else {
                records.sortedBy { it.kind }.forEach { record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            when (record.kind) {
                                "MAX_REPS" -> "Most reps in a set"
                                "MAX_VOLUME" -> "Best set volume"
                                else -> "Heaviest set"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (record.kind == "MAX_REPS") "${record.value.toInt()} reps"
                            else "${com.republic.app.ui.common.formatInt(record.value.toInt())} kg",
                            style = MaterialTheme.typography.titleSmall,
                            color = Lime,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("Recent sets", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            if (recentSets.isEmpty()) {
                Text("No logged sets yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            } else {
                recentSets.take(8).forEach { set ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            com.republic.app.ui.common.formatDate(set.completedAt ?: System.currentTimeMillis()),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            modifier = Modifier.width(70.dp),
                        )
                        Text(
                            "${set.reps} reps × ${com.republic.app.ui.common.formatDecimal(set.weightKg, 1)} kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (set.completed) "done" else "planned",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (set.completed) Lime else TextTertiary,
                        )
                    }
                }
            }
        }

        if (current.isCustom) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = "Delete custom exercise",
                onClick = {
                    viewModel.delete { navController.popBackStack() }
                },
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

class ExerciseDetailViewModel(private val container: AppContainer, private val exerciseId: Long) : ViewModel() {
    private val workouts = container.workoutRepository

    val exercise: StateFlow<ExerciseEntity?> = workouts.observeExercise(exerciseId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val records: StateFlow<List<com.republic.app.data.db.PersonalRecordEntity>> = workouts.personalRecords
        .map { list -> list.filter { it.exerciseId == exerciseId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _recentSets = MutableStateFlow<List<com.republic.app.data.db.WorkoutSetEntity>>(emptyList())
    val recentSets: StateFlow<List<com.republic.app.data.db.WorkoutSetEntity>> = _recentSets

    init {
        viewModelScope.launch { _recentSets.value = workouts.recentSets(exerciseId) }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            workouts.deleteCustomExercise(exerciseId)
            onDone()
        }
    }
}
