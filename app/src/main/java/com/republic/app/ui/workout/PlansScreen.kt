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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.republic.app.data.db.TrainingPlanEntity
import com.republic.app.data.repo.DayWithExercises
import com.republic.app.data.repo.PlanWithDays
import com.republic.app.data.repo.StartExercise
import com.republic.app.ui.Routes
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.plural
import com.republic.app.ui.components.Chip
import com.republic.app.ui.components.EmptyStateCard
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PillTabs
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicTextField
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.SectionHeader
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Amber
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlansViewModel(private val container: AppContainer) : ViewModel() {
    private val plans = container.planRepository
    val plansState: StateFlow<List<PlanWithDays>> = plans.plans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createPlan(name: String, description: String, level: String, daysPerWeek: Int, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            onCreated(plans.createPlan(name, description, level, daysPerWeek))
        }
    }

    fun deletePlan(id: Long) {
        viewModelScope.launch { plans.deletePlan(id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { PlansViewModel(it) }
    }
}

@Composable
fun PlansRoute(container: AppContainer, navController: NavController) {
    val viewModel: PlansViewModel = viewModel(factory = PlansViewModel.Factory)
    val plans by viewModel.plansState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Training plans",
            subtitle = "Templates you can copy and edit",
            onBack = { navController.popBackStack() },
            actions = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .clickable { showCreate = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New plan", tint = Lime, modifier = Modifier.size(20.dp))
                }
            },
        )

        PillTabs(options = listOf("Templates", "My plans"), selectedIndex = tab, onSelect = { tab = it })
        Spacer(Modifier.height(14.dp))

        val templates = plans.filter { it.plan.isTemplate }
        val mine = plans.filter { !it.plan.isTemplate }

        if (tab == 0) {
            templates.forEach { plan ->
                PlanCard(plan = plan, onClick = { navController.navigate(Routes.plan(plan.plan.id)) })
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(6.dp))
            SurfaceInfo("Plans include rest between sessions. Rest days are part of the plan — more is not better.")
        } else {
            if (mine.isEmpty()) {
                EmptyStateCard(
                    title = "No plans of your own",
                    message = "Copy a template or create an empty plan, then edit the days and exercises.",
                    actionLabel = "Create a plan",
                    onAction = { showCreate = true },
                )
            } else {
                mine.forEach { plan ->
                    PlanCard(
                        plan = plan,
                        onClick = { navController.navigate(Routes.plan(plan.plan.id)) },
                        onDelete = { viewModel.deletePlan(plan.plan.id) },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = "Create plan",
                onClick = { showCreate = true },
                icon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showCreate) {
        CreatePlanDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, description, level, days ->
                viewModel.createPlan(name, description, level, days) { id ->
                    showCreate = false
                    navController.navigate(Routes.plan(id))
                }
            },
        )
    }
}

@Composable
private fun PlanCard(plan: PlanWithDays, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    RepublicCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.Timer, tint = if (plan.plan.isTemplate) Lime else Amber, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(plan.plan.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "${plural(plan.plan.daysPerWeek, "day")} per week · ${plan.plan.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete plan", tint = TextTertiary, modifier = Modifier.size(16.dp))
                }
            } else {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }
        if (plan.plan.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(plan.plan.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (plan.days.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                plan.days.joinToString(" · ") { it.day.title },
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun CreatePlanDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("Beginner") }
    var days by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("New training plan", color = TextPrimary) },
        text = {
            Column {
                RepublicTextField(value = name, onValueChange = { name = it }, label = "Plan name")
                Spacer(Modifier.height(10.dp))
                RepublicTextField(value = description, onValueChange = { description = it }, label = "Short description")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Beginner", "Intermediate", "Advanced").forEach { option ->
                        Chip(text = option, selected = level == option, onClick = { level = option })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Days per week", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { option ->
                        Chip(text = "$option", selected = days == option, onClick = { days = option })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name, description, level, days) }) {
                Text("Create", color = Lime)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } },
    )
}

class PlanDetailViewModel(private val container: AppContainer, private val planId: Long) : ViewModel() {
    private val plans = container.planRepository
    private val workouts = container.workoutRepository

