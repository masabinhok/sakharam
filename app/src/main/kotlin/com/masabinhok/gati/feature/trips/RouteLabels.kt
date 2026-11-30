package com.masabinhok.gati.feature.trips

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.masabinhok.gati.R
import com.masabinhok.gati.core.model.Maneuver
import com.masabinhok.gati.core.model.MapErrorType
import com.masabinhok.gati.core.model.RouteStep
import com.masabinhok.gati.core.model.RouteSource
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Link

/** The arrow for each kind of turn (also used, huge, in riding mode). */
val Maneuver.icon: ImageVector
    get() = when (this) {
        Maneuver.DEPART -> Icons.Rounded.TripOrigin
        Maneuver.STRAIGHT -> Icons.Rounded.Straight
        Maneuver.SLIGHT_LEFT, Maneuver.KEEP_LEFT -> Icons.Rounded.TurnSlightLeft
        Maneuver.LEFT -> Icons.Rounded.TurnLeft
        Maneuver.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
        Maneuver.SLIGHT_RIGHT, Maneuver.KEEP_RIGHT -> Icons.Rounded.TurnSlightRight
        Maneuver.RIGHT -> Icons.Rounded.TurnRight
        Maneuver.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
        Maneuver.U_TURN -> Icons.Rounded.UTurnLeft
        Maneuver.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
        Maneuver.MERGE -> Icons.Rounded.Merge
        Maneuver.ARRIVE -> Icons.Rounded.Flag
    }

/** Short label: "Turn left". */
@Composable
fun Maneuver.label(): String = stringResource(
    when (this) {
        Maneuver.DEPART -> R.string.mv_depart
        Maneuver.STRAIGHT -> R.string.mv_straight
        Maneuver.SLIGHT_LEFT -> R.string.mv_slight_left
        Maneuver.LEFT -> R.string.mv_left
        Maneuver.SHARP_LEFT -> R.string.mv_sharp_left
        Maneuver.SLIGHT_RIGHT -> R.string.mv_slight_right
        Maneuver.RIGHT -> R.string.mv_right
        Maneuver.SHARP_RIGHT -> R.string.mv_sharp_right
        Maneuver.U_TURN -> R.string.mv_u_turn
        Maneuver.ROUNDABOUT -> R.string.mv_roundabout
        Maneuver.MERGE -> R.string.mv_merge
        Maneuver.KEEP_LEFT -> R.string.mv_keep_left
        Maneuver.KEEP_RIGHT -> R.string.mv_keep_right
        Maneuver.ARRIVE -> R.string.mv_arrive
    },
)

/** Valhalla's English instruction if we have one, else our own label (+ street). */
@Composable
fun RouteStep.displayText(): String =
    instruction.ifBlank { if (street.isNotBlank()) "${maneuver.label()} · $street" else maneuver.label() }

@Composable
fun MapErrorType.label(): String = stringResource(
    when (this) {
        MapErrorType.MISSING_ROAD -> R.string.maperr_missing_road
        MapErrorType.WRONG_ONE_WAY -> R.string.maperr_one_way
        MapErrorType.WRONG_NAME -> R.string.maperr_name
        MapErrorType.ROAD_CLOSED -> R.string.maperr_closed
        MapErrorType.OTHER -> R.string.maperr_other
    },
)

/** Distinct colours for comparing routes of one trip on the map. */
val RouteColors = listOf(Color(0xFF0F8B8D), Color(0xFFE29A1E), Color(0xFF2563EB), Color(0xFFB05CC9), Color(0xFFD9564F))

/** How a route was added: recorded, tapped on the map, or from a Google link. */
val RouteSource.icon: ImageVector
    get() = when (this) {
        RouteSource.RECORDED -> Icons.Rounded.FiberManualRecord
        RouteSource.TAPPED -> Icons.Rounded.TouchApp
        RouteSource.GOOGLE_LINK -> Icons.Rounded.Link
    }
