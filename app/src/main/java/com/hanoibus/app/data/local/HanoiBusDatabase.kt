package com.hanoibus.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hanoibus.app.data.local.dao.NotificationDao
import com.hanoibus.app.data.local.dao.RouteDao
import com.hanoibus.app.data.local.dao.RoutePolylineDao
import com.hanoibus.app.data.local.dao.RouteStopDao
import com.hanoibus.app.data.local.dao.StopDao
import com.hanoibus.app.data.local.dao.TransactionDao
import com.hanoibus.app.data.local.dao.TransitCardDao
import com.hanoibus.app.data.local.dao.TripHistoryDao
import com.hanoibus.app.data.local.dao.UserDao
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.RoutePolylineEntity
import com.hanoibus.app.data.local.entity.RouteStopEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.TripHistoryEntity
import com.hanoibus.app.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        RouteEntity::class,
        StopEntity::class,
        RouteStopEntity::class,
        RoutePolylineEntity::class,
        TransitCardEntity::class,
        TransactionEntity::class,
        TripHistoryEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HanoiBusDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun routeDao(): RouteDao
    abstract fun stopDao(): StopDao
    abstract fun routeStopDao(): RouteStopDao
    abstract fun routePolylineDao(): RoutePolylineDao
    abstract fun transitCardDao(): TransitCardDao
    abstract fun transactionDao(): TransactionDao
    abstract fun tripHistoryDao(): TripHistoryDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        const val DATABASE_NAME = "hanoibus.db"

        @Volatile
        private var INSTANCE: HanoiBusDatabase? = null

        fun getInstance(context: Context): HanoiBusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HanoiBusDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
