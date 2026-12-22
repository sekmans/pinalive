package com.pinalive.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pinalive.PinAliveApp
import com.pinalive.ui.dashboard.DashboardScreen
import com.pinalive.ui.dashboard.DashboardViewModel
import com.pinalive.ui.onboarding.ShizukuWizardScreen
import com.pinalive.ui.picker.AppPickerScreen
import com.pinalive.ui.picker.AppPickerViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val PICKER = "picker"
    const val WIZARD = "wizard"
}

@Composable
fun PinAliveNavHost(
    app: PinAliveApp,
    onRequestShizukuPermission: () -> Unit,
) {
    val navController = rememberNavController()
    val shizukuAlive by app.shizukuManager.isAvailable.collectAsStateWithLifecycle(initialValue = false)

    NavHost(navController, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(app))
            DashboardScreen(vm, onAddApp = { navController.navigate(Routes.PICKER) })
        }
        composable(Routes.PICKER) {
            val vm: AppPickerViewModel = viewModel(factory = AppPickerViewModel.factory(app))
            AppPickerScreen(vm, onNeedsShizuku = { navController.navigate(Routes.WIZARD) })
        }
        composable(Routes.WIZARD) {
            ShizukuWizardScreen(
                shizukuAlive = shizukuAlive,
                onRequestPermission = onRequestShizukuPermission,
                onDone = { navController.popBackStack() },
            )
        }
    }
}
