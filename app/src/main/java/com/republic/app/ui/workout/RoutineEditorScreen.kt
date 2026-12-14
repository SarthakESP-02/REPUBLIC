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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.ExerciseEntity
import com.republic.app.data.repo.StartExercise
import com.republic.app.ui.Routes
import com.republic.app.ui.components.Chip
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicTextField
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.Stepper
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineDraftItem(
    val exerciseId: Long,
    val name: String,
    val sets: Int,
    val reps: Int,
)

class RoutineEditorViewModel(private val container: AppContainer, private val routineId: Long?) : ViewModel() {
    private val workouts = container.workoutRepository

    val exercises: StateFlow<List<ExerciseEntity>> = workouts.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var name = MutableStateFlow("")
        private set
    var focus = MutableStateFlow("Full body")
        private set
    var notes = MutableStateFlow("")
        private set
    val items = MutableStateFlow<List<RoutineDraftItem>>(emptyList())
    private val _savedId = MutableStateFlow<Long?>(null)
    val savedId: StateFlow<Long?> = _savedId
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        if (routineId != null) {
            viewModelScope.launch {
                val (routine, routineExercises) = workouts.routineDetail(routineId)
                routine?.let {
                    name.value = it.name
                    focus.value = it.focus
                    notes.value = it.notes
                }
                items.value = routineExercises.map {
                    RoutineDraftItem(it.exerciseId, it.exerciseName, it.targetSets, it.targetReps)
                }
            }
        }
    }

    fun setName(value: String) {
        name.value = value
    }

    fun setFocus(value: String) {
        focus.value = value
    }

    fun addExercise(exercise: ExerciseEntity) {
        if (items.value.any { it.exerciseId == exercise.id && exercise.id != 0L }) return
        items.value = items.value + RoutineDraftItem(exercise.id, exercise.name, 3, 10)
    }

    fun remove(index: Int) {
        items.value = items.value.filterIndexed { i, _ -> i != index }
    }

    fun changeSets(index: Int, delta: Int) {
        items.value = items.value.mapIndexed { i, item ->
            if (i == index) item.copy(sets = (item.sets + delta).coerceIn(1, 10)) else item
        }
    }

    fun changeReps(index: Int, delta: Int) {
        items.value = items.value.mapIndexed { i, item ->
            if (i == index) item.copy(reps = (item.reps + delta).coerceIn(1, 50)) else item
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        if (name.value.isBlank()) {
            _error.value = "Give your routine a name."
            return
        }
        if (items.value.isEmpty()) {
            _error.value = "Add at least one exercise."
            return
        }
        viewModelScope.launch {
            val id = workouts.saveRoutine(
                routineId = routineId,
                name = name.value,
                focus = focus.value,
                notes = notes.value,
                items = items.value.map { StartExercise(it.exerciseId, it.name, it.sets, it.reps) },
            )
            _savedId.value = id
            onSaved(id)
        }
    }

    companion object {
        fun factory(routineId: Long?): ViewModelProvider.Factory =
            containerFactory { RoutineEditorViewModel(it, routineId) }
    }
}

private val focusOptions = listOf("Full body", "Upper", "Lower", "Push", "Pull", "Legs", "Mobility")

@Composable
fun RoutineEditorRoute(container: AppContainer, navController: NavController, routineId: Long?) {
    val viewModel: RoutineEditorViewModel = viewModel(factory = RoutineEditorViewModel.factory(routineId))
    val name by viewModel.name.collectAsStateWithLifecycle()
    val focus by viewModel.focus.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = if (routineId == null) "New routine" else "Edit routine",
            subtitle = "${items.size} exercises",
            onBack = { navController.popBackStack() },
        )

        RepublicTextField(value = name, onValueChange = { viewModel.setName(it) }, label = "Routine name", placeholder = "Push day, Full body A…")
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            focusOptions.forEach { option ->
                Chip(text = option, selected = focus == option, onClick = { viewModel.setFocus(option) })
            }
        }

        Spacer(Modifier.height(14.dp))
        if (items.isEmpty()) {
            RepublicCard(modifier = Modifier.fillMaxWidth()) {
                Text("No exercises yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Add exercises from the library and set your targets.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            items.forEachIndexed { index, item ->
                RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(SurfaceRaised)
                                .clickable { viewModel.remove(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = TextSecondary, modifier = Modifier.size(15.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Stepper(
                            value = "${item.sets}",
                            label = "Sets",
                            onDecrease = { viewModel.changeSets(index, -1) },
                            onIncrease = { viewModel.changeSets(index, 1) },
                            modifier = Modifier.weight(1f),
                        )
                        Stepper(
                            value = "${item.reps}",
                            label = "Reps",
                            onDecrease = { viewModel.changeReps(index, -1) },
                            onIncrease = { viewModel.changeReps(index, 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        PrimaryButton(
            text = "Add exercise",
            onClick = { showPicker = true },
            icon = Icons.Rounded.Add,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = com.republic.app.ui.theme.Amber)
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = "Save routine",
            onClick = {
                viewModel.save { saved ->
                    if (saved > 0) {
                        navController.navigate(Routes.WORKOUT) {
                            popUpTo(Routes.WORKOUT) { inclusive = true }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        SurfaceInfo("Routines are stored on this phone. You can edit or delete them at any time.")
        Spacer(Modifier.height(24.dp))
    }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Add exercise", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                RepublicTextField(value = search, onValueChange = { search = it }, label = "Search")
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    exercises.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }
                        .forEach { exercise ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.addExercise(exercise)
                                        showPicker = false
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
