package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.PartChange
import com.masabinhok.gati.core.model.PartInterval
import com.masabinhok.gati.core.model.Reminder
import com.masabinhok.gati.core.model.ReminderType
import java.time.Instant
import java.time.LocalDate

// Phase 2 tables. Each entity has asModel()/toEntity() converters next to it.

@Entity(tableName = "fuel_entry", indices = [Index("odometerKm")])
data class FuelEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atMillis: Long,
    val odometerKm: Double,
    val litres: Double,
    val pricePerLitrePaisa: Long,
    val totalPaisa: Long,
    val isFullTank: Boolean,
    val station: String,
)

fun FuelEntryEntity.asModel() = FuelEntry(id, Instant.ofEpochMilli(atMillis), odometerKm, litres, pricePerLitrePaisa, totalPaisa, isFullTank, station)
fun FuelEntry.toEntity() = FuelEntryEntity(id, at.toEpochMilli(), odometerKm, litres, pricePerLitrePaisa, totalPaisa, isFullTank, station)

@Entity(tableName = "expense", indices = [Index("epochDay"), Index("serviceId")])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val category: String,
    val amountPaisa: Long,
    val note: String,
    val serviceId: Long?,
)

fun ExpenseEntity.asModel() = Expense(id, LocalDate.ofEpochDay(epochDay), ExpenseCategory.valueOf(category), amountPaisa, note, serviceId)
fun Expense.toEntity() = ExpenseEntity(id, date.toEpochDay(), category.name, amountPaisa, note, serviceId)

@Entity(tableName = "service_record")
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val odometerKm: Double,
    val workshop: String,
    val costPaisa: Long,
    val notes: String,
)

@Entity(tableName = "part_change", indices = [Index("part"), Index("serviceId")])
data class PartChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val part: String,
    val epochDay: Long,
    val odometerKm: Double,
    val serviceId: Long?,
)

fun PartChangeEntity.asModel() = PartChange(id, Part.valueOf(part), LocalDate.ofEpochDay(epochDay), odometerKm, serviceId)
fun PartChange.toEntity() = PartChangeEntity(id, part.name, date.toEpochDay(), odometerKm, serviceId)

@Entity(tableName = "part_interval")
data class PartIntervalEntity(
    @PrimaryKey val part: String,
    val intervalKm: Int?,
    val intervalMonths: Int?,
)

fun PartIntervalEntity.asModel() = PartInterval(Part.valueOf(part), intervalKm, intervalMonths)
fun PartInterval.toEntity() = PartIntervalEntity(part.name, intervalKm, intervalMonths)

@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val dueEpochDay: Long?,
    val dueKm: Double?,
    val repeatDays: Int?,
    val repeatKm: Int?,
    val enabled: Boolean,
    val lastNotifiedEpochDay: Long?,
)

fun ReminderEntity.asModel() = Reminder(
    id, ReminderType.valueOf(type), title, dueEpochDay?.let(LocalDate::ofEpochDay), dueKm,
    repeatDays, repeatKm, enabled, lastNotifiedEpochDay?.let(LocalDate::ofEpochDay),
)
fun Reminder.toEntity() = ReminderEntity(
    id, type.name, title, dueDate?.toEpochDay(), dueKm, repeatDays, repeatKm, enabled, lastNotifiedOn?.toEpochDay(),
)

/** A plain odometer reading you typed in (outside fuel / service). */
@Entity(tableName = "odometer_reading")
data class OdometerReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atMillis: Long,
    val km: Double,
)

/** Which riding tips you've read. */
@Entity(tableName = "tip_read")
data class TipReadEntity(
    @PrimaryKey val tipId: String,
    val readAtMillis: Long,
)
