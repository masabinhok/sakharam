package com.masabinhok.gati.core.model

import java.time.LocalDate

/**
 * Your scooter. The app is built around one vehicle, but the database can hold more.
 *
 * Dates are [LocalDate] (a calendar day, no time) because a purchase date
 * has no meaningful hour.
 */
data class Vehicle(
    val id: Long = 0,
    val nickname: String,
    val model: String,
    val colour: String,
    val purchaseDate: LocalDate? = null,
    val plate: String = "",
    val chassisNumber: String = "",
    val engineNumber: String = "",
    /** The photo shown as the big cover image. `null` = use the default photo. */
    val coverPhotoId: Long? = null,
    val tankLitres: Double = ScooterDefaults.TANK_LITRES,
    val claimedKmpl: Double = ScooterDefaults.CLAIMED_KMPL,
)
