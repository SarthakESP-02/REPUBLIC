package com.republic.app.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.ImportedWorkoutEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.health.HealthAvailability
import com.republic.app.data.prefs.DashboardWidget
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.Routes
import com.republic.app.ui.common.fillDays
import com.republic.app.ui.common.formatDateTime
import com.republic.app.ui.common.formatDistance
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatRelative
import com.republic.app.ui.common.formatSleepDuration
import com.republic.app.ui.common.hasAnyData
import com.republic.app.ui.common.sleepQualityLabel
import com.republic.app.ui.common.sleepScore
import com.republic.app.ui.common.sumSteps
import com.republic.app.ui.common.weekdayLabels
import com.republic.app.ui.components.BarSparkline
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.MetricTile
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.ProgressRing
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicLogoMark
import com.republic.app.ui.components.SectionHeader
import com.republic.app.ui.components.SleepStageBar
import com.republic.app.ui.components.UnavailableNote
import com.republic.app.ui.theme.Amber
import com.republic.app.ui.theme.HeartRed
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.OxygenBlue
import com.republic.app.ui.theme.SleepBlue
import com.republic.app.ui.theme.SleepDeep
import com.republic.app.ui.theme.SleepRem
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun HomeRoute(container: AppContainer, navController: NavController) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val sessions by viewModel.recentSessions.collectAsStateWithLifecycle()
    val imported by viewModel.recentImported.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val granted by viewModel.permissionsGranted.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()

    val filledDays = remember(days) { days.fillDays(7) }
    val today = remember(days) { days.firstOrNull { it.date == LocalDate.now().toString() } }
    val lastWithSleep = remember(days) { days.lastOrNull { it.sleepMinutes != null } }
    val healthDays = remember(days) { days }

    HomeScreenContent(
        prefs = prefs,
        today = today,
        days = filledDays,
        allDays = healthDays,
        lastSleepDay = lastWithSleep,
        sessions = sessions,
        imported = imported,
        syncing = syncing,
        availability = availability,
        permissionsGranted = granted,
        syncError = syncError,
        onSync = viewModel::syncNow,
        onStartWorkout = {
            viewModel.startWorkout { sessionId -> navController.navigate(Routes.session(sessionId)) }
        },
        onOpenDashboardSetup = { navController.navigate(Routes.DASHBOARD_SETUP) },
        onOpenSync = { navController.navigate(Routes.HEALTH_CONNECT) },
        onOpenHistory = { navController.navigate(Routes.WORKOUT) },
        onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
        onOpenHealth = { navController.navigate(Routes.HEALTH) },
    )
}

