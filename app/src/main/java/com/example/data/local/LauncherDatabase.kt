package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE window_groups ADD COLUMN titleStyleKey TEXT NOT NULL DEFAULT 'solid'")
        db.execSQL("ALTER TABLE window_groups ADD COLUMN densityKey TEXT NOT NULL DEFAULT 'auto'")
        db.execSQL("ALTER TABLE window_groups ADD COLUMN borderStyleKey TEXT NOT NULL DEFAULT 'classic'")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE app_assignments ADD COLUMN isNewBadge INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS workspaces (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                displayModeKey TEXT NOT NULL DEFAULT 'inherit',
                windowIdsCsv TEXT NOT NULL,
                sortOrder INTEGER NOT NULL,
                isPreset INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN activeWorkspaceId TEXT")
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN isGrandMinimized INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN showWallpaperBehindDesk INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN quickPhoneKey TEXT")
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN quickMessagesKey TEXT")
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN quickCameraKey TEXT")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workspaces ADD COLUMN minimizedWindowIdsCsv TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE workspaces ADD COLUMN maximizedWindowId TEXT")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workspaces ADD COLUMN layoutModeKey TEXT NOT NULL DEFAULT 'tiled'")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS scroll_states (
                `key` TEXT NOT NULL PRIMARY KEY,
                firstIndex INTEGER NOT NULL DEFAULT 0,
                firstOffset INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS window_positions (
                `key` TEXT NOT NULL PRIMARY KEY,
                xDp REAL NOT NULL DEFAULT 0.0,
                yDp REAL NOT NULL DEFAULT 0.0
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE window_positions ADD COLUMN widthDp REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE window_positions ADD COLUMN heightDp REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE launcher_prefs ADD COLUMN chromeStyleKey TEXT NOT NULL DEFAULT 'win_10'")
        db.execSQL("UPDATE launcher_prefs SET chromeStyleKey = 'win_31' WHERE displayModeKey = 'classic_31'")
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE window_groups ADD COLUMN sortModeKey TEXT NOT NULL DEFAULT 'alpha'")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS app_launches (
                componentKey TEXT NOT NULL PRIMARY KEY,
                lastLaunchedAt INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        WindowGroupEntity::class,
        AppAssignmentEntity::class,
        WorkspaceEntity::class,
        ScrollStateEntity::class,
        WindowPositionEntity::class,
        AppLaunchEntity::class,
        LauncherPrefsEntity::class,
    ],
    version = 9,
    exportSchema = false,
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        fun getInstance(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "desk_launcher.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
