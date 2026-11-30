package com.masabinhok.gati.core.model

import java.time.Instant
import java.time.LocalDate

/*
 * Phase 2 models: fuel, costs, service, parts, reminders.
 *
 * Money is always stored in PAISA (1 rupee = 100 paisa) as a Long, so adding
 * up costs never suffers from floating-point rounding (0.1 + 0.2 != 0.3).
 */

/** One fill-up at the pump. */
data class FuelEntry(
    val id: Long = 0,
    val at: Instant,
    /** Odometer reading in km when you filled up. */
    val odometerKm: Double,
    val litres: Double,
    val pricePerLitrePaisa: Long,
    val totalPaisa: Long,
    /** Did you fill the tank to the top? Only full-to-full fills give accurate mileage. */
    val isFullTank: Boolean,
    val station: String = "",
)

/** Non-fuel spending. Fuel costs come from [FuelEntry] directly. */
enum class ExpenseCategory { SERVICE, PARTS, TAX, INSURANCE, PARKING, OTHER }

data class Expense(
    val id: Long = 0,
    val date: LocalDate,
    val category: ExpenseCategory,
    val amountPaisa: Long,
    val note: String = "",
    /** Set when the expense was created by a service record (so they stay in sync). */
    val serviceId: Long? = null,
)

/** Parts whose wear Gati tracks. Brake shoes = drum brakes front and rear. */
enum class Part { ENGINE_OIL, AIR_FILTER, SPARK_PLUG, CVT_BELT, BRAKE_SHOES, TYRE_FRONT, TYRE_REAR, BATTERY }

/** How often a part should be changed: whichever of km or months comes first. */
data class PartInterval(val part: Part, val intervalKm: Int?, val intervalMonths: Int?)

data class PartChange(
    val id: Long = 0,
    val part: Part,
    val date: LocalDate,
    val odometerKm: Double,
    val serviceId: Long? = null,
)

data class ServiceRecord(
    val id: Long = 0,
    val date: LocalDate,
    val odometerKm: Double,
    val workshop: String = "",
    val costPaisa: Long = 0,
    val notes: String = "",
    val partsChanged: List<Part> = emptyList(),
)

enum class ReminderType { SERVICE, OIL, TAX, INSURANCE, LICENCE, TYRE_PRESSURE, CUSTOM }

/**
 * A reminder fires when [dueDate] arrives OR the odometer passes [dueKm].
 * If [repeatDays] / [repeatKm] are set, it rolls forward after you mark it done.
 */
data class Reminder(
    val id: Long = 0,
    val type: ReminderType,
    val title: String = "",
    val dueDate: LocalDate? = null,
    val dueKm: Double? = null,
    val repeatDays: Int? = null,
    val repeatKm: Int? = null,
    val enabled: Boolean = true,
    val lastNotifiedOn: LocalDate? = null,
)
