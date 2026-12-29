package com.heruteguhapriyant.tasky.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit Room migrations for TaskyDatabase.
 * Never use fallbackToDestructiveMigration() (PRD 4.7).
 */
object DatabaseMigrations {

    /**
     * Migrates TaskyDatabase from v1 (categories, tasks) to v2:
     * - Creates `goals`, `projects`, `reminders`, `recurring_tasks` tables + indices
     * - Adds nullable `projectId` and `goalId` columns with ON DELETE SET NULL FKs + indices to `tasks`
     *   while preserving 100% of existing V1 rows.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Create goals table
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `goals` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `description` TEXT,
                    `targetDate` INTEGER,
                    `status` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_status` ON `goals` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_targetDate` ON `goals` (`targetDate`)")

            // 2. Create projects table (references goals)
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `projects` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT,
                    `goalId` INTEGER,
                    `status` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_goalId` ON `projects` (`goalId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_status` ON `projects` (`status`)")

            // 3. Rebuild tasks table to add nullable projectId & goalId with foreign keys safely on all API >= 26
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasks_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `description` TEXT,
                    `categoryId` INTEGER NOT NULL,
                    `projectId` INTEGER,
                    `goalId` INTEGER,
                    `status` TEXT NOT NULL,
                    `priority` TEXT NOT NULL,
                    `dueDate` INTEGER,
                    `hasDueTime` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `completedAt` INTEGER,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `tasks_new` (
                    `id`, `title`, `description`, `categoryId`, `projectId`, `goalId`,
                    `status`, `priority`, `dueDate`, `hasDueTime`, `createdAt`, `updatedAt`, `completedAt`
                )
                SELECT
                    `id`, `title`, `description`, `categoryId`, NULL, NULL,
                    `status`, `priority`, `dueDate`, `hasDueTime`, `createdAt`, `updatedAt`, `completedAt`
                FROM `tasks`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `tasks`")
            db.execSQL("ALTER TABLE `tasks_new` RENAME TO `tasks`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_categoryId` ON `tasks` (`categoryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_projectId` ON `tasks` (`projectId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_goalId` ON `tasks` (`goalId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_status` ON `tasks` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dueDate` ON `tasks` (`dueDate`)")

            // 4. Create reminders table (references tasks)
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reminders` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `taskId` INTEGER,
                    `title` TEXT NOT NULL,
                    `hour` INTEGER NOT NULL,
                    `minute` INTEGER NOT NULL,
                    `triggerAtMillis` INTEGER,
                    `repeatType` TEXT NOT NULL,
                    `repeatDays` TEXT NOT NULL,
                    `isEnabled` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_taskId` ON `reminders` (`taskId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_isEnabled` ON `reminders` (`isEnabled`)")

            // 5. Create recurring_tasks table (references tasks)
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_tasks` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `taskId` INTEGER NOT NULL,
                    `frequency` TEXT NOT NULL,
                    `interval` INTEGER NOT NULL,
                    `daysOfWeek` TEXT NOT NULL,
                    `endDate` INTEGER,
                    `isActive` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_tasks_taskId` ON `recurring_tasks` (`taskId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_tasks_isActive` ON `recurring_tasks` (`isActive`)")
        }
    }
}

