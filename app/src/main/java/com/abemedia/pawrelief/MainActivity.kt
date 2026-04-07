package com.abemedia.pawrelief

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.abemedia.pawrelief.billing.BillingManager
import com.abemedia.pawrelief.notification.ReminderNotification
import com.abemedia.pawrelief.ui.theme.PawReliefTheme
import com.abemedia.pawrelief.ui.screens.*
import com.abemedia.pawrelief.viewmodel.AppViewModel
import com.abemedia.pawrelief.viewmodel.AuthViewModel
import com.abemedia.pawrelief.viewmodel.ThemeMode

class MainActivity : ComponentActivity() {

    private lateinit var billingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enable edge-to-edge for Android 15+ (handles insets properly)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        ReminderNotification.createChannel(this)
        billingManager = BillingManager(this)

        setContent {
            val authViewModel: AuthViewModel = viewModel()
            val authState by authViewModel.authState.collectAsState()
            val appViewModel: AppViewModel = viewModel()
            val themeMode by appViewModel.themeMode.collectAsState()

            val isDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            PawReliefTheme(darkTheme = isDarkTheme) {
                when {
                    authState.isLoading -> {
                        // Splash / loading while checking session
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    !authState.isAuthenticated -> {
                        LoginScreen(authViewModel, authState)
                    }
                    else -> {
                        // Pass userId to AppViewModel when auth state changes
                        LaunchedEffect(authState.userId) {
                            authState.userId?.let { appViewModel.setUserId(it) }
                        }
                        val navController = rememberNavController()
                        MainScreen(navController, appViewModel, authViewModel, billingManager)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::billingManager.isInitialized) billingManager.destroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavHostController,
    viewModel: AppViewModel,
    authViewModel: AuthViewModel,
    billingManager: BillingManager
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isPremium by billingManager.isPremium.collectAsState()
    var showUpgradeSheet by remember { mutableStateOf(false) }

    // iOS tabs: Home, Logs, [Paw center], Reminders, Profile
    val tabRoutes = listOf("dashboard", "logs", "reminders", "profile")
    val showBottomNav = currentRoute in tabRoutes

    var showLogEntrySheet by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            if (showBottomNav) {
                NavigationBar(
                    tonalElevation = 0.dp
                ) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Home tab
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = currentRoute == "dashboard",
                        onClick = {
                            navController.navigate("dashboard") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = navItemColors
                    )
                    // Logs tab
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Assignment, contentDescription = "Logs") },
                        label = { Text("Logs") },
                        selected = currentRoute == "logs",
                        onClick = {
                            navController.navigate("logs") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = navItemColors
                    )
                    // Center paw button (not a real tab — opens sheet)
                    NavigationBarItem(
                        icon = {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp).offset(y = (-4).dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Pets,
                                            contentDescription = "Add Entry",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        },
                        label = { },
                        selected = false,
                        onClick = { showLogEntrySheet = true }
                    )
                    // Reminders tab
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Notifications, contentDescription = "Reminders") },
                        label = { Text("Reminders") },
                        selected = currentRoute == "reminders",
                        onClick = {
                            navController.navigate("reminders") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = navItemColors
                    )
                    // Profile tab
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") },
                        selected = currentRoute == "profile",
                        onClick = {
                            navController.navigate("profile") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = navItemColors
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("dashboard") { DashboardScreen(navController, viewModel) }
            composable("logs") { LogsScreen(navController, viewModel) }
            composable("log_entry") { LogEntryScreen(navController, viewModel) }
            composable("reminders") { RemindersScreen(navController, viewModel) }
            composable("new_reminder") { NewReminderScreen(navController, viewModel) }
            composable("profile") { ProfileScreen(navController, viewModel) }
            composable("trigger-analysis") {
                TriggerAnalysisScreen(
                    navController = navController,
                    viewModel = viewModel,
                    isPremium = isPremium,
                    onShowUpgrade = { showUpgradeSheet = true }
                )
            }
            composable("create-dog-profile") { CreateDogProfileScreen(navController, viewModel) }
            composable("edit-dog-profile/{dogId}") { backStackEntry ->
                val dogId = backStackEntry.arguments?.getString("dogId")
                EditDogProfileScreen(navController, viewModel, dogId)
            }
            composable("report") { VetReportScreen(navController, viewModel) }
            composable("settings") { SettingsScreen(navController, viewModel, authViewModel) }
        }
    }

    // Log entry bottom sheet (iOS uses modal sheet from center tab)
    if (showLogEntrySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLogEntrySheet = false },
            sheetState = sheetState,
            modifier = Modifier.fillMaxHeight()
        ) {
            LogEntryScreen(
                navController = navController,
                viewModel = viewModel,
                onDismiss = { showLogEntrySheet = false }
            )
        }
    }

    // Premium upgrade bottom sheet
    if (showUpgradeSheet) {
        ModalBottomSheet(onDismissRequest = { showUpgradeSheet = false }) {
            PremiumUpgradeSheet(
                billingManager = billingManager,
                onDismiss = { showUpgradeSheet = false }
            )
        }
    }
}
