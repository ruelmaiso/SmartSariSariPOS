package com.smartsarisari.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartsarisari.pos.data.repository.PosRepository
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.screens.intro.IntroScreen
import com.smartsarisari.pos.ui.screens.dashboard.DashboardScreen
import com.smartsarisari.pos.ui.screens.pos.PosScreen
import com.smartsarisari.pos.ui.screens.inventory.InventoryScreen
import com.smartsarisari.pos.ui.screens.inventory.AddItemScreen
import com.smartsarisari.pos.ui.screens.inventory.EditItemScreen
import com.smartsarisari.pos.ui.screens.credits.CreditsScreen
import com.smartsarisari.pos.ui.screens.transactions.TransactionsScreen
import com.smartsarisari.pos.ui.screens.reports.ReportsScreen
import com.smartsarisari.pos.ui.screens.settings.SettingsScreen
import com.smartsarisari.pos.ui.screens.manual.UserManualScreen
import com.smartsarisari.pos.ui.screens.scanner.BarcodeScannerScreen
import com.smartsarisari.pos.ui.theme.SmartSariSariPOSTheme
import com.smartsarisari.pos.ui.viewmodel.PosViewModel
import com.smartsarisari.pos.util.PreferencesManager

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SmartSariSariApp
        val preferencesManager = app.preferencesManager

        setContent {
            SmartSariSariPOSTheme {
                val navController = rememberNavController()
                val viewModel: PosViewModel = viewModel(
                    factory = PosViewModel.Factory(app.repository, preferencesManager)
                )

                // Check if intro has been seen
                val introSeen by viewModel.introSeen.collectAsState()
                val startDestination = if (introSeen) Screen.Dashboard.route else Screen.Intro.route

                // Bottom nav items
                val bottomNavItems = listOf(
                    BottomNavItem(Screen.Dashboard.route, "Home", Icons.Default.Home),
                    BottomNavItem(Screen.Pos.route, "POS", Icons.Default.ShoppingCart),
                    BottomNavItem(Screen.Inventory.route, "Items", Icons.Default.Inventory2),
                    BottomNavItem(Screen.Credits.route, "Credits", Icons.Default.CreditCard),
                    BottomNavItem(Screen.Reports.route, "Reports", Icons.Default.BarChart),
                )

                // Determine which screens show bottom nav
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showBottomBar = currentRoute in bottomNavItems.map { it.route }

                // Seed data on first launch
                LaunchedEffect(Unit) {
                    viewModel.seedData()
                }

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar {
                                bottomNavItems.forEach { item ->
                                    NavigationBarItem(
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        selected = currentRoute == item.route,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(Screen.Dashboard.route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Intro.route) {
                            IntroScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Pos.route) {
                            PosScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Inventory.route) {
                            InventoryScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.AddItem.route) {
                            AddItemScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(
                            Screen.EditItem.route,
                            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                        ) {
                            EditItemScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Credits.route) {
                            CreditsScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Transactions.route) {
                            TransactionsScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Reports.route) {
                            ReportsScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Settings.route) {
                            SettingsScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.Manual.route) {
                            UserManualScreen(navController = navController, viewModel = viewModel)
                        }
                        composable(Screen.BarcodeScanner.route) {
                            BarcodeScannerScreen(navController = navController)
                        }
                    }
                }
            }
        }
    }
}
