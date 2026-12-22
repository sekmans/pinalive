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
import com.pinalive.ui.pro.ProScreen
import com.pinalive.ui.pro.ProViewModel
import com.pinalive.ui.proof.ProofScreen
import com.pinalive.ui.proof.ProofViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val PICKER = "picker"
    const val WIZARD = "wizard"
    const val PROOF = "proof"
    const val PROOF_ARG = "pkg"
    const val PRO = "pro"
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
            DashboardScreen(
                vm,
                onAddApp = { navController.navigate(Routes.PICKER) },
                onAppClick = { pkg -> navController.navigate("${Routes.PROOF}/$pkg") },
            )
        }
        composable("${Routes.PROOF}/{${Routes.PROOF_ARG}}") { entry ->
            val pkg = entry.arguments?.getString(Routes.PROOF_ARG).orEmpty()
            val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(app))
            androidx.compose.runtime.LaunchedEffect(pkg) { vm.load(pkg) }
            val proof by vm.proof.collectAsStateWithLifecycle()
            proof?.let {
                ProofScreen(it, onUnprotect = { vm.unprotect(pkg) { navController.popBackStack() } })
            }
        }
        composable(Routes.PICKER) {
            val vm: AppPickerViewModel = viewModel(factory = AppPickerViewModel.factory(app))
            AppPickerScreen(
                vm,
                onNeedsShizuku = { navController.navigate(Routes.WIZARD) },
                onNeedsPro = { navController.navigate(Routes.PRO) },
            )
        }
        composable(Routes.PRO) {
            val vm: ProViewModel = viewModel(factory = ProViewModel.factory(app))
            ProScreen(vm, onDone = { navController.popBackStack() })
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
