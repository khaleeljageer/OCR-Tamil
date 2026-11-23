package com.jskaleel.vizhi_tamil.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.jskaleel.vizhi_tamil.ui.screens.about.AboutScreenRoute
import com.jskaleel.vizhi_tamil.ui.screens.about.LegalDocScreen
import com.jskaleel.vizhi_tamil.ui.screens.history.HistoryScreenRoute
import com.jskaleel.vizhi_tamil.ui.screens.home.HomeScreenRoute
import com.jskaleel.vizhi_tamil.ui.screens.imageDetail.ImageOCRDetailScreenRoute
import com.jskaleel.vizhi_tamil.ui.screens.onboarding.VoiceSetupScreenRoute
import com.jskaleel.vizhi_tamil.ui.screens.settings.SettingsScreenRoute

private const val KEY_LAUNCH_CAMERA = "launch_camera"

@Composable
fun NavigationHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val back: () -> Unit = { navController.popBackStack() }
    NavHost(
        navController = navController,
        startDestination = AppRoute.Home,
        modifier = modifier,
    ) {
        composable<AppRoute.Home> { entry ->
            val launchCamera by entry.savedStateHandle
                .getStateFlow(KEY_LAUNCH_CAMERA, false)
                .collectAsStateWithLifecycle()
            HomeScreenRoute(
                onOpenDetail = { scanId, autoPlay ->
                    navController.navigate(AppRoute.ImageOcrDetail(scanId, autoPlay))
                },
                onOpenHistory = { navController.navigateTopLevel(AppRoute.History) },
                onOpenSettings = { navController.navigateTopLevel(AppRoute.Settings) },
                launchCameraRequest = launchCamera,
                onCameraRequestHandled = { entry.savedStateHandle[KEY_LAUNCH_CAMERA] = false },
            )
        }
        composable<AppRoute.History> {
            HistoryScreenRoute(
                onOpenScan = { navController.navigate(AppRoute.ImageOcrDetail(it)) },
                onBack = back,
            )
        }
        composable<AppRoute.Settings> {
            SettingsScreenRoute(
                onBack = back,
                onOpenVoiceSetup = { navController.navigate(AppRoute.VoiceSetup) },
                onOpenAbout = { navController.navigate(AppRoute.About) },
            )
        }
        composable<AppRoute.VoiceSetup> {
            VoiceSetupScreenRoute(onBack = back)
        }
        composable<AppRoute.About> {
            AboutScreenRoute(
                onOpenLegal = { asset, title ->
                    navController.navigate(AppRoute.LegalDoc(asset, title))
                },
                onBack = back,
            )
        }
        composable<AppRoute.LegalDoc> { entry ->
            val route = entry.toRoute<AppRoute.LegalDoc>()
            LegalDocScreen(
                title = route.title,
                assetFile = route.asset,
                onBack = back,
            )
        }
        composable<AppRoute.ImageOcrDetail> {
            // The ViewModel reads scanId/autoPlay from SavedStateHandle.
            ImageOCRDetailScreenRoute(
                onBack = back,
                onNewScan = {
                    // Return to Home and open the camera immediately.
                    navController.popBackStack(AppRoute.Home, inclusive = false)
                    runCatching {
                        navController.getBackStackEntry(AppRoute.Home)
                            .savedStateHandle[KEY_LAUNCH_CAMERA] = true
                    }
                },
            )
        }
    }
}

/** Bottom-bar style navigation: one copy of each top-level screen, state restored. */
fun NavHostController.navigateTopLevel(route: AppRoute) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
