package com.masabinhok.gati.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.core.util.Consumer
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.masabinhok.gati.core.common.AppLanguage
import com.masabinhok.gati.core.common.DateFormatter
import com.masabinhok.gati.core.designsystem.motion.GatiMotion
import com.masabinhok.gati.core.designsystem.theme.GatiTheme
import com.masabinhok.gati.core.model.UserSettings
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.LocalIsDark
import com.masabinhok.gati.core.designsystem.theme.isDarkTheme
import com.masabinhok.gati.core.common.GoogleMapsLink
import com.masabinhok.gati.ui.navigation.GatiBottomBar
import com.masabinhok.gati.ui.navigation.PlanRouteRoute
import com.masabinhok.gati.ui.navigation.GatiNavHost
import com.masabinhok.gati.ui.navigation.LocalSharedTransitionScope
import com.masabinhok.gati.ui.navigation.isTopLevel

/**
 * The root of the UI: theme, date formatting, bottom tabs and the screens.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GatiApp(settings: UserSettings, onNotificationPermissionAsked: () -> Unit = {}) {
    val language = AppLanguage.fromTag(LocalConfiguration.current.locales[0].language)
    val dateFormatter = remember(language, settings.nepaliDigits) { DateFormatter(language, settings.nepaliDigits) }

    GatiTheme(themeMode = settings.themeMode) {
        CompositionLocalProvider(LocalDateFormatter provides dateFormatter, LocalIsDark provides isDarkTheme(settings.themeMode)) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val showBottomBar = backStackEntry?.destination?.isTopLevel() == true

            // Links (gati://...) that arrive while the app is already open.
            val activity = LocalActivity.current as? ComponentActivity
            // A Google Maps link shared into Gati ("Share → Gati") opens Plan a route.
            fun handleShare(intent: Intent?): Boolean {
                if (intent?.action != Intent.ACTION_SEND) return false
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return false
                val url = GoogleMapsLink.extractUrl(text) ?: return false
                navController.navigate(PlanRouteRoute(url))
                intent.action = null // handle once
                return true
            }
            LaunchedEffect(activity) { handleShare(activity?.intent) }
            DisposableEffect(navController, activity) {
                val listener = Consumer<Intent> { if (!handleShare(it)) navController.handleDeepLink(it) }
                activity?.addOnNewIntentListener(listener)
                onDispose { activity?.removeOnNewIntentListener(listener) }
            }

            // Ask once for notification permission, after setup is finished.
            if (settings.onboardingDone && !settings.notificationPermissionAsked) {
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    onNotificationPermissionAsked()
                }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else onNotificationPermissionAsked()
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    AnimatedVisibility(
                        visible = showBottomBar,
                        enter = slideInVertically(GatiMotion.screenSlide) { it },
                        exit = slideOutVertically(GatiMotion.screenSlide) { it },
                    ) {
                        GatiBottomBar(navController, backStackEntry?.destination)
                    }
                },
            ) { padding ->
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        GatiNavHost(
                            navController = navController,
                            startOnboarding = !settings.onboardingDone,
                            settings = settings,
                            // Screens handle the top (status bar) themselves; we
                            // only keep them clear of the bottom bar.
                            modifier = Modifier
                                .padding(bottom = padding.calculateBottomPadding())
                                // Only the bottom bar's space is used up here; each screen's
                                // own top bar still needs to make room for the status bar.
                                .consumeWindowInsets(PaddingValues(bottom = padding.calculateBottomPadding())),
                        )
                    }
                }
            }
        }
    }
}
