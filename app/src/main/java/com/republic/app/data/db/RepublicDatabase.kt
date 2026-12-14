package com.republic.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        PersonalRecordEntity::class,
        TrainingPlanEntity::class,
        PlanDayEntity::class,
        PlanDayExerciseEntity::class,
        DailyActivityEntity::class,
        ImportedWorkoutEntity::class,
        HeartRateSampleEntity::class,
        PreferenceEntity::class,
        MetricReadingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RepublicDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun sessionDao(): SessionDao
    abstract fun personalRecordDao(): PersonalRecordDao
    abstract fun planDao(): PlanDao
    abstract fun healthCacheDao(): HealthCacheDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        @Volatile
        private var instance: RepublicDatabase? = null

        fun get(context: Context): RepublicDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                RepublicDatabase::class.java,
                "republic.db",
            )
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
