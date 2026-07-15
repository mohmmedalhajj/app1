package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Party::class,
        Order::class,
        OrderProduct::class,
        ProductImage::class,
        Account::class,
        Payment::class,
        Shipment::class,
        ShipmentOrder::class,
        MatchingResult::class,
        MatchingImage::class,
        Delivery::class,
        AuditLog::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sarah_alhaj_business_db"
                )
                    .fallbackToDestructiveMigration() // safe during development
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
