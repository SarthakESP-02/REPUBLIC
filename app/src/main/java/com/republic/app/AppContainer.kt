package com.republic.app

import android.app.Application
import android.content.Context
import com.republic.app.data.db.RepublicDatabase
import com.republic.app.data.export.DataExportService
import com.republic.app.data.health.HealthConnectGateway
import com.republic.app.data.health.HealthRepository
import com.republic.app.data.prefs.PreferencesRepository
import com.republic.app.data.repo.PlanRepository
import com.republic.app.data.repo.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db = RepublicDatabase.get(app)

    val preferences = PreferencesRepository(db.preferenceDao(), scope)
    val healthGateway = HealthConnectGateway(app)
    val healthRepository = HealthRepository(app, healthGateway, db.healthCacheDao(), preferences)
    val workoutRepository = WorkoutRepository(
        exerciseDao = db.exerciseDao(),
        routineDao = db.routineDao(),
        sessionDao = db.sessionDao(),
        prDao = db.personalRecordDao(),
    )
    val planRepository = PlanRepository(db.planDao())
    val exportService = DataExportService(
        context = app,
        sessionDao = db.sessionDao(),
        prDao = db.personalRecordDao(),
        healthCacheDao = db.healthCacheDao(),
        planDao = db.planDao(),
    )
    private val database = db

    fun seedOnLaunch() {
        scope.launch {
            workoutRepository.seedLibraryIfEmpty()
            planRepository.seedTemplatesIfEmpty()
        }
    }
}

class RepublicApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.seedOnLaunch()
    }
}
