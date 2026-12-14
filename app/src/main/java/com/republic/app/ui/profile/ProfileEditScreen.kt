package com.republic.app.ui.profile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.republic.app.AppContainer
import com.republic.app.data.prefs.UserPreferences
import com.republic.app.ui.components.Chip
import com.republic.app.ui.components.PrimaryButton
import com.republic.app.ui.components.RepublicCard
import com.republic.app.ui.components.RepublicTextField
import com.republic.app.ui.components.ScreenHeader
import com.republic.app.ui.components.SurfaceInfo
import com.republic.app.ui.containerFactory
import com.republic.app.ui.theme.TextPrimary
import com.republic.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileEditViewModel(private val container: AppContainer) : ViewModel() {
    val prefs: StateFlow<UserPreferences> = container.preferences.state

    fun save(
        name: String,
        experience: String,
        goal: String,
        heightCm: Int,
        weightKg: Double,
        stepGoal: Int,
        activeGoal: Int,
        sleepGoalMinutes: Int,
        restSeconds: Int,
        unit: String,
    ) {
        viewModelScope.launch {
            val prefsRepo = container.preferences
            prefsRepo.set("name", name.ifBlank { "Athlete" })
            prefsRepo.set("experience", experience)
            prefsRepo.set("goal", goal)
            prefsRepo.setInt("height_cm", heightCm)
            prefsRepo.set("weight_kg", weightKg.toString())
            prefsRepo.setInt("step_goal", stepGoal)
            prefsRepo.setInt("active_minutes_goal", activeGoal)
            prefsRepo.setInt("sleep_goal", sleepGoalMinutes)
            prefsRepo.setInt("rest_seconds", restSeconds)
            prefsRepo.set("unit", unit)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = containerFactory { ProfileEditViewModel(it) }
    }
}

private val experienceOptions = listOf("Beginner", "Intermediate", "Advanced")
private val goalOptions = listOf("General fitness", "Build strength", "Lose weight", "Improve endurance", "Move better")

@Composable
fun ProfileEditRoute(container: AppContainer, navController: NavController) {
    val viewModel: ProfileEditViewModel = viewModel(factory = ProfileEditViewModel.Factory)
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    var name by remember(prefs.name) { mutableStateOf(prefs.name) }
    var experience by remember(prefs.experience) { mutableStateOf(prefs.experience) }
    var goal by remember(prefs.goal) { mutableStateOf(prefs.goal) }
    var height by remember(prefs.heightCm) { mutableStateOf(if (prefs.heightCm > 0) prefs.heightCm.toString() else "") }
    var weight by remember(prefs.weightKg) { mutableStateOf(if (prefs.weightKg > 0) prefs.weightKg.toString() else "") }
    var stepGoal by remember(prefs.stepGoal) { mutableStateOf(prefs.stepGoal.toString()) }
    var activeGoal by remember(prefs.activeMinutesGoal) { mutableStateOf(prefs.activeMinutesGoal.toString()) }
    var sleepHours by remember(prefs.sleepGoalMinutes) { mutableStateOf((prefs.sleepGoalMinutes / 60.0).toString()) }
    var restSeconds by remember(prefs.defaultRestSeconds) { mutableStateOf(prefs.defaultRestSeconds.toString()) }
    var unit by remember(prefs.unit) { mutableStateOf(prefs.unit) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ScreenHeader(
            title = "Edit profile",
            subtitle = "Saved on this phone",
            onBack = { navController.popBackStack() },
        )

        RepublicTextField(value = name, onValueChange = { name = it }, label = "Name")
        Spacer(Modifier.height(14.dp))

        Text("Training experience", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            experienceOptions.forEach { option ->
                Chip(text = option, selected = experience == option, onClick = { experience = option })
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Main goal", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            goalOptions.forEach { option ->
                Chip(text = option, selected = goal == option, onClick = { goal = option })
            }
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("Body", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RepublicTextField(
                    value = height,
                    onValueChange = { height = it.filter { c -> c.isDigit() } },
                    label = "Height (cm)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                RepublicTextField(
                    value = weight,
                    onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Weight (kg)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("KG" to "Kilograms", "LB" to "Pounds").forEach { (value, label) ->
                    Chip(text = label, selected = unit == value, onClick = { unit = value })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Used for display only. Health values are never calculated from your weight.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("Goals", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            RepublicTextField(
                value = stepGoal,
                onValueChange = { stepGoal = it.filter { c -> c.isDigit() } },
                label = "Daily step goal",
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(10.dp))
            RepublicTextField(
                value = activeGoal,
                onValueChange = { activeGoal = it.filter { c -> c.isDigit() } },
                label = "Daily active minutes",
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(10.dp))
            RepublicTextField(
                value = sleepHours,
                onValueChange = { sleepHours = it.filter { c -> c.isDigit() || c == '.' } },
                label = "Sleep goal (hours)",
                keyboardType = KeyboardType.Number,
            )
        }

        Spacer(Modifier.height(14.dp))
        RepublicCard(modifier = Modifier.fillMaxWidth()) {
            Text("Workout defaults", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            RepublicTextField(
                value = restSeconds,
                onValueChange = { restSeconds = it.filter { c -> c.isDigit() } },
                label = "Rest timer (seconds)",
                keyboardType = KeyboardType.Number,
            )
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = "Save profile",
            onClick = {
                viewModel.save(
                    name = name,
                    experience = experience,
                    goal = goal,
                    heightCm = height.toIntOrNull() ?: 0,
                    weightKg = weight.toDoubleOrNull() ?: 0.0,
                    stepGoal = (stepGoal.toIntOrNull() ?: 8000).coerceIn(1000, 50000),
                    activeGoal = (activeGoal.toIntOrNull() ?: 30).coerceIn(5, 300),
                    sleepGoalMinutes = ((sleepHours.toDoubleOrNull() ?: 8.0) * 60).toInt().coerceIn(240, 720),
                    restSeconds = (restSeconds.toIntOrNull() ?: 90).coerceIn(15, 600),
                    unit = unit,
                )
                navController.popBackStack()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        SurfaceInfo("Personal details stay on this device. REPUBLIC has no account requirement and no cloud sync.")
        Spacer(Modifier.height(24.dp))
    }
}
