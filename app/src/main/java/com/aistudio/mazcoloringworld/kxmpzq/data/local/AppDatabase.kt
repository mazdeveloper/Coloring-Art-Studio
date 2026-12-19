package com.aistudio.mazcoloringworld.kxmpzq.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SavedDrawingEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedDrawingDao(): SavedDrawingDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE saved_drawings ADD COLUMN sourceAssetPath TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE saved_drawings ADD COLUMN width INTEGER NOT NULL DEFAULT 1024"
                )
                db.execSQL(
                    "ALTER TABLE saved_drawings ADD COLUMN height INTEGER NOT NULL DEFAULT 1024"
                )
                db.execSQL(
                    "ALTER TABLE saved_drawings ADD COLUMN status TEXT NOT NULL DEFAULT 'IN_PROGRESS'"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "maz_coloring_world.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
