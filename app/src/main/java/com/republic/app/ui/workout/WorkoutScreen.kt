package com.republic.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.RoutineEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.db.WorkoutSetEntity
import com.republic.app.ui.Routes
import com.republic.app.ui.common.formatDate
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatRelative
import com.republic.app.ui.common.plural
import com.republic.app.ui.components.EmptyStateCard
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PillTabs
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.SectionHeader
import com.republic.app.ui.components.UnavailableNote
import com.republic.app.ui.theme.Amber
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SleepBlue
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import kotlin.math.roundToInt

@Composable
fun WorkoutRoute(container: AppContainer, navController: NavController) {
    val viewModel: WorkoutViewModel = viewModel(factory = WorkoutViewModel.Factory)
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val routineExercises by viewModel.routineExercises.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val plans by viewModel.plansState.collectAsStateWithLifecycle()
    val records by viewModel.personalRecords.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val startWorkout: () -> Unit = {
        viewModel.startQuick { id -> navController.navigate(Routes.session(id)) }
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
                .padding(top = 10.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Workout", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .clickable { navController.navigate(Routes.STATISTICS) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.BarChart, contentDescription = "Statistics", tint = Lime, modifier = Modifier.size(19.dp))
            }
        }

        PillTabs(options = listOf("Browse", "My plans", "History"), selectedIndex = tab, onSelect = { tab = it })
        Spacer(Modifier.height(16.dp))

        when (tab) {
            0 -> BrowseTab(
                routines = routines,
                routineExercises = routineExercises,
                plans = plans,
                exercisesCount = exercises.size,
                onStartQuick = startWorkout,
                onCreateRoutine = { navController.navigate(Routes.ROUTINE_NEW) },
                onOpenLibrary = { group -> navController.navigate(Routes.exerciseLibrary(group)) },
                onStartRoutine = { id -> viewModel.startRoutine(id) { sessionId -> navController.navigate(Routes.session(sessionId)) } },
                onEditRoutine = { id -> navController.navigate(Routes.routine(id)) },
                onOpenPlans = { navController.navigate(Routes.PLANS) },
            )
            1 -> MyPlansTab(
                routines = routines,
                routineExercises = routineExercises,
                onStart = { id -> viewModel.startRoutine(id) { sessionId -> navController.navigate(Routes.session(sessionId)) } },
                onEdit = { id -> navController.navigate(Routes.routine(id)) },
                onDelete = { id -> viewModel.deleteRoutine(id) },
                onCreate = { navController.navigate(Routes.ROUTINE_NEW) },
                onOpenTemplates = { navController.navigate(Routes.PLANS) },
            )
            else -> HistoryTab(
                sessions = history,
                onOpenSession = { id -> navController.navigate(Routes.session(id)) },
                onLoadSets = { sessionId -> viewModel.setsFor(sessionId) },
                onStartWorkout = startWorkout,
            )
        }

        if (records.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionHeader(title = "Personal records", actionLabel = "Statistics", onAction = { navController.navigate(Routes.STATISTICS) })
            Spacer(Modifier.height(10.dp))
            RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                records.take(3).forEach { record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            record.exerciseName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when (record.kind) {
                                "MAX_REPS" -> "${record.value.roundToInt()} reps"
                                "MAX_VOLUME" -> "${formatInt(record.value.roundToInt())} kg set"
                                else -> "${formatInt(record.value.roundToInt())} kg"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Lime,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BrowseTab(
    routines: List<RoutineEntity>,
    routineExercises: List<com.republic.app.data.db.RoutineExerciseEntity>,
    plans: List<com.republic.app.data.repo.PlanWithDays>,
    exercisesCount: Int,
    onStartQuick: () -> Unit,
    onCreateRoutine: () -> Unit,
    onOpenLibrary: (String) -> Unit,
    onStartRoutine: (Long) -> Unit,
    onEditRoutine: (Long) -> Unit,
    onOpenPlans: () -> Unit,
) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Quick start", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "Open a session and log your sets as you train.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(text = "Start empty workout", onClick = onStartQuick, icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth())
    }

    Spacer(Modifier.height(16.dp))
    SectionHeader(title = "Exercise library", actionLabel = "See all", onAction = { onOpenLibrary("All") })
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CategoryTile("Strength", Icons.Rounded.FitnessCenter, Lime, Modifier.weight(1f)) { onOpenLibrary("Chest") }
        CategoryTile("Cardio", Icons.Rounded.DirectionsRun, Amber, Modifier.weight(1f)) { onOpenLibrary("Cardio") }
        CategoryTile("Mobility", Icons.Rounded.SelfImprovement, SleepBlue, Modifier.weight(1f)) { onOpenLibrary("Mobility") }
        CategoryTile("Core", Icons.Rounded.Spa, Color(0xFF9B8CFF), Modifier.weight(1f)) { onOpenLibrary("Core") }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "$exercisesCount exercises with instructions, muscle groups and equipment.",
        style = MaterialTheme.typography.labelSmall,
        color = TextTertiary,
    )

    Spacer(Modifier.height(16.dp))
    SectionHeader(title = "My routines", actionLabel = "Create", onAction = onCreateRoutine)
    Spacer(Modifier.height(10.dp))
    if (routines.isEmpty()) {
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("No saved routines yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Build a routine once and start it in one tap.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(text = "Create routine", onClick = onCreateRoutine, icon = Icons.Rounded.Add, modifier = Modifier.fillMaxWidth())
        }
    } else {
        routines.take(3).forEach { routine ->
            RoutineCard(
                routine = routine,
                exerciseCount = routineExercises.count { it.routineId == routine.id },
                onStart = { onStartRoutine(routine.id) },
                onEdit = { onEditRoutine(routine.id) },
            )
            Spacer(Modifier.height(10.dp))
        }
    }

    Spacer(Modifier.height(8.dp))
    SectionHeader(title = "Training plans", actionLabel = "All plans", onAction = onOpenPlans)
    Spacer(Modifier.height(10.dp))
    plans.filter { it.plan.isTemplate }.take(2).forEach { plan ->
        RepublicCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenPlans) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Rounded.Timer, tint = Lime)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(plan.plan.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "${plan.plan.daysPerWeek} days per week · ${plan.plan.level}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun CategoryTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceRaised)
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}

@Composable
fun RoutineCard(
    routine: RoutineEntity,
    exerciseCount: Int,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(routine.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${plural(exerciseCount, "exercise")} · ${routine.focus}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (onDelete != null) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = TextTertiary,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() }
                        .padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(text = "Start", onClick = onStart, icon = Icons.Rounded.PlayArrow, modifier = Modifier.weight(1f))
            PrimaryButton(text = "Edit", onClick = onEdit, icon = Icons.Rounded.Edit, filled = false, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MyPlansTab(
    routines: List<RoutineEntity>,
    routineExercises: List<com.republic.app.data.db.RoutineExerciseEntity>,
    onStart: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onCreate: () -> Unit,
    onOpenTemplates: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton(text = "New routine", onClick = onCreate, icon = Icons.Rounded.Add, modifier = Modifier.weight(1f))
        PrimaryButton(text = "Templates", onClick = onOpenTemplates, filled = false, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(14.dp))
    if (routines.isEmpty()) {
        EmptyStateCard(
            title = "No routines yet",
            message = "Create a routine from the exercise library, or copy a training plan template and edit it.",
            actionLabel = "Browse plans",
            onAction = onOpenTemplates,
        )
    } else {
        routines.forEach { routine ->
            RoutineCard(
                routine = routine,
                exerciseCount = routineExercises.count { it.routineId == routine.id },
                onStart = { onStart(routine.id) },
                onEdit = { onEdit(routine.id) },
                onDelete = { onDelete(routine.id) },
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HistoryTab(
    sessions: List<WorkoutSessionEntity>,
    onOpenSession: (Long) -> Unit,
    onLoadSets: suspend (Long) -> List<WorkoutSetEntity>,
    onStartWorkout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var setsCache by remember { mutableStateOf<Map<Long, List<WorkoutSetEntity>>>(emptyMap()) }

    if (sessions.isEmpty()) {
        EmptyStateCard(
            title = "No completed workouts",
            message = "Finish a workout and it will appear here with sets, volume and personal records.",
            actionLabel = "Start a workout",
            onAction = onStartWorkout,
        )
        return
    }

    Text(
        "${plural(sessions.size, "workout")} logged",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
    )
    Spacer(Modifier.height(10.dp))

    sessions.forEach { session ->
        val expanded = expandedId == session.id
        RepublicCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                expandedId = if (expanded) null else session.id
                if (!expanded) {
                    scope.launch { setsCache = setsCache + (session.id to onLoadSets(session.id)) }
                }
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Rounded.DumbbellPlaceholder, tint = Lime)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(session.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatDate(session.startedAt)} · ${formatRelative(session.startedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${formatInt(session.totalVolumeKg.roundToInt())} kg", style = MaterialTheme.typography.titleSmall, color = Lime)
                    Text(plural(session.totalSets, "set"), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
            if (expanded) {
                Spacer(Modifier.height(12.dp))
                val sets = setsCache[session.id].orEmpty()
                if (sets.isEmpty()) {
                    UnavailableNote("No sets recorded in this session")
                } else {
                    val grouped = sets.filter { it.completed }.groupBy { it.exerciseName }
                    if (grouped.isEmpty()) {
                        UnavailableNote("No completed sets")
                    } else {
                        grouped.forEach { (name, exerciseSets) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(name, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    exerciseSets.joinToString(" · ") { "${it.reps}×${formatInt(it.weightKg.roundToInt())}kg" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton(text = "Open session", onClick = { onOpenSession(session.id) }, filled = false, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

private val Icons.Rounded.DumbbellPlaceholder: ImageVector
    get() = Icons.Rounded.FitnessCenter
