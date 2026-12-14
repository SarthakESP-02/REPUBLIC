package com.republic.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.PersonalRecordEntity
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.ui.common.dayLabelOf
import com.republic.app.ui.common.fillDays
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatPercentage
import com.republic.app.ui.common.localDateOf
import com.republic.app.ui.common.percentChange
import com.republic.app.ui.common.plural
import com.republic.app.ui.common.sumSteps
import com.republic.app.ui.components.BarSparkline
import com.republic.app.ui.components.EmptyStateCard
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PillTabs
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicLineChart
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.SectionHeader
import com.republic.app.ui.components.UnavailableNote
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Amber
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SleepBlue
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

class StatisticsViewModel(container: AppContainer) : ViewModel() {
    private val workouts = container.workoutRepository
    private val health = container.healthRepository

    val sessions: StateFlow<List<WorkoutSessionEntity>> = workouts.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val records: StateFlow<List<PersonalRecordEntity>> = workouts.personalRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val days: StateFlow<List<DailyActivityEntity>> = health.dailySince(31)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { StatisticsViewModel(it) }
    }
}

@Composable
fun StatisticsRoute(container: AppContainer, navController: NavController) {
    val viewModel: StatisticsViewModel = viewModel(factory = StatisticsViewModel.Factory)
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val daily by viewModel.days.collectAsStateWithLifecycle()
    var range by rememberSaveable { mutableIntStateOf(1) }

    val rangeDays = when (range) {
        0 -> 7
        1 -> 30
        2 -> 90
        else -> 365
    }
    val since = remember(rangeDays) { System.currentTimeMillis() - rangeDays * 86_400_000L }
    val filtered = remember(sessions, since) { sessions.filter { it.startedAt >= since } }
    val volume = filtered.sumOf { it.totalVolumeKg }
    val totalSets = filtered.sumOf { it.totalSets }

    val weekStarts = remember { (7 downTo 0).map { LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(it.toLong()) } }
    val weeklyCounts = remember(sessions, weekStarts) {
        weekStarts.map { start ->
            sessions.count { session ->
                val date = localDateOf(session.startedAt)
                !date.isBefore(start) && date.isBefore(start.plusDays(7))
            }
        }
    }
    val weeklyVolume = remember(sessions, weekStarts) {
        weekStarts.map { start ->
            sessions.filter {
                val date = localDateOf(it.startedAt)
                !date.isBefore(start) && date.isBefore(start.plusDays(7))
            }.sumOf { it.totalVolumeKg }
        }
    }
    val activeWeeks = weeklyCounts.count { it > 0 }
    val consistency = (activeWeeks * 100 / weekStarts.size.coerceAtLeast(1))
    val filledDays = remember(daily) { daily.fillDays(31) }
    val thisWeekSteps = filledDays.takeLast(7).sumSteps()
    val lastWeekSteps = filledDays.dropLast(7).takeLast(7).sumSteps()
    val stepsChange = percentChange(thisWeekSteps?.toDouble(), lastWeekSteps?.toDouble())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Statistics",
            subtitle = "Your training and activity trends",
            onBack = { navController.popBackStack() },
        )

        PillTabs(options = listOf("1W", "1M", "3M", "1Y"), selectedIndex = range, onSelect = { range = it })
        Spacer(Modifier.height(14.dp))

        if (sessions.isEmpty()) {
            EmptyStateCard(
                title = "No workouts recorded yet",
                message = "Finish your first workout to unlock frequency, volume and personal-record analytics.",
            )
            Spacer(Modifier.height(14.dp))
        }

        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Workout frequency")
            Spacer(Modifier.height(4.dp))
            Text(
                "${plural(filtered.size, "workout")} in this period",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(10.dp))
            BarSparkline(
                values = weeklyCounts.map { it.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                color = Lime,
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weekStarts.forEach { start ->
                    Text(
                        "${start.dayOfMonth}/${start.monthValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Sessions per week (last 8 weeks)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Training volume")
            Spacer(Modifier.height(4.dp))
            Text(
                "${formatInt(volume.roundToInt())} kg",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Text(
                "${plural(totalSets, "set")} completed",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(10.dp))
            if (filtered.size >= 2) {
                RepublicLineChart(
                    values = filtered.reversed().map { it.totalVolumeKg.toFloat() },
                    height = 130.dp,
                    showAxes = false,
                )
                Spacer(Modifier.height(6.dp))
                Text("Volume of each session, oldest to newest", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            } else {
                UnavailableNote("Log at least two sessions to see the volume trend")
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RepublicCard(modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = Lime, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(6.dp))
                Text("$consistency%", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Training consistency", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Text("$activeWeeks of ${weekStarts.size} weeks", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            RepublicCard(modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Amber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    thisWeekSteps?.let { formatInt(it) } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text("Steps this week", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                if (stepsChange != null) {
                    Text(
                        formatPercentage(stepsChange) + " vs last week",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (stepsChange >= 0) Lime else Amber,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Weekly volume")
            Spacer(Modifier.height(10.dp))
            val values = weeklyVolume.map { it.toFloat() }
            if (values.any { it > 0f }) {
                BarSparkline(
                    values = values,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp),
                    color = SleepBlue,
                )
                Spacer(Modifier.height(6.dp))
                Text("Total kg lifted per week", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            } else {
                UnavailableNote("No completed sets in the last 8 weeks")
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Rounded.EmojiEvents, tint = Lime, size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text("Personal records", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.weight(1f))
                Text("${records.size}", style = MaterialTheme.typography.titleSmall, color = Lime)
            }
            Spacer(Modifier.height(10.dp))
            if (records.isEmpty()) {
                UnavailableNote("Complete a set to set your first record")
            } else {
                records.sortedByDescending { it.achievedAt }.take(8).forEach { record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            record.exerciseName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            when (record.kind) {
                                "MAX_REPS" -> "${record.value.toInt()} reps"
                                "MAX_VOLUME" -> "${formatInt(record.value.roundToInt())} kg set"
                                else -> "${formatInt(record.value.roundToInt())} kg"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Lime,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Activity comparison")
            Spacer(Modifier.height(8.dp))
            ComparisonRow("Steps this week", thisWeekSteps?.let { formatInt(it) } ?: "—", stepsChange)
            val sleepThisWeek = filledDays.takeLast(7).mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() }?.average()
            val sleepLastWeek = filledDays.dropLast(7).takeLast(7).mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() }?.average()
            ComparisonRow(
                "Sleep this week",
                sleepThisWeek?.let { "${it.roundToInt() / 60}h ${it.roundToInt() % 60}m" } ?: "—",
                percentChange(sleepThisWeek, sleepLastWeek),
            )
            ComparisonRow(
                "Workouts this week",
                "${sessions.count { it.startedAt >= LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }}",
                null,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Estimates are labelled. Records come from your logged sets only.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ComparisonRow(label: String, value: String, change: Int?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (change != null) {
            Spacer(Modifier.width(8.dp))
            LimeTag(formatPercentage(change), color = if (change >= 0) Lime else Amber)
        }
    }
}