    val planState: StateFlow<TrainingPlanEntity?> = plans.observePlan(planId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val detail: StateFlow<PlanWithDays?> = plans.plans
        .map { list -> list.firstOrNull { it.plan.id == planId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun copyToMine(onCopied: (Long) -> Unit) {
        viewModelScope.launch { onCopied(plans.copyAsMyPlan(planId)) }
    }

    fun deletePlan(onDeleted: () -> Unit) {
        viewModelScope.launch {
            plans.deletePlan(planId)
            onDeleted()
        }
    }

    fun rename(name: String, description: String) {
        viewModelScope.launch {
            planState.value?.let { plans.updatePlan(it.copy(name = name, description = description)) }
        }
    }

    fun addDay(title: String, focus: String) {
        viewModelScope.launch { plans.addDay(planId, title, focus) }
    }

    fun deleteDay(dayId: Long) {
        viewModelScope.launch { plans.deleteDay(dayId) }
    }

    fun addExercise(dayId: Long, name: String, sets: Int, reps: String) {
        viewModelScope.launch { plans.addExercise(dayId, name, sets, reps) }
    }

    fun removeExercise(id: Long) {
        viewModelScope.launch { plans.removeExercise(id) }
    }

    fun startDay(day: DayWithExercises, planName: String, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val items = day.exercises.map { exercise ->
                StartExercise(
                    exerciseId = 0L,
                    name = exercise.exerciseName,
                    sets = exercise.sets,
                    reps = exercise.reps.filter { it.isDigit() }.take(2).toIntOrNull() ?: 10,
                )
            }
            onReady(workouts.startSession("${planName} · ${day.day.title}", null, items))
        }
    }

    companion object {
        fun factory(planId: Long): ViewModelProvider.Factory =
            containerFactory { PlanDetailViewModel(it, planId) }
    }
}

@Composable
fun PlanDetailRoute(container: AppContainer, navController: NavController, planId: Long) {
    val viewModel: PlanDetailViewModel = viewModel(factory = PlanDetailViewModel.factory(planId))
    val plan by viewModel.planState.collectAsStateWithLifecycle()
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    var showAddDay by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var addExerciseDayId by remember { mutableStateOf<Long?>(null) }

    val current = plan ?: return
    val editable = !current.isTemplate

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = current.name,
            subtitle = "${plural(current.daysPerWeek, "day")} per week · ${current.level}",
            onBack = { navController.popBackStack() },
            actions = {
                if (editable) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SurfaceRaised)
                            .clickable { showRename = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Rename", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SurfaceRaised)
                            .clickable { showDelete = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
        )

        if (current.description.isNotBlank()) {
            RepublicCard(modifier = Modifier.fillMaxWidth()) {
                Text(current.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
        }

        if (current.isTemplate) {
            PrimaryButton(
                text = "Copy to my plans",
                onClick = { viewModel.copyToMine { id -> navController.navigate(Routes.plan(id)) } },
                icon = Icons.Rounded.ContentCopy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
        }

        detail?.days?.forEach { day ->
            RepublicCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(day.day.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(day.day.focus, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                    if (editable) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.deleteDay(day.day.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete day", tint = TextTertiary, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (day.exercises.isEmpty()) {
                    Text("No exercises yet", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                } else {
                    day.exercises.forEach { exercise ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                exercise.exerciseName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${exercise.sets} × ${exercise.reps}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            if (editable) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.removeExercise(exercise.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove exercise", tint = TextTertiary, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Start",
                        onClick = { viewModel.startDay(day, current.name) { id -> navController.navigate(Routes.session(id)) } },
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f),
                    )
                    if (editable) {
                        PrimaryButton(
                            text = "Add exercise",
                            onClick = { addExerciseDayId = day.day.id },
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (editable) {
            PrimaryButton(
                text = "Add training day",
                onClick = { showAddDay = true },
                icon = Icons.Rounded.Add,
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }
        SurfaceInfo("Keep at least one rest day between hard sessions. Progress comes from recovery as well as training.")
        Spacer(Modifier.height(24.dp))
    }

    if (showAddDay) {
        var title by remember { mutableStateOf("") }
        var focus by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDay = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add training day", color = TextPrimary) },
            text = {
                Column {
                    RepublicTextField(value = title, onValueChange = { title = it }, label = "Day title", placeholder = "Day 4 · Push")
                    Spacer(Modifier.height(8.dp))
                    RepublicTextField(value = focus, onValueChange = { focus = it }, label = "Focus", placeholder = "Chest · Shoulders")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addDay(title, focus.ifBlank { "General" })
                        showAddDay = false
                    }
                }) { Text("Add", color = Lime) }
            },
            dismissButton = { TextButton(onClick = { showAddDay = false }) { Text("Cancel", color = TextSecondary) } },
        )
    }

    if (addExerciseDayId != null) {
        var name by remember { mutableStateOf("") }
        var sets by remember { mutableIntStateOf(3) }
        var reps by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { addExerciseDayId = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add exercise", color = TextPrimary) },
            text = {
                Column {
                    RepublicTextField(value = name, onValueChange = { name = it }, label = "Exercise name")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { option ->
                            Chip(text = "$option sets", selected = sets == option, onClick = { sets = option })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RepublicTextField(value = reps, onValueChange = { reps = it }, label = "Reps", placeholder = "10")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val dayId = addExerciseDayId
                    if (dayId != null && name.isNotBlank()) {
                        viewModel.addExercise(dayId, name, sets, reps.ifBlank { "10" })
                        addExerciseDayId = null
                    }
                }) { Text("Add", color = Lime) }
            },
            dismissButton = { TextButton(onClick = { addExerciseDayId = null }) { Text("Cancel", color = TextSecondary) } },
        )
    }

    if (showRename) {
        var name by remember { mutableStateOf(current.name) }
        var description by remember { mutableStateOf(current.description) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit plan", color = TextPrimary) },
            text = {
                Column {
                    RepublicTextField(value = name, onValueChange = { name = it }, label = "Name")
                    Spacer(Modifier.height(8.dp))
                    RepublicTextField(value = description, onValueChange = { description = it }, label = "Description", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.rename(name, description)
                        showRename = false
                    }
                }) { Text("Save", color = Lime) }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel", color = TextSecondary) } },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete plan?", color = TextPrimary) },
            text = { Text("The plan and its days will be removed from this phone.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.deletePlan { navController.popBackStack() }
                }) { Text("Delete", color = com.republic.app.ui.theme.HeartRed) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel", color = TextSecondary) } },
        )
    }
}
