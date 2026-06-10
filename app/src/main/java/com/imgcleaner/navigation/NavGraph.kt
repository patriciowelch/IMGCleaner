package com.imgcleaner.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.imgcleaner.presentation.permission.PermissionScreen
import com.imgcleaner.presentation.review.ReviewScreen
import com.imgcleaner.presentation.settings.SettingsScreen
import com.imgcleaner.presentation.splash.SplashScreen
import com.imgcleaner.presentation.trash.TrashScreen

object Routes {
    const val SPLASH = "splash"
    const val PERMISSION = "permission"
    const val REVIEW = "review"
    const val TRASH = "trash"
    const val SETTINGS = "settings"
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                navController.navigate(Routes.PERMISSION) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }

        composable(Routes.PERMISSION) {
            PermissionScreen(onPermissionGranted = {
                navController.navigate(Routes.REVIEW) {
                    popUpTo(Routes.PERMISSION) { inclusive = true }
                }
            })
        }

        composable(Routes.REVIEW) {
            ReviewScreen(
                onNavigateToTrash = { navController.navigate(Routes.TRASH) },
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.TRASH) {
            TrashScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
