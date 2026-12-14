package com.republic.app.ui.activity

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.Routes
import com.republic.app.ui.common.dayLabelOf
import com.republic.app.ui.common.fillDays
import com.republic.app.ui.common.formatDistance
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatMinutes
import com.republic.app.ui.common.hasAnyData
import com.republic.app.ui.common.percentChange
import com.republic.app.ui.common.stepsCompact
import com.republic.app.ui.common.sumActiveCalories
import com.republic.app.ui.common.sumActiveMinutes
import com.republic.app.ui.common.sumDistance
import com.republic.app.ui.common.sumSteps
import com.republic.app.ui.components.BarSparkline
import com.republic.app.ui.components.EmptyStateCard
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PillTabs
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.ProgressRing
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicLineChart
import com.republic.app.ui.components.SectionHeader
import com.republic.app.ui.components.UnavailableNote
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Amber
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.OxygenBlue
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

class ActivityViewModel(private val container: AppContainer) : ViewModel() {
    private val health = container.healthRepository
    val prefs: StateFlow<UserPreferences> = container.preferences.state
    val syncing = health.syncing
    val days: StateFlow<List<DailyActivityEntity>> = health.dailySince(31)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        container.preferences.state
            .onEach { }
            .launchIn(viewModelScope)
    }

    fun syncNow() {
        viewModelScope.launch { health.sync(30) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { ActivityViewModel(it) }
    }
}

