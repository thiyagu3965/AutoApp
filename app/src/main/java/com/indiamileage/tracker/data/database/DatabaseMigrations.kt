package com.indiamileage.tracker.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Non-destructive Room migrations.
 *
 * Policy: Never use fallbackToDestructiveMigration(). Always add an explicit Migration
 * for every schema version increment and cover it in RoomDatabaseAndMigrationTest.
 */
object DatabaseMigrations {

    /**
     * Example template migration (v1 -> v2) kept ready for future non-destructive upgrades
     * that add vehicle archival metadata without modifying existing user rows.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE vehicles ADD COLUMN lastBackupReminderMillis INTEGER")
        }
    }

    /** Active migrations registered with the current schema version (v1). */
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
