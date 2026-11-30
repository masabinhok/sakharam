package com.masabinhok.gati.core.model

/**
 * Starting maintenance intervals for a 125 cc scooter.
 *
 * ⚠️ These are typical values for 125 cc scooters, NOT yet checked
 * against your owner's manual. Every value can be edited in the app
 * (Scooty → Health → tap a part). Update this file once verified.
 */
object DefaultIntervals {
    val parts: List<PartInterval> = listOf(
        PartInterval(Part.ENGINE_OIL, intervalKm = 4_000, intervalMonths = 12),
        PartInterval(Part.AIR_FILTER, intervalKm = 12_000, intervalMonths = 24),
        PartInterval(Part.SPARK_PLUG, intervalKm = 8_000, intervalMonths = 24),
        PartInterval(Part.CVT_BELT, intervalKm = 24_000, intervalMonths = 48),
        PartInterval(Part.BRAKE_SHOES, intervalKm = 12_000, intervalMonths = 24),
        PartInterval(Part.TYRE_FRONT, intervalKm = 20_000, intervalMonths = 48),
        PartInterval(Part.TYRE_REAR, intervalKm = 15_000, intervalMonths = 48),
        PartInterval(Part.BATTERY, intervalKm = null, intervalMonths = 24),
    )

    /** First oil change on a new scooter. */
    const val FIRST_OIL_CHANGE_KM = 1_000

    /** General service every N days / km. */
    const val SERVICE_DAYS = 120
    const val SERVICE_KM = 4_000

    const val TYRE_PRESSURE_DAYS = 14
}
