package com.republic.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.republic.app.data.db.DailyActivityEntity
import com.republic.app.data.db.HeartRateSampleEntity
import com.republic.app.data.db.RepublicDatabase
import com.republic.app.data.repo.StartExercise
import com.republic.app.data.repo.WorkoutRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RepublicApp::class)
class RepublicSmokeTest {

    private lateinit var db: RepublicDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RepublicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorkoutRepository(
            exerciseDao = db.exerciseDao(),
            routineDao = db.routineDao(),
            sessionDao = db.sessionDao(),
            prDao = db.personalRecordDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsLibraryAndSavesAWorkoutWithPersonalRecords() = runBlocking {
        repository.seedLibraryIfEmpty()
        assertTrue(db.exerciseDao().count() > 20)

        val bench = db.exerciseDao().all().first { it.name == "Barbell Bench Press" }
        val sessionId = repository.startSession(
            name = "Push day",
            routineId = null,
            planned = listOf(StartExercise(bench.id, bench.name, sets = 3, reps = 8)),
        )

        val planned = db.sessionDao().sets(sessionId)
        assertEquals(3, planned.size)

        planned.forEach { repository.updateSet(it.copy(weightKg = 60.0, reps = 8)) }
        db.sessionDao().sets(sessionId).forEach { repository.toggleSet(it) }

        val summary = repository.finishSession(sessionId)
        assertNotNull(summary)
        assertEquals(3, summary!!.sets)
        assertEquals(24, summary.reps)
        assertEquals(1440.0, summary.volumeKg, 0.01)
        assertTrue(summary.newRecords >= 1)

        val history = db.sessionDao().completedAll()
        assertEquals(1, history.size)
        assertEquals(1440.0, history.first().totalVolumeKg, 0.01)
    }

    @Test
    fun dailyActivityAndHeartRateDoNotDuplicate() = runBlocking {
        val dao = db.healthCacheDao()
        dao.upsert(listOf(DailyActivityEntity(date = "2026-01-01", steps = 1000)))
        dao.upsert(listOf(DailyActivityEntity(date = "2026-01-01", steps = 2500, distanceMeters = 2000.0)))
        assertEquals(1, dao.all().size)
        assertEquals(2500L, dao.byDate("2026-01-01")?.steps)

        val sample = HeartRateSampleEntity("record-1-0", 1000L, 62, "com.example.watch")
        dao.insertHeartRate(listOf(sample))
        dao.insertHeartRate(listOf(sample))
        assertEquals(1, dao.heartRateSince(0L).size)
    }

    @Test
    fun mainActivityStarts() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }
}
