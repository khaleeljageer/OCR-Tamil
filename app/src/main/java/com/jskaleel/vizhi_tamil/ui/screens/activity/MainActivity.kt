package com.jskaleel.vizhi_tamil.ui.screens.activity

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.AppSettings
import com.jskaleel.vizhi_tamil.domain.model.ThemeMode
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import com.jskaleel.vizhi_tamil.ui.components.LocalAppSettings
import com.jskaleel.vizhi_tamil.ui.components.LocalSpeechController
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.navigation.AppRoute
import com.jskaleel.vizhi_tamil.ui.navigation.NavigationHost
import com.jskaleel.vizhi_tamil.ui.navigation.navigateTopLevel
import com.jskaleel.vizhi_tamil.ui.screens.onboarding.OnboardingRoute
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi
import com.jskaleel.vizhi_tamil.ui.theme.VizhiTamilTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** AppCompatActivity (not ComponentActivity) so per-app language works below API 33. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var speechController: SpeechController

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { viewModel.settings.value == null }
        speechController.initialize()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            settings?.let { AppRoot(it) }
        }
    }

    @Composable
    private fun AppRoot(settings: AppSettings) {
        val dark = settings.themeMode.isDark()
        DisposableEffect(dark) {
            // Status/navigation bar icons follow the app theme, not just the system's.
            val style = if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose { }
        }
        // Until the user has chosen, onboarding uses the large accessible styling.
        val mode = if (settings.onboardingCompleted) settings.uiMode else UiMode.ACCESSIBLE
        VizhiTamilTheme(
            uiMode = mode,
            darkTheme = dark,
            highContrast = settings.highContrast,
            textSizeMultiplier = settings.textSize.multiplier,
        ) {
            CompositionLocalProvider(
                LocalSpeechController provides speechController,
                LocalAppSettings provides settings,
            ) {
                if (settings.onboardingCompleted) MainNavigation() else OnboardingRoute()
            }
        }
    }
}

@Composable
private fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

private data class TopLevelItem(val route: AppRoute, val icon: ImageVector, val labelRes: Int)

private val topLevelItems = listOf(
    TopLevelItem(AppRoute.Home, VizhiIcons.Home, R.string.nav_home),
    TopLevelItem(AppRoute.History, VizhiIcons.History, R.string.nav_history),
    TopLevelItem(AppRoute.Settings, VizhiIcons.Settings, R.string.nav_settings),
)

@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    // Standard mode: Material bottom navigation on top-level screens.
    // Accessible mode: no bottom bar — Home has large History/Settings buttons instead.
    val showBottomBar = !LocalVizhiUi.current.isAccessible &&
        topLevelItems.any { item -> destination?.hierarchy?.any { it.hasRoute(item.route::class) } == true }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    topLevelItems.forEach { item ->
                        val selected = destination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { if (!selected) navController.navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = {
                                Text(
                                    stringResource(item.labelRes),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavigationHost(
            navController = navController,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}
