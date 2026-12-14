package com.republic.app.data.export

import android.content.Context
import androidx.core.content.FileProvider
import com.republic.app.data.db.PersonalRecordDao
import com.republic.app.data.db.HealthCacheDao
import com.republic.app.data.db.PlanDao
import com.republic.app.data.db.SessionDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Builds a JSON file with the user's own data. Nothing is uploaded anywhere. */
class DataExportService(
    private val context: Context,
    private val sessionDao: SessionDao,
    private val prDao: PersonalRecordDao,
    private val healthCacheDao: HealthCacheDao,
    private val planDao: PlanDao,
) {

    suspend fun export(): File = withContext(Dispatchers.IO) {
        val sessions = sessionDao.completedAll()
        val setRows = sessions.flatMap { sessionDao.sets(it.id) }
        val daily = healthCacheDao.all()
        val workouts = healthCacheDao.allWorkouts()
        val records = prDao.all()
        val planCount = planDao.count()

        val root = JSONObject()
        root.put("app", "REPUBLIC")
        root.put("format", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("workoutSessions", JSONArray().apply {
            sessions.forEach { s ->
                put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("startedAt", s.startedAt)
                        put("endedAt", s.endedAt ?: 0L)
                        put("totalVolumeKg", s.totalVolumeKg)
                        put("totalSets", s.totalSets)
                        put("totalReps", s.totalReps)
                        put("notes", s.notes)
                    }
                )
            }
        })
        root.put("workoutSets", JSONArray().apply {
            setRows.forEach { set ->
                put(
                    JSONObject().apply {
                        put("sessionId", set.sessionId)
                        put("exercise", set.exerciseName)
                        put("setIndex", set.setIndex)
                        put("weightKg", set.weightKg)
                        put("reps", set.reps)
                        put("completed", set.completed)
                    }
                )
            }
        })
        root.put("personalRecords", JSONArray().apply {
            records.forEach { r ->
                put(
                    JSONObject().apply {
                        put("exercise", r.exerciseName)
                        put("kind", r.kind)
                        put("value", r.value)
                        put("achievedAt", r.achievedAt)
                    }
                )
            }
        })
        root.put("dailyHealth", JSONArray().apply {
            daily.forEach { d ->
                put(
                    JSONObject().apply {
                        put("date", d.date)
                        put("steps", d.steps ?: JSONObject.NULL)
                        put("distanceMeters", d.distanceMeters ?: JSONObject.NULL)
                        put("activeCalories", d.activeCalories ?: JSONObject.NULL)
                        put("totalCalories", d.totalCalories ?: JSONObject.NULL)
                        put("restingHeartRate", d.restingHeartRate ?: JSONObject.NULL)
                        put("sleepMinutes", d.sleepMinutes ?: JSONObject.NULL)
                    }
                )
            }
        })
        root.put("importedSessions", JSONArray().apply {
            workouts.forEach { w ->
                put(
                    JSONObject().apply {
                        put("title", w.title)
                        put("startTime", w.startTime)
                        put("durationMinutes", w.durationMinutes)
                        put("source", w.sourceName)
                    }
                )
            }
        })
        root.put("trainingPlanCount", planCount)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val file = File(dir, "republic-export-$stamp.json")
        file.writeText(root.toString(2))
        file
    }

    fun shareUri(file: File): android.net.Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
