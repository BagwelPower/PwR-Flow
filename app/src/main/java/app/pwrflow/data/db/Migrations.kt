package app.pwrflow.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    /**
     * 1 -> 2: subjects, practice exam results, and per-session subject + manual flag.
     * Existing sessions and tasks are kept untouched; the default YKS subjects are added.
     * SQL mirrors app/schemas/.../2.json exactly so Room's schema validation passes.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `subjectId` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `manual` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_subjectId` ON `focus_sessions` (`subjectId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `subjects` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "`deletedAt` INTEGER, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `exam_results` (`id` TEXT NOT NULL, `examType` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `sectionsJson` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_results_dateEpochDay` ON `exam_results` (`dateEpochDay`)")
            insertDefaultSubjects(db, System.currentTimeMillis())
        }
    }

    /** 2 -> 3: tasks get an optional subject and due date. Existing rows keep NULL for both. */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `tasks` ADD COLUMN `subjectId` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dueDateEpochDay` INTEGER DEFAULT NULL")
        }
    }

    /** 3 -> 4: recurring tasks and the weekly study plan. Existing tasks become non-recurring. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `tasks` ADD COLUMN `repeat` TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE `tasks` ADD COLUMN `lastDoneEpochDay` INTEGER DEFAULT NULL")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `study_plan` (`id` TEXT NOT NULL, `subjectId` TEXT NOT NULL, " +
                    "`dayOfWeek` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "`deletedAt` INTEGER, PRIMARY KEY(`id`))",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_plan_subjectId` ON `study_plan` (`subjectId`)")
        }
    }

    fun insertDefaultSubjects(db: SupportSQLiteDatabase, now: Long) {
        DefaultSubjects.create(now).forEach { s ->
            db.execSQL(
                "INSERT OR IGNORE INTO `subjects` (`id`, `name`, `sortOrder`, `createdAt`, `updatedAt`, `deletedAt`) " +
                    "VALUES (?, ?, ?, ?, ?, NULL)",
                arrayOf<Any>(s.id, s.name, s.sortOrder, s.createdAt, s.updatedAt),
            )
        }
    }
}
