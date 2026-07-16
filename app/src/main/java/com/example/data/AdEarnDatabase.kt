package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserStats::class, WithdrawRequest::class, ActivityLog::class],
    version = 1,
    exportSchema = false
)
abstract class AdEarnDatabase : RoomDatabase() {

    abstract fun adEarnDao(): AdEarnDao

    companion object {
        @Volatile
        private var INSTANCE: AdEarnDatabase? = null

        fun getDatabase(context: Context): AdEarnDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AdEarnDatabase::class.java,
                    "adearn_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
