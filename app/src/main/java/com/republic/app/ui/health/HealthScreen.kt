package com.republic.app.ui.health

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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.HeartRateSampleEntity
import com.republic.app.data.db.MetricReadingEntity
import com.republic.app.data.health.MetricType
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.Routes
import com.republic.app.ui.common.avgSleepMinutes
import com.republic.app.ui.common.dayLabelOf
import com.republic.app.ui.common.fillDays
import com.republic.app.ui.common.formatDate
import com.republic.app.ui.common.formatDateTime
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatSleepDuration
import com.republic.app.ui.common.formatTime
import com.republic.app.ui.common.sleepQualityLabel
import com.republic.app.ui.common.sleepScore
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
import com.republic.app.ui.components.SleepStageBar
import com.republic.app.ui.components.UnavailableNote
import com.republic.app.ui.containerFactory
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.math.sqrt

class HealthViewModel(private val container: AppContainer) : ViewModel() {
    private val health = container.healthRepository
    val prefs: StateFlow<UserPreferences> = container.preferences.state
    val syncing = health.syncing
    private val _permissionState = kotlinx.coroutines.flow.MutableStateFlow(false)
    val permissionsGranted: StateFlow<Boolean> = _permissionState

    init {
        refreshPermissions()
    }

    val days: StateFlow<List<DailyActivityEntity>> = health.dailySince(31)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val samples: StateFlow<List<HeartRateSampleEntity>> = health.heartRateSince(7)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val spo2: StateFlow<List<MetricReadingEntity>> = health.metric(MetricType.SPO2, 30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val respiratory: StateFlow<List<MetricReadingEntity>> = health.metric(MetricType.RESPIRATORY_RATE, 30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val bloodPressure: StateFlow<List<MetricReadingEntity>> = health.metric(MetricType.BLOOD_PRESSURE, 30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun refreshPermissions() {
        viewModelScope.launch { _permissionState.value = health.hasPermissions() }
    }

    fun syncNow() {
        viewModelScope.launch {
            health.sync(30)
            refreshPermissions()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { HealthViewModel(it) }
    }
}

@Composable
fun HealthRoute(container: AppContainer, navController: NavController) {
    val viewModel: HealthViewModel = viewModel(factory = HealthViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val samples by viewModel.samples.collectAsStateWithLifecycle()
    val spo2 by viewModel.spo2.collectAsStateWithLifecycle()
    val respiratory by viewModel.respiratory.collectAsStateWithLifecycle()
    val bloodPressure by viewModel.bloodPressure.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val granted by viewModel.permissionsGranted.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    val all = remember(days) { days.fillDays(31) }
    val today = remember(all) { all.lastOrNull()?.takeIf { it.date == LocalDate.now().toString() } }
    val lastSleepDay = remember(all) { all.lastOrNull { it.sleepMinutes != null } }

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
            Text("Health", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised)
                    .clickable { if (!syncing) viewModel.syncNow() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Sync,
                    contentDescription = "Sync now",
                    tint = if (syncing) TextTertiary else Lime,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        PillTabs(
            options = listOf("Heart rate", "Sleep", "More"),
            selectedIndex = tab,
            onSelect = { tab = it },
        )

        Spacer(Modifier.height(16.dp))

        if (!granted && days.none { it.heartRateAvg != null || it.sleepMinutes != null }) {
            EmptyStateCard(
                title = "No health data yet",
                message = "Connect Health Connect to read heart rate, sleep and other measurements from your watch or phone.",
                actionLabel = "Connect a source",
                onAction = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
            Spacer(Modifier.height(16.dp))
        }

        when (tab) {
            0 -> HeartRateTab(
                today = today,
                all = all,
                samples = samples,
                prefs = prefs,
                onOpenSync = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
            1 -> SleepTab(
                lastSleepDay = lastSleepDay,
                all = all,
                prefs = prefs,
                onOpenSync = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
            else -> AdditionalTab(
                spo2 = spo2,
                respiratory = respiratory,
                bloodPressure = bloodPressure,
                onOpenSync = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "REPUBLIC shows measurements from your connected devices. It does not estimate missing values and does not give medical advice. Talk to a doctor about health concerns.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun HeartRateTab(
    today: DailyActivityEntity?,
    all: List<DailyActivityEntity>,
    samples: List<HeartRateSampleEntity>,
    prefs: UserPreferences,
    onOpenSync: () -> Unit,
) {
    var range by rememberSaveable { mutableIntStateOf(1) }

    val restingTrend = remember(all) { all.takeLast(7).mapNotNull { it.restingHeartRate } }
    val dailyAverages = remember(all) { all.takeLast(30).mapNotNull { it.heartRateAvg } }

    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.Favorite, tint = HeartRed)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Heart rate", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Text(
                    today?.heartRateAvg?.let { "$it bpm" } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    when {
                        today?.heartRateAvg == null -> "No readings today"
                        today.restingHeartRate != null -> "Resting ${today.restingHeartRate} bpm · measured"
                        else -> "Today's measured average"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        if (today?.heartRateMin != null && today.heartRateMax != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RangeChip("Min", "${today.heartRateMin} bpm", Modifier.weight(1f))
                RangeChip("Average", "${today.heartRateAvg ?: 0} bpm", Modifier.weight(1f))
                RangeChip("Max", "${today.heartRateMax} bpm", Modifier.weight(1f))
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Readings")
        Spacer(Modifier.height(10.dp))
        PillTabs(
            options = listOf("1D", "1W", "1M"),
            selectedIndex = range,
            onSelect = { range = it },
            modifier = Modifier.fillMaxWidth(0.75f),
        )
        Spacer(Modifier.height(12.dp))
        val values: List<Float> = when (range) {
            0 -> samples.filter { it.timestamp >= Instant.now().minusSeconds(24 * 3600).toEpochMilli() }
                .map { it.bpm.toFloat() }
            1 -> samples.map { it.bpm.toFloat() }
            else -> dailyAverages.map { it.toFloat() }
        }
        RepublicLineChart(
            values = values,
            height = 160.dp,
            emptyText = if (range == 2) "No daily averages available yet" else "No heart rate readings yet",
        )
        Spacer(Modifier.height(8.dp))
        Text(
            when (range) {
                1 -> "Individual readings from the last 7 days"
                0 -> "Readings from the last 24 hours"
                else -> "Daily averages from the last 30 days"
            },
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
    }

    Spacer(Modifier.height(14.dp))
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Resting heart rate")
        Spacer(Modifier.height(6.dp))
        if (restingTrend.size < 2) {
            UnavailableNote("Your source has not provided resting heart rate for this week")
        } else {
            Text(
                "${restingTrend.average().roundToInt()} bpm average this week",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(10.dp))
            BarSparkline(
                values = restingTrend.map { it.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                color = HeartRed,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Daily resting values reported by your device",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    WeeklyHeartRateSummary(all)
}

@Composable
private fun RangeChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceRaised)
            .padding(10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    }
}

@Composable
private fun WeeklyHeartRateSummary(all: List<DailyActivityEntity>) {
    val week = all.takeLast(7).filter { it.heartRateAvg != null }
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "This week")
        Spacer(Modifier.height(8.dp))
        if (week.isEmpty()) {
            UnavailableNote("No heart rate data this week")
        } else {
            Text(
                "${week.size} days with readings · ${week.mapNotNull { it.heartRateAvg }.average().roundToInt()} bpm average",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(10.dp))
            week.forEach { day ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        dayLabelOf(day.date),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.width(44.dp),
                    )
                    Text(
                        "${day.heartRateAvg} bpm",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        day.restingHeartRate?.let { "resting $it" } ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTab(
    lastSleepDay: DailyActivityEntity?,
    all: List<DailyActivityEntity>,
    prefs: UserPreferences,
    onOpenSync: () -> Unit,
) {
    val score = remember(all, prefs.sleepGoalMinutes) { sleepScore(all, prefs.sleepGoalMinutes) }
    val lastSeven = remember(all) { all.takeLast(7).mapNotNull { it.sleepMinutes } }
    val average = remember(lastSeven) { if (lastSeven.isEmpty()) null else lastSeven.average().roundToInt() }
    val variation = remember(lastSeven) {
        if (lastSeven.size < 2) null else {
            val mean = lastSeven.average()
            sqrt(lastSeven.sumOf { (it - mean) * (it - mean) } / lastSeven.size).roundToInt()
        }
    }

    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = Icons.Rounded.Bedtime, tint = SleepBlue, size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Last sleep", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    formatSleepDuration(lastSleepDay?.sleepMinutes) ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                if (lastSleepDay?.sleepStart != null && lastSleepDay.sleepEnd != null) {
                    Text(
                        "${formatDateTime(lastSleepDay.sleepStart!!)} → ${formatDateTime(lastSleepDay.sleepEnd!!)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else if (lastSleepDay?.sleepMinutes != null) {
                    Text("Schedule not reported by your source", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                } else {
                    Text("No sleep record yet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            if (score != null) {
                ProgressRing(progress = score / 100f, modifier = Modifier.size(78.dp), strokeWidth = 8.dp, color = if (score >= 70) Lime else OxygenBlue) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$score", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("score", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                }
            }
        }
        if (score != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                "${sleepQualityLabel(score)} · estimated from duration and consistency",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Sleep stages")
        Spacer(Modifier.height(10.dp))
        val day = lastSleepDay
        val sleepMinutes = day?.sleepMinutes
        val deep = day?.deepSleepMinutes
        val light = day?.lightSleepMinutes
        val rem = day?.remSleepMinutes
        if (day != null && sleepMinutes != null && deep != null && light != null && rem != null) {
            SleepStageBar(
                deep = deep,
                light = light,
                rem = rem,
                awake = day.awakeSleepMinutes ?: 0,
                deepColor = SleepDeep,
                lightColor = SleepBlue,
                remColor = SleepRem,
                awakeColor = Color.White.copy(alpha = 0.22f),
                height = 14.dp,
            )
            Spacer(Modifier.height(12.dp))
            listOf(
                Triple("Deep", deep, SleepDeep),
                Triple("Light", light, SleepBlue),
                Triple("REM", rem, SleepRem),
                Triple("Awake", day.awakeSleepMinutes ?: 0, Color.White.copy(alpha = 0.4f)),
            ).forEach { (label, minutes, color) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                    Text(
                        "${minutes / 60}h ${minutes % 60}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (sleepMinutes > 0) "${(minutes * 100 / sleepMinutes)}%" else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.width(38.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        } else if (day?.sleepMinutes != null) {
            UnavailableNote("Your source reports duration but not sleep stages")
        } else {
            UnavailableNote("No sleep data yet")
        }
    }

    Spacer(Modifier.height(14.dp))
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Weekly sleep")
        Spacer(Modifier.height(8.dp))
        Text(
            average?.let { "${formatSleepDuration(it)} average per night" } ?: "No sleep records this week",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Spacer(Modifier.height(12.dp))
        val values = all.takeLast(7).mapNotNull { it.sleepMinutes?.toFloat() }
        if (values.size >= 2) {
            BarSparkline(
                values = values,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp),
                color = SleepBlue,
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                all.takeLast(7).forEach { day ->
                    Text(dayLabelOf(day.date).take(2), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
        } else {
            UnavailableNote("Not enough nights to draw a chart")
        }
        if (variation != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LimeTag(if (variation <= 45) "Consistent" else "Variable", color = if (variation <= 45) Lime else OxygenBlue)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Nightly variation ±${variation}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Goal: ${formatSleepDuration(prefs.sleepGoalMinutes)} per night",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
    }

    Spacer(Modifier.height(14.dp))
    val nights = remember(all) { all.filter { it.sleepMinutes != null }.takeLast(7).reversed() }
    RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
        if (nights.isEmpty()) {
            Box(Modifier.padding(16.dp)) { UnavailableNote() }
        } else {
            nights.forEach { night ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(formatDate(LocalDate.parse(night.date).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()), style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                    Text(formatSleepDuration(night.sleepMinutes) ?: "—", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun AdditionalTab(
    spo2: List<MetricReadingEntity>,
    respiratory: List<MetricReadingEntity>,
    bloodPressure: List<MetricReadingEntity>,
    onOpenSync: () -> Unit,
) {
    ExtraMetricCard(
        icon = Icons.Rounded.WaterDrop,
        tint = OxygenBlue,
        title = "Blood oxygen (SpO₂)",
        readings = spo2,
        unit = "%",
        decimals = 0,
        chartColor = OxygenBlue,
    )
    Spacer(Modifier.height(14.dp))
    ExtraMetricCard(
        icon = Icons.Rounded.MonitorHeart,
        tint = Lime,
        title = "Respiratory rate",
        readings = respiratory,
        unit = " breaths/min",
        decimals = 1,
        chartColor = Lime,
    )
    Spacer(Modifier.height(14.dp))
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Rounded.Favorite, tint = HeartRed)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Blood pressure", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                val latest = bloodPressure.lastOrNull()
                Text(
                    latest?.let { "${it.value.roundToInt()}/${it.secondaryValue?.roundToInt() ?: 0} mmHg" } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    latest?.let { "Measured ${formatDateTime(it.timestamp)} · ${it.sourceName}" } ?: "No measurements from your sources",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Blood pressure readings are shown exactly as recorded by your device. REPUBLIC does not interpret them.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
    }

    Spacer(Modifier.height(14.dp))
    UnavailableNote("Some watches do not expose every metric. Missing values stay empty.")
    Spacer(Modifier.height(10.dp))
    PrimaryButton(text = "Manage health permissions", onClick = onOpenSync, modifier = Modifier.fillMaxWidth(), filled = false)
}

@Composable
private fun ExtraMetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    readings: List<MetricReadingEntity>,
    unit: String,
    decimals: Int,
    chartColor: Color,
) {
    val latest = readings.lastOrNull()
    RepublicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = tint)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Text(
                    latest?.let { "${String.format(java.util.Locale.US, "%.${decimals}f", it.value)}$unit" } ?: "—",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                Text(
                    latest?.let { "${formatDateTime(it.timestamp)} · ${it.sourceName}" } ?: "Not provided by your connected sources",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (readings.size > 1) {
                LimeTag("${readings.size} readings")
            }
        }
        if (readings.size >= 2) {
            Spacer(Modifier.height(12.dp))
            RepublicLineChart(
                values = readings.map { it.value.toFloat() },
                height = 110.dp,
                showAxes = false,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Recent measurements, oldest to newest",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        } else {
            Spacer(Modifier.height(8.dp))
            UnavailableNote("No chart: fewer than two readings")
        }
    }
}
