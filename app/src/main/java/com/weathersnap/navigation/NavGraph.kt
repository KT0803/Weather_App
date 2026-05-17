package com.weathersnap.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.weathersnap.data.model.WeatherData
import com.weathersnap.ui.camera.CameraScreen
import com.weathersnap.ui.createreport.CreateReportScreen
import com.weathersnap.ui.reports.SavedReportsScreen
import com.weathersnap.ui.weather.WeatherScreen

@Composable
fun WeatherSnapNavGraph() {
    val navController = rememberNavController()

    // Shared state for camera results passed back to CreateReport
    var cameraResultPath by rememberSaveable { mutableStateOf<String?>(null) }
    var cameraOriginalBytes by rememberSaveable { mutableStateOf(0L) }
    var cameraCompressedBytes by rememberSaveable { mutableStateOf(0L) }

    NavHost(
        navController = navController,
        startDestination = Screen.Weather.route,
        enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
    ) {
        composable(Screen.Weather.route) {
            WeatherScreen(
                onNavigateToCreateReport = { weatherData ->
                    cameraResultPath = null
                    cameraOriginalBytes = 0L
                    cameraCompressedBytes = 0L
                    navController.navigate(Screen.CreateReport.createRoute(weatherData))
                },
                onNavigateToReports = {
                    navController.navigate(Screen.SavedReports.route)
                }
            )
        }

        composable(
            route = Screen.CreateReport.route,
            arguments = listOf(
                navArgument("weatherData") { type = WeatherDataNavType }
            )
        ) { backStackEntry ->
            val weatherData = backStackEntry.arguments?.let {
                WeatherDataNavType.get(it, "weatherData")
            } ?: return@composable

            CreateReportScreen(
                weatherData = weatherData,
                onBack = { navController.popBackStack() },
                onNavigateToCamera = {
                    navController.navigate(Screen.Camera.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.SavedReports.route) {
                        popUpTo(Screen.Weather.route)
                    }
                },
                compressedImagePath = cameraResultPath,
                originalSizeBytes = cameraOriginalBytes,
                compressedSizeBytes = cameraCompressedBytes
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(
                onClose = { navController.popBackStack() },
                onImageCaptured = { compressedPath, originalBytes, compressedBytes ->
                    cameraResultPath = compressedPath
                    cameraOriginalBytes = originalBytes
                    cameraCompressedBytes = compressedBytes
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.SavedReports.route) {
            SavedReportsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
