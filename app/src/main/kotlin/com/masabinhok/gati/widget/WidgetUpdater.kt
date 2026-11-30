package com.masabinhok.gati.widget

import android.content.Context
import com.masabinhok.gati.core.data.FuelRepository
import com.masabinhok.gati.core.data.ReminderRepository
import com.masabinhok.gati.core.data.TripRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** While the app runs, refreshes the widgets shortly after fuel, trips or reminders change. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fuel: FuelRepository,
    private val trips: TripRepository,
    private val reminders: ReminderRepository,
) {
    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            merge(fuel.entries.drop(1), trips.trips.drop(1), reminders.reminders.drop(1))
                .debounce(2_000)
                .collect { updateAllWidgets(context) }
        }
    }
}
