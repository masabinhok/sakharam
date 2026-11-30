package com.masabinhok.gati.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import androidx.navigation.NavDeepLink
import com.masabinhok.gati.core.data.notify.Notifications
import com.masabinhok.gati.feature.tracker.CostsScreen
import com.masabinhok.gati.feature.tracker.FuelAddScreen
import com.masabinhok.gati.feature.tracker.FuelLogScreen
import com.masabinhok.gati.feature.tracker.HealthScreen
import com.masabinhok.gati.feature.tracker.MileageScreen
import com.masabinhok.gati.feature.tracker.RemindersScreen
import com.masabinhok.gati.feature.tracker.ServiceAddScreen
import com.masabinhok.gati.feature.tracker.ServiceScreen
import com.masabinhok.gati.feature.tracker.TipDetailScreen
import com.masabinhok.gati.feature.tracker.TipsScreen
import com.masabinhok.gati.core.model.UserSettings
import com.masabinhok.gati.feature.home.HomeActions
import com.masabinhok.gati.feature.home.HomeScreen
import com.masabinhok.gati.feature.me.BatteryGuideScreen
import com.masabinhok.gati.feature.me.MeScreen
import com.masabinhok.gati.feature.onboarding.OnboardingScreen
import com.masabinhok.gati.feature.papers.PaperDetailScreen
import com.masabinhok.gati.feature.papers.PapersScreen
import com.masabinhok.gati.feature.photos.PhotoViewerScreen
import com.masabinhok.gati.R
import com.masabinhok.gati.feature.mappack.MapPackScreen
import com.masabinhok.gati.feature.backup.BackupScreen
import com.masabinhok.gati.feature.parking.ParkingScreen
import com.masabinhok.gati.feature.stats.StatsScreen
import com.masabinhok.gati.feature.trips.MapReportsScreen
import com.masabinhok.gati.feature.trips.MemoriesMapScreen
import com.masabinhok.gati.feature.trips.PlanRouteScreen
import com.masabinhok.gati.feature.trips.RecordScreen
import com.masabinhok.gati.feature.trips.RidingScreen
import com.masabinhok.gati.feature.trips.RouteDetailScreen
import com.masabinhok.gati.feature.trips.SaveRideScreen
import com.masabinhok.gati.feature.trips.TripDetailScreen
import com.masabinhok.gati.feature.trips.TripsTab
import com.masabinhok.gati.feature.rides.MarkVisitedScreen
import com.masabinhok.gati.feature.rides.PlaceDetailScreen
import com.masabinhok.gati.feature.rides.PlaceEditScreen
import com.masabinhok.gati.feature.rides.RidesScreen
import com.masabinhok.gati.feature.scooty.GalleryScreen
import com.masabinhok.gati.feature.scooty.ProfileScreen
import com.masabinhok.gati.feature.scooty.ScootyScreen
import com.masabinhok.gati.feature.scooty.ShareCardScreen
import com.masabinhok.gati.core.designsystem.motion.GatiMotion

