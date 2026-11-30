package com.masabinhok.gati.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.masabinhok.gati.core.database.dao.DocumentDao
import com.masabinhok.gati.core.database.dao.ExpenseDao
import com.masabinhok.gati.core.database.dao.FuelDao
import com.masabinhok.gati.core.database.dao.OdometerDao
import com.masabinhok.gati.core.database.dao.PartIntervalDao
import com.masabinhok.gati.core.database.dao.PhotoDao
import com.masabinhok.gati.core.database.dao.PlaceDao
import com.masabinhok.gati.core.database.dao.RideDao
import com.masabinhok.gati.core.database.dao.RouteDao
import com.masabinhok.gati.core.database.dao.ParkingDao
import com.masabinhok.gati.core.database.entity.ParkingSpotEntity
import com.masabinhok.gati.core.database.entity.MapErrorEntity
import com.masabinhok.gati.core.database.entity.RideEntity
import com.masabinhok.gati.core.database.entity.RidePointEntity
import com.masabinhok.gati.core.database.entity.RouteEntity
import com.masabinhok.gati.core.database.entity.RouteStepEntity
import com.masabinhok.gati.core.database.entity.TripEntity
import com.masabinhok.gati.core.database.entity.TripRunEntity
import com.masabinhok.gati.core.database.dao.ReminderDao
import com.masabinhok.gati.core.database.dao.ServiceDao
import com.masabinhok.gati.core.database.dao.TipDao
import com.masabinhok.gati.core.database.dao.VehicleDao
import com.masabinhok.gati.core.database.entity.DocumentEntity
import com.masabinhok.gati.core.database.entity.ExpenseEntity
import com.masabinhok.gati.core.database.entity.FuelEntryEntity
import com.masabinhok.gati.core.database.entity.OdometerReadingEntity
import com.masabinhok.gati.core.database.entity.PartChangeEntity
import com.masabinhok.gati.core.database.entity.PartIntervalEntity
import com.masabinhok.gati.core.database.entity.PhotoEntity
import com.masabinhok.gati.core.database.entity.PlaceEntity
import com.masabinhok.gati.core.database.entity.PackingItemEntity
import com.masabinhok.gati.core.database.entity.MemoryEntity
import com.masabinhok.gati.core.database.entity.ReminderEntity
import com.masabinhok.gati.core.database.entity.ServiceRecordEntity
import com.masabinhok.gati.core.database.entity.TipReadEntity
import com.masabinhok.gati.core.database.entity.VehicleEntity

/**
 * The app's single SQLite database.
 *
 * History (every version's schema is saved in core/database/schemas/):
 *  1: vehicle, photo, document (Phase 1)
 *  2: fuel, expenses, service, parts, reminders, odometer, tips (Phase 2)
 *  3: bucket-list places, packing lists, memories (Phase 3)
 *  4: rides, track points, trips, routes, steps, trip runs, map errors (Phase 4-5)
 *  5: parking spots (Phase 6)
 *
 * When a later phase adds tables, bump [version] and add an AutoMigration.
 * We never wipe your data on upgrade.
 */
@Database(
    entities = [
        VehicleEntity::class, PhotoEntity::class, DocumentEntity::class,
        FuelEntryEntity::class, ExpenseEntity::class, ServiceRecordEntity::class, PartChangeEntity::class,
        PartIntervalEntity::class, ReminderEntity::class, OdometerReadingEntity::class, TipReadEntity::class,
        PlaceEntity::class, PackingItemEntity::class, MemoryEntity::class,
        RideEntity::class, RidePointEntity::class, TripEntity::class, RouteEntity::class, RouteStepEntity::class,
        TripRunEntity::class, MapErrorEntity::class, ParkingSpotEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
    exportSchema = true,
)
abstract class GatiDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun photoDao(): PhotoDao
    abstract fun documentDao(): DocumentDao
    abstract fun fuelDao(): FuelDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun serviceDao(): ServiceDao
    abstract fun partIntervalDao(): PartIntervalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun odometerDao(): OdometerDao
    abstract fun tipDao(): TipDao
    abstract fun placeDao(): PlaceDao
    abstract fun rideDao(): RideDao
    abstract fun routeDao(): RouteDao
    abstract fun parkingDao(): ParkingDao

    companion object {
        const val NAME = "gati.db"
    }
}
