package com.masabinhok.gati.feature.tracker

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.masabinhok.gati.R
import com.masabinhok.gati.core.common.CostCategory
import com.masabinhok.gati.core.data.notify.ReminderWorker
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.Reminder
import com.masabinhok.gati.core.model.ReminderType

// Names, icons and colours for tracker values, kept in one place.

/** Part names live in core:data (the reminder worker needs them too). */
@Composable
fun Part.label(): String = stringResource(ReminderWorker.partName(this))

val Part.icon: ImageVector
    get() = when (this) {
        Part.ENGINE_OIL -> Icons.Rounded.OilBarrel
        Part.AIR_FILTER -> Icons.Rounded.Air
        Part.SPARK_PLUG -> Icons.Rounded.Bolt
        Part.CVT_BELT -> Icons.Rounded.Sync
        Part.BRAKE_SHOES -> Icons.Rounded.StopCircle
        Part.TYRE_FRONT, Part.TYRE_REAR -> Icons.Rounded.RadioButtonUnchecked
        Part.BATTERY -> Icons.Rounded.BatteryFull
    }

@Composable
fun CostCategory.label(): String = stringResource(
    when (this) {
        CostCategory.FUEL -> R.string.cost_fuel
        CostCategory.SERVICE -> R.string.cost_service
        CostCategory.PARTS -> R.string.cost_parts
        CostCategory.TAX -> R.string.cost_tax
        CostCategory.INSURANCE -> R.string.cost_insurance
        CostCategory.PARKING -> R.string.cost_parking
        CostCategory.OTHER -> R.string.cost_other
    },
)

@Composable
fun ExpenseCategory.label(): String = CostCategory.of(this).label()

/** Fixed chart colours that read well on both dark and light backgrounds. */
val CostCategory.color: Color
    get() = when (this) {
        CostCategory.FUEL -> Color(0xFF0F8B8D)
        CostCategory.SERVICE -> Color(0xFF1E9E61)
        CostCategory.PARTS -> Color(0xFF6F9BD1)
        CostCategory.TAX -> Color(0xFFB38AD9)
        CostCategory.INSURANCE -> Color(0xFF5BBFCB)
        CostCategory.PARKING -> Color(0xFFD99A8E)
        CostCategory.OTHER -> Color(0xFF8A93A3)
    }

val CostCategory.icon: ImageVector
    get() = when (this) {
        CostCategory.FUEL -> Icons.Rounded.LocalGasStation
        CostCategory.SERVICE -> Icons.Rounded.Build
        CostCategory.PARTS -> Icons.Rounded.Settings
        CostCategory.TAX -> Icons.Rounded.Receipt
        CostCategory.INSURANCE -> Icons.Rounded.Shield
        CostCategory.PARKING -> Icons.Rounded.LocalParking
        CostCategory.OTHER -> Icons.Rounded.MoreHoriz
    }

@Composable
fun Reminder.label(): String =
    if (type == ReminderType.CUSTOM && title.isNotBlank()) title else stringResource(ReminderWorker.reminderTitleRes(type))
