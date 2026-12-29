package com.heruteguhapriyant.tasky.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.heruteguhapriyant.tasky.data.local.migration.DatabaseMigrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class TaskyMigrationTest {

    companion object {
        private const val TEST_DB = "tasky-migration-test.db"
    }

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TaskyDatabase::class.java
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2_preservesV1Data_andSupportsV2Relations() {
        val now = 1_750_000_000_000L

        // Create database at version 1 and seed existing V1 category & task
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                "INSERT INTO categories (id, name, icon, isSystem, createdAt) VALUES (1, 'Study', '📚', 0, $now)"
            )
            execSQL(
                """
                INSERT INTO tasks (id, title, description, categoryId, status, priority, dueDate, hasDueTime, createdAt, updatedAt, completedAt)
                VALUES (10, 'Belajar Room Migration', 'Uji migrasi 1 ke 2', 1, 'TODO', 'HIGH', NULL, 0, $now, $now, NULL)
                """.trimIndent()
            )
            close()
        }

        // Run MIGRATION_1_2 and validate schema against exported 2.json
        val db = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            DatabaseMigrations.MIGRATION_1_2
        )

        // Verify V1 task is preserved with nullable projectId & goalId = NULL
        db.query("SELECT id, title, priority, projectId, goalId FROM tasks WHERE id = 10").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(10, cursor.getInt(0))
            assertEquals("Belajar Room Migration", cursor.getString(1))
            assertEquals("HIGH", cursor.getString(2))
            assertTrue(cursor.isNull(3))
            assertTrue(cursor.isNull(4))
        }

        // Verify V2 tables & FK constraints (SET NULL on project/goal delete, CASCADE on task delete)
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL(
            "INSERT INTO goals (id, title, description, targetDate, status, createdAt, updatedAt) VALUES (1, 'Belajar Kotlin', NULL, NULL, 'ACTIVE', $now, $now)"
        )
        db.execSQL(
            "INSERT INTO projects (id, name, description, goalId, status, createdAt, updatedAt) VALUES (1, 'Membuat To-Do App', NULL, 1, 'ACTIVE', $now, $now)"
        )
        db.execSQL("UPDATE tasks SET projectId = 1, goalId = 1 WHERE id = 10")
        db.execSQL(
            "INSERT INTO reminders (id, taskId, title, hour, minute, triggerAtMillis, repeatType, repeatDays, isEnabled, createdAt, updatedAt) VALUES (1, 10, 'Belajar Kotlin', 9, 0, NULL, 'DAILY', '', 1, $now, $now)"
        )
        db.execSQL(
            "INSERT INTO recurring_tasks (id, taskId, frequency, interval, daysOfWeek, endDate, isActive, createdAt, updatedAt) VALUES (1, 10, 'DAILY', 1, '', NULL, 1, $now, $now)"
        )

        // Deleting project should SET NULL on tasks.projectId without deleting task
        db.execSQL("DELETE FROM projects WHERE id = 1")
        db.query("SELECT projectId, goalId FROM tasks WHERE id = 10").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
            assertEquals(1, cursor.getInt(1))
        }

        // Deleting task should CASCADE delete reminders & recurring_tasks
        db.execSQL("DELETE FROM tasks WHERE id = 10")
        db.query("SELECT COUNT(*) FROM reminders").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM recurring_tasks").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }

        db.close()
    }
}

