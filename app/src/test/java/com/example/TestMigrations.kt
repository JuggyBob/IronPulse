package com.example

import androidx.room.migration.Migration
import com.example.data.db.AppDatabase

/**
 * The single canonical list of Room migrations for the upgrade tests (39-002).
 *
 * This used to be hand-duplicated in DatabaseUpgradePathTest, ExerciseMigrationTest and
 * ExerciseMigration6to7Test, each deriving the current version from its own last entry, so a
 * migration added to production but not to a test list was silently never exercised. Every
 * upgrade test now registers ALL (or the contiguous tail from `from`) from here, referencing
 * the production AppDatabase.MIGRATION_* values directly.
 *
 * When a new migration lands, append it here once. AppDatabase.ALL_MIGRATIONS (production
 * source of truth) is being added by the main agent; align this list with it then.
 */
object TestMigrations {

    val ALL: Array<Migration> = arrayOf(
        AppDatabase.MIGRATION_1_2,
        AppDatabase.MIGRATION_2_3,
        AppDatabase.MIGRATION_3_4,
        AppDatabase.MIGRATION_4_5,
        AppDatabase.MIGRATION_5_6,
        AppDatabase.MIGRATION_6_7,
        AppDatabase.MIGRATION_7_8,
        AppDatabase.MIGRATION_8_9,
        AppDatabase.MIGRATION_9_10,
        AppDatabase.MIGRATION_10_11,
        AppDatabase.MIGRATION_11_12,
        AppDatabase.MIGRATION_12_13,
        AppDatabase.MIGRATION_13_14,
        AppDatabase.MIGRATION_14_15,
        AppDatabase.MIGRATION_15_16,
        AppDatabase.MIGRATION_16_17,
        AppDatabase.MIGRATION_17_18,
        AppDatabase.MIGRATION_18_19,
        AppDatabase.MIGRATION_19_20,
        AppDatabase.MIGRATION_20_21,
        AppDatabase.MIGRATION_21_22,
        AppDatabase.MIGRATION_22_23,
        AppDatabase.MIGRATION_23_24,
        AppDatabase.MIGRATION_24_25
    )

    fun from(startVersion: Int): Array<Migration> =
        ALL.filter { it.startVersion >= startVersion }.toTypedArray()

    fun currentVersion(): Int = ALL.last().endVersion
}