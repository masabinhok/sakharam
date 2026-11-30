package com.masabinhok.gati.feature.tracker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.masabinhok.gati.core.common.Money
import com.masabinhok.gati.core.common.parseNumber
import com.masabinhok.gati.core.data.FuelRepository
import com.masabinhok.gati.core.data.OdometerRepository
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.ui.common.plainNumber
import com.masabinhok.gati.ui.navigation.FuelAddRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToLong

enum class FuelInputMode { RUPEES, LITRES }

/** What you've typed so far. Text is kept as typed; numbers are parsed on the fly. */
data class FuelForm(
    val mode: FuelInputMode = FuelInputMode.RUPEES,
    val valueText: String = "",
    val priceText: String = "",
    val odometerText: String = "",
    val fullTank: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val station: String = "",
    val lastOdometer: Double? = null,
) {
    data class Result(val litres: Double, val totalPaisa: Long, val pricePaisa: Long, val odometerKm: Double)

    /** The complete fill-up, or null while something is missing. */
    val result: Result?
        get() {
            val value = valueText.parseNumber()?.takeIf { it > 0 } ?: return null
            val price = priceText.parseNumber()?.takeIf { it > 0 } ?: return null
            val odo = odometerText.parseNumber()?.takeIf { it >= 0 } ?: return null
            val pricePaisa = Money.paisaOf(price)
            return when (mode) {
                FuelInputMode.RUPEES -> Result(value / price, Money.paisaOf(value), pricePaisa, odo)
                FuelInputMode.LITRES -> Result(value, (value * pricePaisa).roundToLong(), pricePaisa, odo)
            }
        }

    val odometerBelowLast: Boolean
        get() = lastOdometer != null && (odometerText.parseNumber() ?: Double.MAX_VALUE) < lastOdometer
}

@HiltViewModel
class FuelAddViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val fuelRepository: FuelRepository,
    private val odometerRepository: OdometerRepository,
) : ViewModel() {

    private val editId: Long = savedStateHandle.toRoute<FuelAddRoute>().id
    val isNew: Boolean = editId == 0L

    private val _form = MutableStateFlow(FuelForm())
    val form: StateFlow<FuelForm> = _form.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = if (isNew) null else fuelRepository.entries.first().firstOrNull { it.id == editId }
            val lastKm = odometerRepository.currentKm.first()
            _form.value = if (existing != null) {
                FuelForm(
                    valueText = plainNumber(Money.rupees(existing.totalPaisa)),
                    priceText = plainNumber(Money.rupees(existing.pricePerLitrePaisa)),
                    odometerText = plainNumber(existing.odometerKm),
                    fullTank = existing.isFullTank,
                    date = existing.at.atZone(ZoneId.systemDefault()).toLocalDate(),
                    station = existing.station,
                )
            } else {
                // Prefill the price you paid last time.
                FuelForm(
                    priceText = fuelRepository.lastPricePaisa()?.let { plainNumber(Money.rupees(it)) }.orEmpty(),
                    lastOdometer = lastKm,
                )
            }
        }
    }

    fun setMode(mode: FuelInputMode) = _form.update { it.copy(mode = mode, valueText = "") }
    fun setValue(text: String) = _form.update { it.copy(valueText = text.filterNumeric()) }
    fun setPrice(text: String) = _form.update { it.copy(priceText = text.filterNumeric()) }
    fun setOdometer(text: String) = _form.update { it.copy(odometerText = text.filterNumeric()) }
    fun setFullTank(full: Boolean) = _form.update { it.copy(fullTank = full) }
    fun setDate(date: LocalDate) = _form.update { it.copy(date = date) }
    fun setStation(text: String) = _form.update { it.copy(station = text) }

    fun save(onSaved: () -> Unit) {
        val f = _form.value
        val r = f.result ?: return
        // Today: use the current time. Other days: noon, so ordering stays sensible.
        val time = if (f.date == LocalDate.now()) LocalTime.now() else LocalTime.NOON
        val at: Instant = f.date.atTime(time).atZone(ZoneId.systemDefault()).toInstant()
        viewModelScope.launch {
            fuelRepository.save(
                FuelEntry(
                    id = editId, at = at, odometerKm = r.odometerKm, litres = r.litres,
                    pricePerLitrePaisa = r.pricePaisa, totalPaisa = r.totalPaisa,
                    isFullTank = f.fullTank, station = f.station.trim(),
                ),
            )
            onSaved()
        }
    }

    /** Keeps only digits (ASCII or Nepali), dot and comma. */
    private fun String.filterNumeric() = filter { it.isDigit() || it == '.' || it == ',' }
}
