package com.masabinhok.gati.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.Mileage
import com.masabinhok.gati.core.common.Money
import com.masabinhok.gati.core.common.usualDurationS
import com.masabinhok.gati.core.data.FuelRepository
import com.masabinhok.gati.core.data.OdometerRepository
import com.masabinhok.gati.core.data.ReminderRepository
import com.masabinhok.gati.core.data.TripRepository
import com.masabinhok.gati.core.data.isDue
import com.masabinhok.gati.core.data.notify.ReminderWorker
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/*
 * Home-screen widgets, built with Jetpack Glance (Compose-like code that
 * becomes a normal Android widget). They read the same data as the app and
 * refresh when it changes (see WidgetUpdater).
 */

/** Lets widgets (which Hilt can't inject directly) reach our repositories. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun trips(): TripRepository
    fun fuel(): FuelRepository
    fun reminders(): ReminderRepository
    fun odometer(): OdometerRepository
}

private fun Context.entry() = EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

private val Background = ColorProvider(Color(0xFFFFFFFF))
private val Text = ColorProvider(Color(0xFF12181C))
private val Muted = ColorProvider(Color(0xFF5F6B73))
private val Accent = ColorProvider(Color(0xFF0F8B8D))

private fun open(context: Context, link: String) =
    actionStartActivity(Intent(Intent.ACTION_VIEW, link.toUri()).setPackage(context.packageName))

@Composable
private fun Card(onClick: androidx.glance.action.Action, content: @Composable () -> Unit) {
    Column(
        GlanceModifier.fillMaxSize().background(Background).cornerRadius(24.dp).padding(14.dp).clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Label(text: String) = Text(text, style = TextStyle(color = Muted, fontSize = 12.sp))

@Composable
private fun Big(text: String, color: ColorProvider = Text) = Text(text, style = TextStyle(color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold), maxLines = 1)

/** Daily route: one tap starts riding mode on your pinned trip. */
class DailyRouteWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val trips = context.entry().trips()
        val daily = trips.trips.first().firstOrNull { it.trip.isDaily }
        val route = daily?.routes?.minByOrNull { it.durationS }
        val usual = daily?.let { usualDurationS(trips.runDurations(it.trip.id), LocalTime.now().hour) } ?: route?.durationS
        provideContent {
            if (daily == null || route == null) {
                Card(open(context, "gati://record")) {
                    Label(context.getString(R.string.widget_daily))
                    Text(context.getString(R.string.widget_daily_empty), style = TextStyle(color = Text, fontSize = 14.sp))
                }
            } else {
                Card(open(context, "gati://ride/${route.id}")) {
                    Label(context.getString(R.string.widget_daily))
                    Big(daily.trip.name)
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        context.getString(R.string.widget_daily_go, ((usual ?: 0) + 30) / 60),
                        style = TextStyle(color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    )
                }
            }
        }
    }
}

/** Next service / reminder due. */
class NextServiceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val e = context.entry()
        val km = e.odometer().currentKm.first()
        val reminders = e.reminders().reminders.first().filter { it.enabled }
        val due = reminders.filter { it.isDue(km) }
        val next = due.firstOrNull() ?: reminders.minByOrNull { it.dueDate?.toEpochDay() ?: Long.MAX_VALUE }
        provideContent {
            Card(open(context, "gati://reminders")) {
                Label(context.getString(if (due.isNotEmpty()) R.string.widget_due_now else R.string.widget_next))
                Big(next?.let { r -> r.title.ifBlank { context.getString(ReminderWorker.reminderTitleRes(r.type)) } } ?: "—", if (due.isNotEmpty()) Accent else Text)
                next?.let { r ->
                    val parts = listOfNotNull(r.dueDate?.toString(), r.dueKm?.let { String.format(Locale.US, "%.0f km", it) })
                    if (parts.isNotEmpty()) Label(parts.joinToString(" · "))
                }
            }
        }
    }
}

/** Fuel spent this month and average mileage; tap to log fuel. */
class MonthlyFuelWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fuel = context.entry().fuel().entries.first()
        val month = YearMonth.now()
        val spent = fuel.filter { YearMonth.from(it.at.atZone(ZoneId.systemDefault())) == month }.sumOf { it.totalPaisa }
        val kmpl = Mileage.average(Mileage.points(fuel))
        provideContent {
            Card(open(context, "gati://fuel/add")) {
                Label(context.getString(R.string.fuel_this_month))
                Big(Money.format(spent), Accent)
                Label(kmpl?.let { String.format(Locale.US, "%.1f km/l · ", it) }.orEmpty() + context.getString(R.string.widget_tap_log))
            }
        }
    }
}

class DailyRouteWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = DailyRouteWidget() }
class NextServiceWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = NextServiceWidget() }
class MonthlyFuelWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = MonthlyFuelWidget() }

/** Refreshes every widget. Called when data changes and once a day. */
suspend fun updateAllWidgets(context: Context) {
    DailyRouteWidget().updateAll(context)
    NextServiceWidget().updateAll(context)
    MonthlyFuelWidget().updateAll(context)
}
