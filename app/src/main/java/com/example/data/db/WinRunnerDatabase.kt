package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WinePrefixEntity::class,
        PrefixSnapshotEntity::class,
        InspectionRecordEntity::class,
        SecurityCheckEntity::class,
        TestStepEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WinRunnerDatabase : RoomDatabase() {
    abstract fun dao(): WinRunnerDao

    companion object {
        @Volatile
        private var INSTANCE: WinRunnerDatabase? = null

        fun getInstance(context: Context): WinRunnerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WinRunnerDatabase::class.java,
                    "winrunner_lab.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
