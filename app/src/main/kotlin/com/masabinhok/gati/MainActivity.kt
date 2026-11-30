package com.masabinhok.gati

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.core.designsystem.theme.isDarkTheme
import com.masabinhok.gati.ui.GatiApp
import com.masabinhok.gati.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The single activity. Every screen is a Compose destination inside [GatiApp].
 *
 * It extends AppCompatActivity (not ComponentActivity) only so the per-app
 * language switch works on Android versions before 13.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var widgetUpdater: WidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash screen up until settings are read (a few milliseconds),
        // so we open straight on the right screen with the right theme.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { viewModel.uiState.value is MainUiState.Loading }

        enableEdgeToEdge()
        AppShortcuts.publish(this)
        widgetUpdater.start()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val ready = state as? MainUiState.Ready ?: return@setContent
            val dark = isDarkTheme(ready.settings.themeMode)

            // Light or dark status-bar icons depending on the theme.
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            GatiApp(settings = ready.settings, onNotificationPermissionAsked = viewModel::onNotificationPermissionAsked)
        }
    }
}
