package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EthernetConnectionEntity::class,
        SpeedTestEntity::class,
        NetworkDiagnosticEntity::class,
        TrafficHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EtherLinkDatabase : RoomDatabase() {
    abstract fun etherLinkDao(): EtherLinkDao

    companion object {
        @Volatile
        private var instance: EtherLinkDatabase? = null

        fun getInstance(context: Context): EtherLinkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EtherLinkDatabase::class.java,
                    "etherlink.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    instance = it
                }
            }
        }
    }
}