@Composable
fun ActivityRoute(container: AppContainer, navController: NavController) {
    val viewModel: ActivityViewModel = viewModel(factory = ActivityViewModel.Factory)
    val days by viewModel.days.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableIntStateOf(1) }

    val all = remember(days) { days.fillDays(31) }
    val todayDate = LocalDate.now().toString()
    val today = remember(all) { all.firstOrNull { it.date == todayDate } }
    val windowSize = when (mode) {
        0 -> 1
        1 -> 7
        else -> 30
    }
    val window = remember(all, windowSize) { all.takeLast(windowSize) }
    val previousWindow = remember(all, windowSize) { all.dropLast(windowSize).takeLast(windowSize) }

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
            Text("Activity", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Sync,
                    contentDescription = "Sync now",
                    tint = if (syncing) TextTertiary else Lime,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { if (!syncing) viewModel.syncNow() },
                )
            }
        }

        PillTabs(options = listOf("Day", "Week", "Month"), selectedIndex = mode, onSelect = { mode = it })

        Spacer(Modifier.height(16.dp))

        if (mode == 0) {
            DaySummary(today = today, stepGoal = prefs.stepGoal, activeGoal = prefs.activeMinutesGoal)
        } else {
            PeriodSummary(
                window = window,
                label = if (mode == 1) "This week" else "Last 30 days",
                previous = previousWindow,
            )
        }

        Spacer(Modifier.height(14.dp))
        ActivityTrendCard(window = window, mode = mode)

        Spacer(Modifier.height(14.dp))
        BreakdownCard(window = window, mode = mode)

        Spacer(Modifier.height(14.dp))
        SectionHeader(title = if (mode == 0) "Recent days" else "Daily history")
        Spacer(Modifier.height(10.dp))
        if (!window.hasAnyData()) {
            EmptyStateCard(
                title = "No activity records",
                message = "REPUBLIC reads steps, distance and calories from Health Connect. Connect a source and sync to see your history.",
                actionLabel = "Open health sync",
                onAction = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
        } else {
            val historyRows = window.reversed().take(14)
            RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                historyRows.forEachIndexed { index, row ->
                    ActivityHistoryRow(row = row, stepGoal = prefs.stepGoal)
                    if (index != historyRows.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Active time counts exercise sessions recorded by your device. No values are estimated or invented.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun DaySummary(today: DailyActivityEntity?, stepGoal: Int, activeGoal: Int) {
    val steps = today?.steps
    val progress = steps?.let { (it.toFloat() / stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f) } ?: 0f
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = progress, modifier = Modifier.size(112.dp), strokeWidth = 11.dp) {
                Icon(Icons.Rounded.DirectionsRun, contentDescription = null, tint = Lime, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    steps?.let { formatInt(it) } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text("/ ${formatInt(stepGoal)} steps", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                if (steps != null) {
                    LimeTag("${(progress * 100).roundToInt()}% of daily goal")
                } else {
                    UnavailableNote()
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(
                icon = Icons.Rounded.Straighten,
                value = formatDistance(today?.distanceMeters) ?: "—",
                label = "Distance",
                tint = OxygenBlue,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                icon = Icons.Rounded.LocalFireDepartment,
                value = today?.activeCalories?.let { "${it.roundToInt()} kcal" } ?: "—",
                label = "Calories",
                tint = Amber,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                icon = Icons.Rounded.Timer,
                value = today?.activeMinutes?.let { "$it min" } ?: "—",
                label = "Active",
                tint = Lime,
                modifier = Modifier.weight(1f),
            )
        }
        if (today?.activeMinutes != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                "${today.activeMinutes} of $activeGoal active minutes",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

@Composable
private fun PeriodSummary(window: List<DailyActivityEntity>, label: String, previous: List<DailyActivityEntity>) {
    val steps = window.sumSteps()
    val prevSteps = previous.sumSteps()
    val change = percentChange(steps?.toDouble(), prevSteps?.toDouble())
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(
                    steps?.let { formatInt(it) } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text("total steps", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (change != null) {
                LimeTag(
                    text = if (change >= 0) "+$change% vs previous" else "$change% vs previous",
                    color = if (change >= 0) Lime else Amber,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(
                icon = Icons.Rounded.Straighten,
                value = formatDistance(window.sumDistance()) ?: "—",
                label = "Distance",
                tint = OxygenBlue,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                icon = Icons.Rounded.LocalFireDepartment,
                value = window.sumActiveCalories()?.let { "${it.roundToInt()} kcal" } ?: "—",
                label = "Calories",
                tint = Amber,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                icon = Icons.Rounded.Timer,
                value = formatMinutes(window.sumActiveMinutes()) ?: "—",
                label = "Active",
                tint = Lime,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(SurfaceRaised)
            .padding(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
    }
}

@Composable
private fun ActivityTrendCard(window: List<DailyActivityEntity>, mode: Int) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Activity trend")
        Spacer(Modifier.height(8.dp))
        val values = window.map { (it.steps ?: 0L).toFloat() }
        if (values.count { it > 0f } < 2) {
            UnavailableNote("Not enough step data for a trend")
        } else {
            RepublicLineChart(values = values, height = 140.dp, showAxes = mode != 0)
        }
        Spacer(Modifier.height(10.dp))
        val labels = window.map { dayLabelOf(it.date).take(2) }
        if (labels.size <= 8) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(labels.firstOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Text("Average ${formatInt(window.sumSteps()?.div(window.size) ?: 0)} / day", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(labels.lastOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            }
        }
    }
}

@Composable
private fun BreakdownCard(window: List<DailyActivityEntity>, mode: Int) {
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = if (mode == 1) "This week" else if (mode == 0) "Today" else "This month")
        Spacer(Modifier.height(14.dp))
        BreakdownRow(
            title = "Steps",
            values = window.map { (it.steps ?: 0L).toFloat() },
            color = Lime,
        )
        Spacer(Modifier.height(14.dp))
        BreakdownRow(
            title = "Distance (m)",
            values = window.map { (it.distanceMeters ?: 0.0).toFloat() },
            color = OxygenBlue,
        )
        Spacer(Modifier.height(14.dp))
        BreakdownRow(
            title = "Active calories",
            values = window.map { (it.activeCalories ?: 0.0).toFloat() },
            color = Amber,
        )
    }
}

@Composable
private fun BreakdownRow(title: String, values: List<Float>, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.width(110.dp))
        if (values.any { it > 0f }) {
            BarSparkline(
                values = values,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                color = color,
                barRadius = 3.dp,
            )
        } else {
            Text("No data", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
    }
}

@Composable
private fun ActivityHistoryRow(row: DailyActivityEntity, stepGoal: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = Icons.Rounded.DirectionsRun, tint = Lime, size = 32.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                row.date,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Text(
                listOfNotNull(
                    row.distanceMeters?.let { formatDistance(it) },
                    row.activeMinutes?.let { "$it min active" },
                ).joinToString(" · ").ifBlank { "No records" },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                row.steps?.let { stepsCompact(it) } ?: "—",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                if (row.steps != null) "of ${stepsCompact(stepGoal.toLong())}" else "no data",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}
