package com.jewale.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConnectionEntity::class,
        ThreatEntity::class,
        CallerEntity::class,
        ScanEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JewaleDatabase : RoomDatabase() {
    abstract fun connectionDao(): ConnectionDao
    abstract fun threatDao(): ThreatDao
    abstract fun callerDao(): CallerDao
    abstract fun scanDao(): ScanDao

    companion object {
        @Volatile
        private var INSTANCE: JewaleDatabase? = null

        fun getInstance(context: Context): JewaleDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JewaleDatabase::class.java,
                    "jewale_security.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