@Composable
private fun HomeScreenContent(
    prefs: UserPreferences,
    today: DailyActivityEntity?,
    days: List<DailyActivityEntity>,
    allDays: List<DailyActivityEntity>,
    lastSleepDay: DailyActivityEntity?,
    sessions: List<WorkoutSessionEntity>,
    imported: List<ImportedWorkoutEntity>,
    syncing: Boolean,
    availability: HealthAvailability,
    permissionsGranted: Boolean,
    syncError: String?,
    onSync: () -> Unit,
    onStartWorkout: () -> Unit,
    onOpenDashboardSetup: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenHealth: () -> Unit,
) {
    val steps = today?.steps
    val stepGoal = prefs.stepGoal.coerceAtLeast(1000)
    val weekSteps = days.sumSteps()
    val score = sleepScore(allDays, prefs.sleepGoalMinutes)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RepublicLogoMark(size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "REPUBLIC",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .clickable { onOpenDashboardSetup() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Customise dashboard", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .clickable { onOpenSync() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (permissionsGranted) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                    contentDescription = "Sync status",
                    tint = if (permissionsGranted) Lime else TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Keep going.", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        Text(
            if (steps != null) "${prefs.name}, you have logged ${formatInt(steps)} steps today."
            else "Welcome back, ${prefs.name}. Let's get moving.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Spacer(Modifier.height(16.dp))
        val widgetList = prefs.widgetOrder
            .mapNotNull { DashboardWidget.fromKey(it) }
            .filter { it.key !in prefs.hiddenWidgets }

        var index = 0
        while (index < widgetList.size) {
            val widget = widgetList[index]
            when (widget) {
                DashboardWidget.STEPS, DashboardWidget.SLEEP, DashboardWidget.RECENT_WORKOUT,
                DashboardWidget.WEEKLY_ACTIVITY, DashboardWidget.SYNC_STATUS,
                -> {
                    HomeWidgetSlot(
                        widget = widget,
                        today = today,
                        steps = steps,
                        stepGoal = stepGoal,
                        weekSteps = weekSteps,
                        days = days,
                        lastSleepDay = lastSleepDay,
                        sleepScoreValue = score,
                        prefs = prefs,
                        sessions = sessions,
                        imported = imported,
                        syncing = syncing,
                        availability = availability,
                        permissionsGranted = permissionsGranted,
                        syncError = syncError,
                        onSync = onSync,
                        onStartWorkout = onStartWorkout,
                        onOpenSync = onOpenSync,
                        onOpenHistory = onOpenHistory,
                        onOpenActivity = onOpenActivity,
                        onOpenHealth = onOpenHealth,
                    )
                    index++
                }

                else -> {
                    val next = widgetList.getOrNull(index + 1)
                    val compactNext = next != null && next !in setOf(
                        DashboardWidget.STEPS, DashboardWidget.SLEEP, DashboardWidget.RECENT_WORKOUT,
                        DashboardWidget.WEEKLY_ACTIVITY, DashboardWidget.SYNC_STATUS,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.weight(1f)) {
                            HomeWidgetSlot(
                                widget = widget,
                                today = today,
                                steps = steps,
                                stepGoal = stepGoal,
                                weekSteps = weekSteps,
                                days = days,
                                lastSleepDay = lastSleepDay,
                                sleepScoreValue = score,
                                prefs = prefs,
                                sessions = sessions,
                                imported = imported,
                                syncing = syncing,
                                availability = availability,
                                permissionsGranted = permissionsGranted,
                                syncError = syncError,
                                onSync = onSync,
                                onStartWorkout = onStartWorkout,
                                onOpenSync = onOpenSync,
                                onOpenHistory = onOpenHistory,
                                onOpenActivity = onOpenActivity,
                                onOpenHealth = onOpenHealth,
                            )
                        }
                        if (compactNext && next != null) {
                            Box(Modifier.weight(1f)) {
                                HomeWidgetSlot(
                                    widget = next,
                                    today = today,
                                    steps = steps,
                                    stepGoal = stepGoal,
                                    weekSteps = weekSteps,
                                    days = days,
                                    lastSleepDay = lastSleepDay,
                                    sleepScoreValue = score,
                                    prefs = prefs,
                                    sessions = sessions,
                                    imported = imported,
                                    syncing = syncing,
                                    availability = availability,
                                    permissionsGranted = permissionsGranted,
                                    syncError = syncError,
                                    onSync = onSync,
                                    onStartWorkout = onStartWorkout,
                                    onOpenSync = onOpenSync,
                                    onOpenHistory = onOpenHistory,
                                    onOpenActivity = onOpenActivity,
                                    onOpenHealth = onOpenHealth,
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    index += if (compactNext) 2 else 1
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Health data comes from your connected sources. Missing values stay empty — nothing is invented.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun HomeWidgetSlot(
    widget: DashboardWidget,
    today: DailyActivityEntity?,
    steps: Long?,
    stepGoal: Int,
    weekSteps: Long?,
    days: List<DailyActivityEntity>,
    lastSleepDay: DailyActivityEntity?,
    sleepScoreValue: Int?,
    prefs: UserPreferences,
    sessions: List<WorkoutSessionEntity>,
    imported: List<ImportedWorkoutEntity>,
    syncing: Boolean,
    availability: HealthAvailability,
    permissionsGranted: Boolean,
    syncError: String?,
    onSync: () -> Unit,
    onStartWorkout: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenHealth: () -> Unit,
) {
    when (widget) {
        DashboardWidget.STEPS -> StepsCard(steps, stepGoal, weekSteps)
        DashboardWidget.HEART_RATE -> {
            val value = today?.heartRateAvg
            MetricTile(
                icon = Icons.Rounded.Favorite,
                value = if (value != null) "$value bpm" else "—",
                label = "Heart rate",
                tint = HeartRed,
                caption = when {
                    value == null -> "No readings yet"
                    today?.restingHeartRate != null -> "Resting ${today.restingHeartRate} bpm"
                    else -> "Today's average"
                },
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenHealth,
            )
        }
        DashboardWidget.CALORIES -> {
            val value = today?.activeCalories
            MetricTile(
                icon = Icons.Rounded.LocalFireDepartment,
                value = if (value != null) "${value.roundToInt()} kcal" else "—",
                label = "Active calories",
                tint = Amber,
                caption = if (value == null) "Not provided by your source" else "Burned in activity",
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenActivity,
            )
        }
        DashboardWidget.DISTANCE -> {
            val value = formatDistance(today?.distanceMeters)
            MetricTile(
                icon = Icons.Rounded.Straighten,
                value = value ?: "—",
                label = "Distance",
                tint = OxygenBlue,
                caption = if (value == null) "No distance records" else "Walk, run and ride",
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenActivity,
            )
        }
        DashboardWidget.ACTIVE_TIME -> {
            val minutes = today?.activeMinutes
            MetricTile(
                icon = Icons.Rounded.Timer,
                value = minutes?.let { "$it min" } ?: "—",
                label = "Active time",
                tint = Lime,
                caption = minutes?.let { "Goal ${prefs.activeMinutesGoal} min" } ?: "No sessions recorded",
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenActivity,
            )
        }
        DashboardWidget.SLEEP -> SleepCard(lastSleepDay, sleepScoreValue, prefs, onOpenHealth)
        DashboardWidget.RECENT_WORKOUT -> RecentWorkoutCard(sessions, imported, onStartWorkout, onOpenHistory)
        DashboardWidget.WEEKLY_ACTIVITY -> WeeklyActivityCard(days, onOpenActivity)
        DashboardWidget.SYNC_STATUS -> SyncStatusCard(
            syncing = syncing,
            availability = availability,
            permissionsGranted = permissionsGranted,
            prefs = prefs,
            syncError = syncError,
            onSync = onSync,
            onOpenSync = onOpenSync,
        )
    }
}

@Composable
private fun StepsCard(steps: Long?, goal: Int, weekSteps: Long?) {
    val progress = steps?.let { (it.toFloat() / goal).coerceIn(0f, 1f) } ?: 0f
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = progress, modifier = Modifier.size(104.dp), strokeWidth = 10.dp) {
                Icon(Icons.Rounded.DirectionsRun, contentDescription = null, tint = Lime, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (steps != null) {
                    Text(formatInt(steps), style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                    Text("of ${formatInt(goal)} steps", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    LimeTag("${(progress * 100).roundToInt()}% of goal")
                } else {
                    Text("—", style = MaterialTheme.typography.displaySmall, color = TextSecondary)
                    Text("No step data yet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    UnavailableNote("Connect Health Connect to import steps")
                }
            }
        }
        if (weekSteps != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Lime, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "${formatInt(weekSteps)} steps in the last 7 days",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SleepCard(day: DailyActivityEntity?, score: Int?, prefs: UserPreferences, onOpen: () -> Unit) {
    RepublicCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.Bedtime, tint = SleepBlue)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Sleep", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Text(
                    formatSleepDuration(day?.sleepMinutes) ?: "No sleep data",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }
            if (score != null) {
                LimeTag("${sleepQualityLabel(score)} · $score", color = if (score >= 70) Lime else Amber)
            }
        }
        if (day?.sleepMinutes != null) {
            Spacer(Modifier.height(12.dp))
            val deep = day.deepSleepMinutes
            val light = day.lightSleepMinutes
            val rem = day.remSleepMinutes
            if (deep != null && light != null && rem != null) {
                SleepStageBar(
                    deep = deep,
                    light = light,
                    rem = rem,
                    awake = day.awakeSleepMinutes ?: 0,
                    deepColor = SleepDeep,
                    lightColor = SleepBlue,
                    remColor = SleepRem,
                    awakeColor = Color.White.copy(alpha = 0.25f),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StageDot("Deep", deep, SleepDeep)
                    StageDot("Light", light, SleepBlue)
                    StageDot("REM", rem, SleepRem)
                }
            } else {
                UnavailableNote("Your source does not provide sleep stages")
            }
            Spacer(Modifier.height(8.dp))
            Row {
                if (day.sleepStart != null && day.sleepEnd != null) {
                    Text(
                        "${formatDateTime(day.sleepStart!!)} → ${formatDateTime(day.sleepEnd!!)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            UnavailableNote("Connect a source that records sleep")
        }
    }
}

@Composable
private fun StageDot(label: String, minutes: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text("$label ${minutes / 60}h ${minutes % 60}m", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun RecentWorkoutCard(
    sessions: List<WorkoutSessionEntity>,
    imported: List<ImportedWorkoutEntity>,
    onStart: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Recent workout", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(
                "History",
                style = MaterialTheme.typography.labelSmall,
                color = Lime,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Lime.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        val last = sessions.firstOrNull()
        val lastImported = imported.firstOrNull()
        when {
            last != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = Icons.Rounded.FitnessCenter, tint = Lime)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(last.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${last.totalSets} sets · ${formatInt(last.totalVolumeKg.roundToInt())} kg volume",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(formatRelative(last.startedAt), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
            lastImported != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = Icons.Rounded.Watch, tint = SleepBlue)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(lastImported.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                        Text(
                            "${lastImported.durationMinutes} min · ${lastImported.sourceName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(formatRelative(lastImported.startTime), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
            else -> {
                Text(
                    "No workouts yet. Your sessions will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = if (sessions.isEmpty() && imported.isEmpty()) "Start workout" else "Start new workout",
            onClick = onStart,
            icon = Icons.Rounded.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
        )
        if (sessions.isNotEmpty() || imported.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "See full history",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable { onOpenHistory() }
                    .padding(vertical = 6.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WeeklyActivityCard(days: List<DailyActivityEntity>, onOpen: () -> Unit) {
    RepublicCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        SectionHeader(title = "Weekly activity", actionLabel = "Details", onAction = onOpen)
        Spacer(Modifier.height(14.dp))
        val values = days.map { (it.steps ?: 0L).toFloat() }
        BarSparkline(values = values, modifier = Modifier
            .fillMaxWidth()
            .height(72.dp), color = Lime)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekdayLabels(7).forEach { label ->
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            }
        }
    }
}

@Composable
private fun SyncStatusCard(
    syncing: Boolean,
    availability: HealthAvailability,
    permissionsGranted: Boolean,
    prefs: UserPreferences,
    syncError: String?,
    onSync: () -> Unit,
    onOpenSync: () -> Unit,
) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = if (permissionsGranted) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                tint = if (permissionsGranted) Lime else Amber,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Health sync", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    when {
                        availability != HealthAvailability.AVAILABLE -> "Health Connect is not available"
                        !permissionsGranted -> "Not connected yet"
                        syncing -> "Syncing…"
                        else -> "Updated ${formatRelative(prefs.lastSyncAt)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (permissionsGranted) {
                Icon(
                    Icons.Rounded.Sync,
                    contentDescription = "Sync now",
                    tint = if (syncing) TextTertiary else Lime,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .clickable { if (!syncing) onSync() }
                        .padding(7.dp),
                )
            }
        }
        if (prefs.dataSources.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Sources: ${prefs.dataSources.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
        if (syncError != null) {
            Spacer(Modifier.height(6.dp))
            Text("Last error: $syncError", style = MaterialTheme.typography.labelSmall, color = Amber)
        }
        if (!permissionsGranted) {
            Spacer(Modifier.height(12.dp))
            PrimaryButton(text = "Connect a source", onClick = onOpenSync, modifier = Modifier.fillMaxWidth())
        }
    }
}