/** All screens and how to move between them. */
@Composable
fun GatiNavHost(
    navController: NavHostController,
    startOnboarding: Boolean,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) OnboardingRoute else HomeRoute,
        modifier = modifier,
        enterTransition = { if (isTabSwitch()) fadeIn(tween(180)) else slideIn(forward = true) },
        exitTransition = { if (isTabSwitch()) fadeOut(tween(120)) else slideOut(forward = true) },
        popEnterTransition = { if (isTabSwitch()) fadeIn(tween(180)) else slideIn(forward = false) },
        popExitTransition = { if (isTabSwitch()) fadeOut(tween(120)) else slideOut(forward = false) },
    ) {
        screen<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(HomeRoute) { popUpTo(OnboardingRoute) { inclusive = true } }
                },
                onRestore = { navController.navigate(BackupRoute) },
            )
        }

        // ── Tabs ──
        screen<HomeRoute> {
            HomeScreen(
                HomeActions(
                    planRoute = { navController.navigate(PlanRouteRoute(search = true)) },
                    ride = { navController.navigateTab(RidesRoute) },
                    startDaily = { routeId -> navController.navigate(RideRouteRoute(routeId)) },
                    record = { navController.navigate(RecordRoute) },
                    logFuel = { navController.navigate(FuelAddRoute()) },
                    park = { navController.navigate(ParkingRoute) },
                    papers = { navController.navigate(PapersRoute) },
                    places = { navController.navigateTab(RidesRoute) },
                    health = { navController.navigate(HealthRoute) },
                    stats = { navController.navigate(StatsRoute) },
                    profile = { navController.navigate(ProfileRoute) },
                    fuel = { navController.navigate(FuelLogRoute) },
                    mileage = { navController.navigate(MileageRoute) },
                    reminders = { navController.navigate(RemindersRoute) },
                    trip = { navController.navigate(TripDetailRoute(it)) },
                ),
            )
        }
        screen<ScootyRoute> {
            ScootyScreen(
                onOpenProfile = { navController.navigate(ProfileRoute) },
                onOpenGallery = { navController.navigate(GalleryRoute) },
                onOpenPapers = { navController.navigate(PapersRoute) },
                onOpenShareCard = { navController.navigate(ShareCardRoute) },
                onOpenTracker = { route -> navController.navigate(route) },
            )
        }
        screen<RidesRoute> {
            RidesScreen(
                onOpenPlace = { navController.navigate(PlaceDetailRoute(it)) },
                onAddPlace = { navController.navigate(PlaceEditRoute()) },
                onOpenPhoto = { owner, ownerId, photoId -> navController.navigate(PhotoViewerRoute(owner, ownerId, photoId)) },
                onOpenMap = { navController.navigate(MemoriesMapRoute) },
                extraTabs = listOf(
                    R.string.rides_tab_trips to { padding ->
                        TripsTab(
                            padding = padding,
                            onRecord = { navController.navigate(RecordRoute) },
                            onPlan = { navController.navigate(PlanRouteRoute()) },
                            onOpenTrip = { navController.navigate(TripDetailRoute(it)) },
                        )
                    },
                ),
            )
        }
        screen<MeRoute> {
            MeScreen(
                settings = settings,
                onOpenBatteryGuide = { navController.navigate(BatteryGuideRoute) },
                onOpenMapPack = { navController.navigate(MapPackRoute) },
                onOpenMapReports = { navController.navigate(MapReportsRoute) },
                onOpenParking = { navController.navigate(ParkingRoute) },
                onOpenStats = { navController.navigate(StatsRoute) },
                onOpenBackup = { navController.navigate(BackupRoute) },
            )
        }

        // ── My Scooty ──
        screen<ProfileRoute> { ProfileScreen(onBack = back, onOpenGallery = { navController.navigate(GalleryRoute) }) }
        screen<GalleryRoute> {
            GalleryScreen(
                onBack = back,
                onOpenPhoto = { owner, ownerId, photoId -> navController.navigate(PhotoViewerRoute(owner, ownerId, photoId)) },
            )
        }
        screen<ShareCardRoute> { ShareCardScreen(onBack = back) }

        // ── Papers ──
        // ── Tracker (Phase 2) ──
        screen<FuelLogRoute> {
            FuelLogScreen(
                onBack = back,
                onAdd = { navController.navigate(FuelAddRoute()) },
                onEdit = { navController.navigate(FuelAddRoute(it)) },
                onOpenMileage = { navController.navigate(MileageRoute) },
            )
        }
        screen<FuelAddRoute>(deepLinks = listOf(navDeepLink { uriPattern = Notifications.LINK_LOG_FUEL })) {
            FuelAddScreen(onBack = back)
        }
        screen<MileageRoute> { MileageScreen(onBack = back) }
        screen<CostsRoute> { CostsScreen(onBack = back) }
        screen<HealthRoute>(deepLinks = listOf(navDeepLink { uriPattern = Notifications.LINK_HEALTH })) { HealthScreen(onBack = back) }
        screen<ServiceRoute> { ServiceScreen(onBack = back, onAdd = { navController.navigate(ServiceAddRoute) }) }
        screen<ServiceAddRoute> { ServiceAddScreen(onBack = back) }
        screen<RemindersRoute>(deepLinks = listOf(navDeepLink { uriPattern = Notifications.LINK_REMINDERS })) {
            RemindersScreen(onBack = back, onOpenPapers = { navController.navigate(PapersRoute) })
        }
        screen<TipsRoute> { TipsScreen(onBack = back, onOpenTip = { navController.navigate(TipDetailRoute(it)) }) }
        screen<TipDetailRoute> { entry -> TipDetailScreen(tipId = entry.toRoute<TipDetailRoute>().id, onBack = back) }

        screen<PapersRoute>(deepLinks = listOf(navDeepLink { uriPattern = Notifications.LINK_PAPERS })) {
            PapersScreen(onBack = back, onOpenPaper = { type -> navController.navigate(PaperDetailRoute(type.name)) })
        }
        screen<PaperDetailRoute> {
            PaperDetailScreen(
                onBack = back,
                onOpenPhoto = { owner, ownerId, photoId -> navController.navigate(PhotoViewerRoute(owner, ownerId, photoId)) },
            )
        }

        // ── Bucket list (Phase 3) ──
        screen<PlaceDetailRoute> { entry ->
            val id = entry.toRoute<PlaceDetailRoute>().id
            PlaceDetailScreen(
                placeId = id,
                onBack = back,
                onEdit = { navController.navigate(PlaceEditRoute(id)) },
                onMarkVisited = { navController.navigate(MarkVisitedRoute(id)) },
                onOpenPhoto = { owner, ownerId, photoId -> navController.navigate(PhotoViewerRoute(owner, ownerId, photoId)) },
            )
        }
        screen<PlaceEditRoute> { entry ->
            PlaceEditScreen(
                placeId = entry.toRoute<PlaceEditRoute>().id,
                onBack = back,
                onDeleted = { navController.popBackStack(RidesRoute, inclusive = false) },
            )
        }
        screen<MarkVisitedRoute> { entry ->
            MarkVisitedScreen(placeId = entry.toRoute<MarkVisitedRoute>().placeId, onDone = back, onBack = back)
        }

        // ── Map, trips and routes (Phase 4) ──
        val getMap: () -> Unit = { navController.navigate(MapPackRoute) }
        screen<MapPackRoute> { MapPackScreen(onBack = back) }
        screen<RecordRoute>(deepLinks = listOf(navDeepLink { uriPattern = "gati://record" })) {
            RecordScreen(
                onBack = back,
                onFinished = { id -> navController.navigate(SaveRideRoute(id)) { popUpTo(RecordRoute) { inclusive = true } } },
                onGetMap = getMap,
            )
        }
        screen<SaveRideRoute> {
            SaveRideScreen(
                onSaved = { tripId -> navController.navigate(TripDetailRoute(tripId)) { popUpTo(SaveRideRoute::class) { inclusive = true } } },
                onDiscarded = back,
                onGetMap = getMap,
            )
        }
        screen<TripDetailRoute> { entry ->
            TripDetailScreen(
                tripId = entry.toRoute<TripDetailRoute>().id,
                onBack = back,
                onOpenRoute = { navController.navigate(RouteDetailRoute(it)) },
                onGetMap = getMap,
            )
        }
        screen<RouteDetailRoute> { entry ->
            RouteDetailScreen(
                routeId = entry.toRoute<RouteDetailRoute>().id,
                onBack = back,
                onRide = { id -> navController.navigate(RideRouteRoute(id)) },
                onGetMap = getMap,
            )
        }
        screen<PlanRouteRoute> { entry ->
            PlanRouteScreen(
                focusSearch = entry.toRoute<PlanRouteRoute>().search,
                onBack = back,
                onSaved = { tripId -> navController.navigate(TripDetailRoute(tripId)) { popUpTo(PlanRouteRoute::class) { inclusive = true } } },
                onGetMap = getMap,
            )
        }
        screen<RideRouteRoute>(deepLinks = listOf(navDeepLink { uriPattern = "gati://riding" }, navDeepLink { uriPattern = "gati://ride/{routeId}" })) { entry ->
            RidingScreen(routeId = entry.toRoute<RideRouteRoute>().routeId, onClose = back, onGetMap = getMap)
        }
        screen<MemoriesMapRoute> { MemoriesMapScreen(onBack = back, onGetMap = getMap) }
        screen<MapReportsRoute> { MapReportsScreen(onBack = back) }

        // ── Phase 6 ──
        screen<ParkingRoute>(deepLinks = listOf(navDeepLink { uriPattern = "gati://park" })) { ParkingScreen(onBack = back, onGetMap = getMap) }
        screen<StatsRoute> { StatsScreen(onBack = back) }
        screen<BackupRoute> { BackupScreen(onBack = back) }

        // ── Shared ──
        screen<PhotoViewerRoute> { PhotoViewerScreen(onBack = back) }
        screen<BatteryGuideRoute> { BatteryGuideScreen(onBack = back) }
    }
}

/**
 * Like `composable<T>`, but also hands the screen its animation scope so it can
 * use shared elements (see SharedElements.kt).
 */
private inline fun <reified T : Any> NavGraphBuilder.screen(
    deepLinks: List<NavDeepLink> = emptyList(),
    noinline content: @Composable AnimatedVisibilityScope.(NavBackStackEntry) -> Unit,
) {
    composable<T>(deepLinks = deepLinks) { entry ->
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
            content(entry)
        }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTopLevel() && targetState.destination.isTopLevel()

// One UI–style page motion: the new page slides in from the side while the
// old one drifts slightly the other way and fades.
private fun slideIn(forward: Boolean): EnterTransition =
    slideInHorizontally(GatiMotion.screenSlide) { width -> if (forward) width / 3 else -width / 6 } +
        fadeIn(tween(220))

private fun slideOut(forward: Boolean): ExitTransition =
    slideOutHorizontally(GatiMotion.screenSlide) { width -> if (forward) -width / 6 else width / 3 } +
        fadeOut(tween(180))

/** Switches to a bottom tab the same way tapping it would. */
private fun NavHostController.navigateTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
