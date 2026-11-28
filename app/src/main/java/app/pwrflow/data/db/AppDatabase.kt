package app.pwrflow.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FocusSessionEntity::class, TaskEntity::class, SubjectEntity::class, ExamResultEntity::class, StudyPlanEntity::class],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun taskDao(): TaskDao
    abstract fun subjectDao(): SubjectDao
    abstract fun examDao(): ExamDao
    abstract fun studyPlanDao(): StudyPlanDao

    companion object {
        const val NAME = "pwrflow.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4)
                .addCallback(SeedCallback)
                .build()
    }

    /** Fresh installs start with the default YKS subjects. */
    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            Migrations.insertDefaultSubjects(db, System.currentTimeMillis())
        }
    }
}
