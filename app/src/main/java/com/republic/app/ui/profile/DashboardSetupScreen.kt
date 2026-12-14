package com.republic.app.ui.profile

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.republic.app.data.prefs.DashboardWidget
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.SurfaceRaised
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.theme.TextTertiary
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DashboardSetupViewModel(private val container: AppContainer) : ViewModel() {
    val prefs: StateFlow<UserPreferences> = container.preferences.state

    fun setVisible(key: String, visible: Boolean) {
        viewModelScope.launch {
            val hidden = prefs.value.hiddenWidgets.toMutableSet()
            if (visible) hidden.remove(key) else hidden.add(key)
            container.preferences.setHiddenWidgets(hidden)
        }
    }

    fun move(key: String, up: Boolean) {
        viewModelScope.launch {
            val order = prefs.value.widgetOrder.toMutableList()
            val index = order.indexOf(key)
            if (index < 0) return@launch
            val target = if (up) index - 1 else index + 1
            if (target !in order.indices) return@launch
            val value = order.removeAt(index)
            order.add(target, value)
            container.preferences.setWidgetOrder(order)
        }
    }

    fun reset() {
        viewModelScope.launch {
            container.preferences.setWidgetOrder(DashboardWidget.defaultOrder())
            container.preferences.setHiddenWidgets(emptySet())
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { DashboardSetupViewModel(it) }
    }
}

@Composable
fun DashboardSetupRoute(container: AppContainer, navController: NavController) {
    val viewModel: DashboardSetupViewModel = viewModel(factory = DashboardSetupViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Dashboard layout",
            subtitle = "Show, hide and reorder widgets",
            onBack = { navController.popBackStack() },
        )

        val ordered = prefs.widgetOrder.mapNotNull { DashboardWidget.fromKey(it) }
        ordered.forEachIndexed { index, widget ->
            RepublicCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(widget.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(widget.description, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(SurfaceRaised)
                            .clickable(enabled = index > 0) { viewModel.move(widget.key, true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Move up",
                            tint = if (index > 0) TextSecondary else TextTertiary.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.size(6.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(SurfaceRaised)
                            .clickable(enabled = index < ordered.lastIndex) { viewModel.move(widget.key, false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Move down",
                            tint = if (index < ordered.lastIndex) TextSecondary else TextTertiary.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.size(6.dp))
                    Switch(
                        checked = widget.key !in prefs.hiddenWidgets,
                        onCheckedChange = { viewModel.setVisible(widget.key, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Lime,
                            checkedTrackColor = Lime.copy(alpha = 0.35f),
                            uncheckedThumbColor = TextTertiary,
                            uncheckedTrackColor = SurfaceRaised,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = "Reset to default",
            onClick = { viewModel.reset() },
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        SurfaceInfo("Widgets without data show an empty state. Hidden widgets still keep collecting data from Health Connect.")
        Spacer(Modifier.height(24.dp))
    }
}
