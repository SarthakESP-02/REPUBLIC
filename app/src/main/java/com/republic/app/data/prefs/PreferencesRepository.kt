package com.republic.app.data.prefs

import com.republic.app.data.db.PreferenceDao
import com.republic.app.data.db.PreferenceEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class UserPreferences(
    val name: String = "Athlete",
    val experience: String = "Beginner",
    val goal: String = "General fitness",
    val heightCm: Int = 0,
    val weightKg: Double = 0.0,
    val stepGoal: Int = 8000,
    val activeMinutesGoal: Int = 30,
    val sleepGoalMinutes: Int = 480,
    val theme: String = "DARK",
    val defaultRestSeconds: Int = 90,
    val haptics: Boolean = true,
    val autoRestTimer: Boolean = true,
    val unit: String = "KG",
    val hiddenWidgets: Set<String> = emptySet(),
    val widgetOrder: List<String> = DashboardWidget.defaultOrder(),
    val lastSyncAt: Long = 0L,
    val lastSyncStatus: String = "",
    val lastSyncError: String = "",
    val dataSources: List<String> = emptyList(),
    val healthIntroSeen: Boolean = false,
    val keepScreenOn: Boolean = true,
)

enum class DashboardWidget(val key: String, val label: String, val description: String) {
    STEPS("steps", "Steps & ring", "Daily step count with goal ring"),
    HEART_RATE("heart_rate", "Heart rate", "Latest and resting heart rate"),
    CALORIES("calories", "Calories", "Active calories burned"),
    DISTANCE("distance", "Distance", "Walking, running and cycling distance"),
    ACTIVE_TIME("active_time", "Active time", "Minutes in recorded workouts"),
    SLEEP("sleep", "Sleep", "Last night's sleep duration"),
    RECENT_WORKOUT("recent_workout", "Recent workout", "Last completed workout"),
    WEEKLY_ACTIVITY("weekly_activity", "Weekly activity", "7-day step chart"),
    SYNC_STATUS("sync_status", "Sync status", "Health Connect connection state");

    companion object {
        fun defaultOrder(): List<String> = entries.map { it.key }

        fun fromKey(key: String): DashboardWidget? = entries.firstOrNull { it.key == key }
    }
}

private fun parseBool(raw: String?): Boolean? = raw?.toBooleanStrictOrNull()

class PreferencesRepository(
    private val dao: PreferenceDao,
    scope: CoroutineScope,
) {
    val state: StateFlow<UserPreferences> = dao.observeAll()
        .map { rows -> rows.associate { it.key to it.value }.toPreferences() }
        .stateIn(scope, SharingStarted.Eagerly, UserPreferences())

    private fun Map<String, String>.toPreferences(): UserPreferences {
        val defaults = UserPreferences()
        val order = this["widget_order"]
            ?.split(",")
            ?.filter { DashboardWidget.fromKey(it) != null }
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.widgetOrder
        val hidden = this["hidden_widgets"]
            ?.split(",")
            ?.filter { DashboardWidget.fromKey(it) != null }
            .orEmpty()
            .toSet()
        return UserPreferences(
            name = this["name"] ?: defaults.name,
            experience = this["experience"] ?: defaults.experience,
            goal = this["goal"] ?: defaults.goal,
            heightCm = this["height_cm"]?.toIntOrNull() ?: defaults.heightCm,
            weightKg = this["weight_kg"]?.toDoubleOrNull() ?: defaults.weightKg,
            stepGoal = this["step_goal"]?.toIntOrNull() ?: defaults.stepGoal,
            activeMinutesGoal = this["active_minutes_goal"]?.toIntOrNull() ?: defaults.activeMinutesGoal,
            sleepGoalMinutes = this["sleep_goal"]?.toIntOrNull() ?: defaults.sleepGoalMinutes,
            theme = this["theme"] ?: defaults.theme,
            defaultRestSeconds = this["rest_seconds"]?.toIntOrNull() ?: defaults.defaultRestSeconds,
            haptics = parseBool(this["haptics"]) ?: defaults.haptics,
            autoRestTimer = parseBool(this["auto_rest"]) ?: defaults.autoRestTimer,
            unit = this["unit"] ?: defaults.unit,
            hiddenWidgets = hidden,
            widgetOrder = order,
            lastSyncAt = this["last_sync_at"]?.toLongOrNull() ?: 0L,
            lastSyncStatus = this["last_sync_status"].orEmpty(),
            lastSyncError = this["last_sync_error"].orEmpty(),
            dataSources = this["data_sources"]?.split(",")?.filter { it.isNotBlank() }.orEmpty(),
            healthIntroSeen = parseBool(this["health_intro_seen"]) ?: false,
            keepScreenOn = parseBool(this["keep_screen_on"]) ?: true,
        )
    }

    suspend fun set(key: String, value: String) = dao.upsert(PreferenceEntity(key, value))

    suspend fun setInt(key: String, value: Int) = set(key, value.toString())

    suspend fun setLong(key: String, value: Long) = set(key, value.toString())

    suspend fun setBoolean(key: String, value: Boolean) = set(key, value.toString())

    suspend fun setList(key: String, values: List<String>) = set(key, values.joinToString(",") { it.replace(",", " ") })

    suspend fun setHiddenWidgets(hidden: Set<String>) = setList("hidden_widgets", hidden.toList())

    suspend fun setWidgetOrder(order: List<String>) = setList("widget_order", order)

    suspend fun markSyncSuccess(timestamp: Long, sources: List<String>) {
        dao.upsertAll(
            listOf(
                PreferenceEntity("last_sync_at", timestamp.toString()),
                PreferenceEntity("last_sync_status", "SUCCESS"),
                PreferenceEntity("last_sync_error", ""),
                PreferenceEntity("data_sources", sources.joinToString(",")),
            )
        )
    }

    suspend fun markSyncFailed(message: String, timestamp: Long) {
        dao.upsertAll(
            listOf(
                PreferenceEntity("last_sync_at", timestamp.toString()),
                PreferenceEntity("last_sync_status", "ERROR"),
                PreferenceEntity("last_sync_error", message),
            )
        )
    }
}
