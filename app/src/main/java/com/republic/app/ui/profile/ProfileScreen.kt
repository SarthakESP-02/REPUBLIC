package com.republic.app.ui.profile

import android.content.Intent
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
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
import com.republic.app.data.db.WorkoutSessionEntity
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.Routes
import com.republic.app.ui.common.avgSleepMinutes
import com.republic.app.ui.common.formatInt
import com.republic.app.ui.common.formatSleepDuration
import com.republic.app.ui.common.plural
import com.republic.app.ui.components.Chip
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.InfoRow
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicLogoMark
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SleepBlue
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(private val container: AppContainer) : ViewModel() {
    val prefs: StateFlow<UserPreferences> = container.preferences.state
    private val workouts = container.workoutRepository
    private val health = container.healthRepository

    val sessions: StateFlow<List<WorkoutSessionEntity>> = workouts.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val days: StateFlow<List<DailyActivityEntity>> = health.dailySince(8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _exporting = MutableStateFlow(false)
    val exporting: StateFlow<Boolean> = _exporting.asStateFlow()
    private val _exportError = MutableStateFlow<String?>(null)
    val exportError: StateFlow<String?> = _exportError.asStateFlow()

    fun setTheme(theme: String) {
        viewModelScope.launch { container.preferences.set("theme", theme) }
    }

    fun setPreference(key: String, value: String) {
        viewModelScope.launch { container.preferences.set(key, value) }
    }

    fun setPreferenceBoolean(key: String, value: Boolean) {
        viewModelScope.launch { container.preferences.setBoolean(key, value) }
    }

    fun export(onReady: (android.net.Uri) -> Unit) {
        viewModelScope.launch {
            _exporting.value = true
            runCatching {
                val file = container.exportService.export()
                container.exportService.shareUri(file)
            }.onSuccess { uri ->
                _exportError.value = null
                onReady(uri)
            }.onFailure { error ->
                _exportError.value = error.message ?: "Export failed"
            }
            _exporting.value = false
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { ProfileViewModel(it) }
    }
}

@Composable
fun ProfileRoute(container: AppContainer, navController: NavController) {
    val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showNotifications by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    val avgSteps = days.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val avgSleep = days.avgSleepMinutes()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Profile",
            onBack = null,
            actions = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceRaised)
                        .clickable { navController.navigate(Routes.PROFILE_EDIT) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Edit profile", tint = Lime, modifier = Modifier.size(19.dp))
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(SurfaceRaised),
                contentAlignment = Alignment.Center,
            ) {
                RepublicLogoMark(size = 58.dp)
            }
            Spacer(Modifier.height(12.dp))
            Text(prefs.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                "Stronger. Healthier. Happier.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${prefs.experience} · ${prefs.goal}",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStat(
                value = "${sessions.size}",
                label = "Workouts",
                modifier = Modifier.weight(1f),
            )
            ProfileStat(
                value = avgSteps?.let { formatInt(it) } ?: "—",
                label = "Steps avg",
                modifier = Modifier.weight(1f),
            )
            ProfileStat(
                value = formatSleepDuration(avgSleep) ?: "—",
                label = "Sleep avg",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(16.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) {
            InfoRow(
                icon = Icons.Rounded.Edit,
                title = "Edit profile",
                subtitle = "Name, goals and training experience",
                onClick = { navController.navigate(Routes.PROFILE_EDIT) },
            )
            InfoRow(
                icon = Icons.Rounded.Bluetooth,
                title = "Connected devices",
                subtitle = if (prefs.dataSources.isEmpty()) "No data sources connected" else prefs.dataSources.joinToString(", "),
                tint = SleepBlue,
                onClick = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
            InfoRow(
                icon = Icons.Rounded.Lock,
                title = "Health permissions",
                subtitle = "Review read access for each metric",
                tint = Lime,
                onClick = { navController.navigate(Routes.HEALTH_CONNECT) },
            )
            InfoRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications & timers",
                subtitle = "Rest timer, vibration, screen on",
                tint = com.republic.app.ui.theme.Amber,
                onClick = { showNotifications = true },
            )
            InfoRow(
                icon = Icons.Rounded.DarkMode,
                title = "Appearance",
                subtitle = when (prefs.theme) {
                    "LIGHT" -> "Light"
                    "SYSTEM" -> "Follow system"
                    else -> "Dark"
                },
                tint = SleepBlue,
                onClick = { showTheme = true },
            )
            InfoRow(
                icon = Icons.Rounded.Tune,
                title = "Dashboard layout",
                subtitle = "Choose and reorder your widgets",
                tint = Lime,
                onClick = { navController.navigate(Routes.DASHBOARD_SETUP) },
            )
            InfoRow(
                icon = Icons.Rounded.FileDownload,
                title = if (exporting) "Preparing export…" else "Export data",
                subtitle = "Share a JSON file of your own data",
                tint = com.republic.app.ui.theme.OxygenBlue,
                onClick = {
                    if (!exporting) {
                        viewModel.export { uri ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export REPUBLIC data"))
                        }
                    }
                },
            )
            InfoRow(
                icon = Icons.Rounded.HelpOutline,
                title = "Help & support",
                subtitle = "How health data works",
                tint = TextSecondary,
                onClick = { showHelp = true },
            )
            InfoRow(
                icon = Icons.Rounded.Info,
                title = "About REPUBLIC",
                subtitle = "Version 1.0.0",
                tint = TextSecondary,
                onClick = { showAbout = true },
            )
        }

        if (exportError != null) {
            Spacer(Modifier.height(10.dp))
            SurfaceInfo("Export failed: $exportError")
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "REPUBLIC stores your data on this phone. Health data is read from Health Connect only after you grant access, and it is never uploaded.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Notifications & timers", color = TextPrimary) },
            text = {
                Column {
                    SwitchRow("Vibrate when rest ends", prefs.haptics) { viewModel.setPreferenceBoolean("haptics", it) }
                    SwitchRow("Start rest timer after a set", prefs.autoRestTimer) { viewModel.setPreferenceBoolean("auto_rest", it) }
                    SwitchRow("Keep screen on during workouts", prefs.keepScreenOn) { viewModel.setPreferenceBoolean("keep_screen_on", it) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Rest length: ${prefs.defaultRestSeconds}s — change it in Edit profile.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showNotifications = false }) { Text("Close", color = Lime) } },
        )
    }

    if (showTheme) {
        AlertDialog(
            onDismissRequest = { showTheme = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Appearance", color = TextPrimary) },
            text = {
                Column {
                    listOf("DARK" to "Dark (recommended)", "LIGHT" to "Light", "SYSTEM" to "Follow system").forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setTheme(value)
                                    showTheme = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (prefs.theme == value) {
                                Chip(text = "Selected", selected = true)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTheme = false }) { Text("Close", color = Lime) } },
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Help & support", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "How health data works",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "REPUBLIC reads from Health Connect, the free Android health hub. Your watch app must write data there. Open Health Connect, grant read access, then tap Sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Why is a value empty?", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Not every device records every metric. REPUBLIC never estimates missing health values, so empty stays empty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "REPUBLIC is a fitness tool, not a medical device. It gives no diagnosis and replaces no doctor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Close", color = Lime) } },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("REPUBLIC", color = TextPrimary) },
            text = {
                Column {
                    Text("Version 1.0.0", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "A local-first fitness and health app built with Kotlin, Jetpack Compose, Room and Health Connect. Free to build and free to use.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${plural(sessions.size, "workout")} logged on this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close", color = Lime) } },
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(SurfaceRaised)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Lime,
                checkedTrackColor = Lime.copy(alpha = 0.35f),
                uncheckedThumbColor = TextTertiary,
                uncheckedTrackColor = SurfaceRaised,
            ),
        )
    }
}
