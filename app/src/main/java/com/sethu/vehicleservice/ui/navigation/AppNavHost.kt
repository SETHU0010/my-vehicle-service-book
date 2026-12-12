package com.sethu.vehicleservice.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sethu.vehicleservice.AppContainer
import com.sethu.vehicleservice.ui.history.HistoryScreen
import com.sethu.vehicleservice.ui.history.HistoryViewModel
import com.sethu.vehicleservice.ui.home.HomeScreen
import com.sethu.vehicleservice.ui.home.HomeViewModel
import com.sethu.vehicleservice.ui.record.RecordEditScreen
import com.sethu.vehicleservice.ui.record.RecordEditViewModel
import com.sethu.vehicleservice.ui.settings.AboutScreen
import com.sethu.vehicleservice.ui.settings.BackupScreen
import com.sethu.vehicleservice.ui.settings.BackupViewModel
import com.sethu.vehicleservice.ui.settings.ManageVehiclesScreen
import com.sethu.vehicleservice.ui.settings.RemindersScreen
import com.sethu.vehicleservice.ui.settings.RemindersViewModel
import com.sethu.vehicleservice.ui.settings.SettingsScreen
import com.sethu.vehicleservice.ui.settings.SettingsViewModel
import com.sethu.vehicleservice.ui.settings.VehicleEditScreen
import com.sethu.vehicleservice.ui.settings.VehicleEditViewModel
import com.sethu.vehicleservice.ui.vehicle.VehicleDetailScreen
import com.sethu.vehicleservice.ui.vehicle.VehicleDetailViewModel

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val VEHICLE = "vehicle/{vehicleId}"
    const val RECORD = "record?recordId={recordId}&vehicleId={vehicleId}"
    const val VEHICLE_EDIT = "vehicleEdit?vehicleId={vehicleId}"
    const val MANAGE_VEHICLES = "manageVehicles"
    const val REMINDERS = "reminders"
    const val BACKUP = "backup"
    const val ABOUT = "about"

    fun vehicle(id: Long) = "vehicle/$id"
    fun record(recordId: Long = -1, vehicleId: Long = -1) = "record?recordId=$recordId&vehicleId=$vehicleId"
    fun vehicleEdit(vehicleId: Long = -1) = "vehicleEdit?vehicleId=$vehicleId"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.HISTORY, "History", Icons.AutoMirrored.Filled.List),
    Tab(Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

@Composable
private fun AppBottomBar(current: String, nav: NavHostController) {
    NavigationBar {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.route,
                onClick = {
                    if (current != tab.route) {
                        nav.navigate(tab.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

@Composable
private inline fun <reified VM : ViewModel> appViewModel(crossinline create: () -> VM): VM =
    viewModel(factory = viewModelFactory { initializer { create() } })

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val longArg = { name: String -> navArgument(name) { type = NavType.LongType; defaultValue = -1L } }

    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            val vm = appViewModel { HomeViewModel(container.repository, container.settings) }
            HomeScreen(
                viewModel = vm,
                bottomBar = { AppBottomBar(Routes.HOME, nav) },
                onAddRecord = { nav.navigate(Routes.record()) },
                onOpenVehicle = { nav.navigate(Routes.vehicle(it)) },
                onAddVehicle = { nav.navigate(Routes.vehicleEdit()) },
            )
        }
        composable(Routes.HISTORY) {
            val vm = appViewModel { HistoryViewModel(container.repository) }
            HistoryScreen(
                viewModel = vm,
                bottomBar = { AppBottomBar(Routes.HISTORY, nav) },
                onAddRecord = { nav.navigate(Routes.record()) },
                onOpenRecord = { nav.navigate(Routes.record(recordId = it)) },
            )
        }
        composable(Routes.SETTINGS) {
            val vm = appViewModel { SettingsViewModel(container.settings) }
            SettingsScreen(
                viewModel = vm,
                bottomBar = { AppBottomBar(Routes.SETTINGS, nav) },
                onManageVehicles = { nav.navigate(Routes.MANAGE_VEHICLES) },
                onReminders = { nav.navigate(Routes.REMINDERS) },
                onBackup = { nav.navigate(Routes.BACKUP) },
                onAbout = { nav.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.VEHICLE, arguments = listOf(longArg("vehicleId"))) { entry ->
            val id = entry.arguments?.getLong("vehicleId") ?: -1L
            val vm = appViewModel { VehicleDetailViewModel(container.repository, container.settings, id) }
            VehicleDetailScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onAddRecord = { nav.navigate(Routes.record(vehicleId = id)) },
                onOpenRecord = { nav.navigate(Routes.record(recordId = it)) },
                onEditVehicle = { nav.navigate(Routes.vehicleEdit(id)) },
            )
        }
        composable(Routes.RECORD, arguments = listOf(longArg("recordId"), longArg("vehicleId"))) { entry ->
            val recordId = entry.arguments?.getLong("recordId") ?: -1L
            val vehicleId = entry.arguments?.getLong("vehicleId") ?: -1L
            val vm = appViewModel { RecordEditViewModel(container.repository, recordId, vehicleId) }
            RecordEditScreen(
                viewModel = vm,
                onDone = { nav.popBackStack() },
                onAddVehicle = { nav.navigate(Routes.vehicleEdit()) },
            )
        }
        composable(Routes.VEHICLE_EDIT, arguments = listOf(longArg("vehicleId"))) { entry ->
            val id = entry.arguments?.getLong("vehicleId") ?: -1L
            val vm = appViewModel { VehicleEditViewModel(container.repository, id) }
            VehicleEditScreen(
                viewModel = vm,
                onDone = { nav.popBackStack() },
                onDeleted = {
                    nav.popBackStack()
                    if (nav.currentDestination?.route == Routes.VEHICLE) nav.popBackStack()
                },
            )
        }
        composable(Routes.MANAGE_VEHICLES) {
            val vm = appViewModel { HomeViewModel(container.repository, container.settings) }
            ManageVehiclesScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onAddVehicle = { nav.navigate(Routes.vehicleEdit()) },
                onEditVehicle = { nav.navigate(Routes.vehicleEdit(it)) },
            )
        }
        composable(Routes.REMINDERS) {
            val vm = appViewModel { RemindersViewModel(container) }
            RemindersScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onEditVehicle = { nav.navigate(Routes.vehicleEdit(it)) },
            )
        }
        composable(Routes.BACKUP) {
            val vm = appViewModel { BackupViewModel(container.settings, container.backup) }
            BackupScreen(viewModel = vm, onBack = { nav.popBackStack() })
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { nav.popBackStack() })
        }
    }
}
