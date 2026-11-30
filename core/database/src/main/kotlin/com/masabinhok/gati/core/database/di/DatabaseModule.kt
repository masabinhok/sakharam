package com.masabinhok.gati.core.database.di

import android.content.Context
import androidx.room.Room
import com.masabinhok.gati.core.database.GatiDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Tells Hilt (our dependency-injection library) how to build the database
 * and its DAOs. Any class can then just ask for a `VehicleDao` in its constructor.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GatiDatabase =
        Room.databaseBuilder(context, GatiDatabase::class.java, GatiDatabase.NAME).build()

    @Provides fun vehicleDao(db: GatiDatabase) = db.vehicleDao()
    @Provides fun photoDao(db: GatiDatabase) = db.photoDao()
    @Provides fun documentDao(db: GatiDatabase) = db.documentDao()
    @Provides fun fuelDao(db: GatiDatabase) = db.fuelDao()
    @Provides fun expenseDao(db: GatiDatabase) = db.expenseDao()
    @Provides fun serviceDao(db: GatiDatabase) = db.serviceDao()
    @Provides fun partIntervalDao(db: GatiDatabase) = db.partIntervalDao()
    @Provides fun reminderDao(db: GatiDatabase) = db.reminderDao()
    @Provides fun odometerDao(db: GatiDatabase) = db.odometerDao()
    @Provides fun tipDao(db: GatiDatabase) = db.tipDao()
    @Provides fun placeDao(db: GatiDatabase) = db.placeDao()
    @Provides fun rideDao(db: GatiDatabase) = db.rideDao()
    @Provides fun routeDao(db: GatiDatabase) = db.routeDao()
    @Provides fun parkingDao(db: GatiDatabase) = db.parkingDao()
}
