package com.masabinhok.gati.core.model

/**
 * Default facts for a 125 cc scooter, used to prefill the profile and for the
 * spec card. Everything here can be changed in the profile.
 */
object ScooterDefaults {
    const val MODEL = "125 cc scooter"
    const val COLOUR = ""
    const val TANK_LITRES = 5.3
    const val CLAIMED_KMPL = 48.0

    /** Spec sheet rows: a string-resource key on the left, value on the right. */
    val specs: List<Spec> = listOf(
        Spec(SpecKey.ENGINE, "123.9 cc, fuel injected"),
        Spec(SpecKey.TRANSMISSION, "CVT (automatic)"),
        Spec(SpecKey.TANK, "5.3 L"),
        Spec(SpecKey.MILEAGE, "48 km/l (claimed)"),
        Spec(SpecKey.STARTING, "Self start + kick start"),
        Spec(SpecKey.BRAKES, "Front drum · Rear drum · Combi brake (CBS)"),
        Spec(SpecKey.TYRES, "Tubeless"),
        Spec(SpecKey.WEIGHT, "104 kg kerb"),
    )

    data class Spec(val key: SpecKey, val value: String)

    enum class SpecKey { ENGINE, TRANSMISSION, STARTING, TANK, MILEAGE, BRAKES, TYRES, WEIGHT }
}
