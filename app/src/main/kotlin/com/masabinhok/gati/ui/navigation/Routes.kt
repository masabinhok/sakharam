package com.masabinhok.gati.ui.navigation

import kotlinx.serialization.Serializable

// Every screen has a route: a small serializable class. Navigation is
// type-safe: `navController.navigate(PaperDetailRoute("LICENCE"))`.

// The four bottom tabs
@Serializable data object HomeRoute
@Serializable data object ScootyRoute
@Serializable data object RidesRoute
@Serializable data object MeRoute

// Other screens
@Serializable data object OnboardingRoute
@Serializable data object ProfileRoute
@Serializable data object GalleryRoute
@Serializable data object ShareCardRoute
@Serializable data object PapersRoute
@Serializable data class PaperDetailRoute(val type: String)
@Serializable data class PhotoViewerRoute(val owner: String, val ownerId: Long, val photoId: Long)
@Serializable data object BatteryGuideRoute

// Phase 2: tracker
@Serializable data object FuelLogRoute
/** id = 0 means a new fill-up. */
@Serializable data class FuelAddRoute(val id: Long = 0)
@Serializable data object MileageRoute
@Serializable data object CostsRoute
@Serializable data object HealthRoute
@Serializable data object ServiceRoute
@Serializable data object ServiceAddRoute
@Serializable data object RemindersRoute
@Serializable data object TipsRoute
@Serializable data class TipDetailRoute(val id: String)

// Phase 3: bucket list and memories
@Serializable data class PlaceDetailRoute(val id: Long)
/** id = 0 means a new place. */
@Serializable data class PlaceEditRoute(val id: Long = 0)
@Serializable data class MarkVisitedRoute(val placeId: Long)

// Phase 4: offline map, recording, trips and routes
@Serializable data object MapPackRoute
@Serializable data object RecordRoute
@Serializable data class SaveRideRoute(val rideId: Long)
@Serializable data class TripDetailRoute(val id: Long)
@Serializable data class RouteDetailRoute(val id: Long)
@Serializable data object MemoriesMapRoute
@Serializable data object MapReportsRoute

// Phase 5: riding mode on a saved route
/** routeId = 0 means "show the ride already in progress" (from the notification). */
@Serializable data class RideRouteRoute(val routeId: Long = 0)
/** Plan a route by search, tapping points, or a shared Google Maps link. [search] focuses the search box. */
@Serializable data class PlanRouteRoute(val link: String? = null, val search: Boolean = false)

// Phase 6
@Serializable data object ParkingRoute
@Serializable data object StatsRoute
@Serializable data object BackupRoute
