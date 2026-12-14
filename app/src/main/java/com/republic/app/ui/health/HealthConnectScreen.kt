package com.republic.app.ui.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.health.HealthAvailability
import com.republic.app.data.health.SyncOutcome
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.common.formatDateTime
import com.republic.app.ui.common.formatRelative
import com.republic.app.ui.components.Divider
import com.republic.app.ui.components.EmptyStateCard
import com.republic.app.ui.components.IconBadge
import com.republic.app.ui.components.LimeTag
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HealthConnectViewModel(private val container: AppContainer) : ViewModel() {
    private val health = container.healthRepository
    val prefs: StateFlow<UserPreferences> = container.preferences.state
    val syncing = health.syncing
    val requiredPermissions: Set<String> = health.requiredPermissions

    private val _availability = MutableStateFlow(health.availability())
    val availability: StateFlow<HealthAvailability> = _availability.asStateFlow()

    private val _granted = MutableStateFlow<Set<String>>(emptySet())
    val granted: StateFlow<Set<String>> = _granted.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        refresh()
        viewModelScope.launch { _granted.value = health.grantedPermissions() }
    }

    fun refresh() {
        _availability.value = health.availability()
        viewModelScope.launch { _granted.value = health.grantedPermissions() }
    }

    fun onPermissionsChanged(permissions: Set<String>) {
        _granted.value = permissions
        if (permissions.containsAll(requiredPermissions)) {
            syncNow()
        } else {
            _message.value = "Access not granted. You can change it in Health Connect at any time."
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _message.value = null
            when (val outcome = health.sync(30)) {
                is SyncOutcome.Success -> _message.value = "Imported data for ${outcome.days} days from ${outcome.sources.size} source(s)."
                is SyncOutcome.Failed -> _message.value = "Sync failed: ${outcome.message}"
                is SyncOutcome.PermissionRequired -> _message.value = "Some permissions are missing."
                SyncOutcome.NotInstalled -> _message.value = "Health Connect is not installed on this device."
                SyncOutcome.ProviderUpdateRequired -> _message.value = "Health Connect needs an update."
            }
            refresh()
        }
    }

    fun markIntroSeen() {
        viewModelScope.launch { container.preferences.setBoolean("health_intro_seen", true) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { HealthConnectViewModel(it) }
    }
}

@Composable
fun HealthConnectRoute(container: AppContainer, navController: NavController) {
    val viewModel: HealthConnectViewModel = viewModel(factory = HealthConnectViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val grantedPermissions by viewModel.granted.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionsLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { permissions ->
        viewModel.onPermissionsChanged(permissions)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val allGranted = grantedPermissions.containsAll(viewModel.requiredPermissions)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        ScreenHeader(
            title = "Health Connect",
            subtitle = "Read-only access to your device data",
            onBack = { navController.popBackStack() },
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            when (availability) {
                HealthAvailability.NOT_INSTALLED -> RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Health Connect is not installed", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Health Connect is a free Google app. Install it to import steps, heart rate and sleep from your watch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Install Health Connect",
                        onClick = { openPlayStore(context) },
                        icon = Icons.Rounded.OpenInNew,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HealthAvailability.UPDATE_REQUIRED -> RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Health Connect needs an update", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Update the Health Connect app to use it with REPUBLIC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Update Health Connect",
                        onClick = { openPlayStore(context) },
                        icon = Icons.Rounded.OpenInNew,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HealthAvailability.AVAILABLE -> Unit
            }

            if (availability == HealthAvailability.AVAILABLE) {
                RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Lock, tint = Lime)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Your data stays on this phone", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "REPUBLIC reads Health Connect records and stores daily summaries in a local database. Nothing is uploaded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Divider()
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (allGranted) "All permissions granted" else "${grantedPermissions.size} of ${viewModel.requiredPermissions.size} permissions granted",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        LimeTag(if (allGranted) "Connected" else "Not connected", color = if (allGranted) Lime else Amber)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(
                            text = if (allGranted) "Review access" else "Grant access",
                            onClick = { permissionsLauncher.launch(viewModel.requiredPermissions) },
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            text = if (syncing) "Syncing…" else "Sync now",
                            onClick = { if (!syncing) viewModel.syncNow() },
                            icon = Icons.Rounded.Refresh,
                            filled = false,
                            enabled = allGranted && !syncing,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        text = "Open Health Connect settings",
                        onClick = { openHealthConnect(context) },
                        icon = Icons.Rounded.OpenInNew,
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(14.dp))
                RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Permissions")
                    Spacer(Modifier.height(8.dp))
                    permissionLabels.forEach { (permission, label) ->
                        val period = viewModel.requiredPermissions.firstOrNull { it.endsWith(permission) }
                        val isGranted = period != null && grantedPermissions.contains(period)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isGranted) Lime.copy(alpha = 0.16f) else SurfaceRaised),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (isGranted) Icons.Rounded.Check else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = if (isGranted) Lime else TextTertiary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(
                                if (isGranted) "Read" else "Not granted",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGranted) TextSecondary else TextTertiary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Sync status")
                    Spacer(Modifier.height(8.dp))
                    StatusRow("Last sync", if (prefs.lastSyncAt > 0) "${formatDateTime(prefs.lastSyncAt)} · ${formatRelative(prefs.lastSyncAt)}" else "Never")
                    StatusRow("Status", if (prefs.lastSyncError.isNotBlank()) "Error" else prefs.lastSyncStatus.ifBlank { "Not synced yet" })
                    StatusRow("Sources", if (prefs.dataSources.isEmpty()) "No sources found yet" else prefs.dataSources.joinToString(", "))
                    if (prefs.lastSyncError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Last error: ${prefs.lastSyncError}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "REPUBLIC only displays values that a source actually recorded. Missing metrics stay empty.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }

                if (message != null) {
                    Spacer(Modifier.height(14.dp))
                    SurfaceInfo(text = message!!)
                }

                Spacer(Modifier.height(14.dp))
                RepublicCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Do you use a Galaxy Watch, Pixel Watch or Fitbit?", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Install the watch maker's app and allow it to write to Health Connect. REPUBLIC reads the shared records. Not every device exposes every metric.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            } else {
                Spacer(Modifier.height(14.dp))
                EmptyStateCard(
                    title = "Health Connect is required",
                    message = "REPUBLIC uses Health Connect for all health data. Your workouts, plans and progress still work without it.",
                )
            }
        }
    }
}

private val permissionLabels = listOf(
    "READ_STEPS" to "Steps",
    "READ_DISTANCE" to "Distance",
    "READ_ACTIVE_CALORIES_BURNED" to "Active calories",
    "READ_TOTAL_CALORIES_BURNED" to "Total calories",
    "READ_HEART_RATE" to "Heart rate",
    "READ_RESTING_HEART_RATE" to "Resting heart rate",
    "READ_SLEEP" to "Sleep and sleep stages",
    "READ_EXERCISE" to "Exercise sessions",
    "READ_OXYGEN_SATURATION" to "Blood oxygen",
    "READ_RESPIRATORY_RATE" to "Respiratory rate",
    "READ_BLOOD_PRESSURE" to "Blood pressure",
)

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(90.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
    }
}

private fun openHealthConnect(context: Context) {
    val intent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openPlayStore(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val web = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(market) }.onFailure { runCatching { context.startActivity(web) } }
}
