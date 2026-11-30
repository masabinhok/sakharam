package com.masabinhok.gati.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.Tone
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** How soon a paper expires, worked out from today's date. */
sealed interface Expiry {
    data object Unknown : Expiry
    data class Expired(val daysAgo: Int) : Expiry
    data class Soon(val daysLeft: Int) : Expiry
    data class Valid(val until: LocalDate) : Expiry

    val tone: Tone
        get() = when (this) {
            Unknown -> Tone.NEUTRAL
            is Expired -> Tone.BAD
            is Soon -> Tone.ATTENTION
            is Valid -> Tone.GOOD
        }

    /** Sort key: most urgent first. */
    val urgency: Long
        get() = when (this) {
            is Expired -> -1_000L - daysAgo
            is Soon -> daysLeft.toLong()
            is Valid -> 1_000L
            Unknown -> 10_000L
        }

    companion object {
        /** "Soon" means within this many days. */
        const val WARNING_DAYS = 30

        fun of(expiresOn: LocalDate?, today: LocalDate = LocalDate.now()): Expiry {
            expiresOn ?: return Unknown
            val days = ChronoUnit.DAYS.between(today, expiresOn).toInt()
            return when {
                days < 0 -> Expired(-days)
                days <= WARNING_DAYS -> Soon(days)
                else -> Valid(expiresOn)
            }
        }
    }
}

@Composable
fun Expiry.label(): String {
    val f = LocalDateFormatter.current
    return when (this) {
        Expiry.Unknown -> stringResource(R.string.expiry_unknown)
        is Expiry.Expired -> pluralStringResource(R.plurals.expiry_expired_days, daysAgo, f.number(daysAgo))
        is Expiry.Soon ->
            if (daysLeft == 0) stringResource(R.string.expiry_today)
            else pluralStringResource(R.plurals.expiry_in_days, daysLeft, f.number(daysLeft))
        is Expiry.Valid -> stringResource(R.string.expiry_valid_until, f.bs(until))
    }
}
