package com.am.passwordtester.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.am.passwordtester.ui.screens.DashboardScreen
import com.am.passwordtester.ui.screens.HistoryScreen
import com.am.passwordtester.ui.screens.SettingsAboutScreen
import com.am.passwordtester.ui.screens.TestingScreen
import com.am.passwordtester.ui.theme.CyanTelemetry
import com.am.passwordtester.ui.theme.DeepNavy
import com.am.passwordtester.ui.theme.ElectricBlue
import com.am.passwordtester.ui.theme.NavySurface
import com.am.passwordtester.ui.theme.ObsidianBlack
import com.am.passwordtester.ui.theme.TextMuted
import com.am.passwordtester.ui.theme.TextPrimary
import com.am.passwordtester.viewmodel.MainViewModel

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val TESTING = "testing"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    NavDestinationItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Rounded.Radar, Icons.Outlined.Radar),
    NavDestinationItem(AppRoutes.TESTING, "Test Lab", Icons.Rounded.Tune, Icons.Outlined.Tune),
    NavDestinationItem(AppRoutes.HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History),
    NavDestinationItem(AppRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

@Composable
fun AmPasswordTesterApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions(activity = activity, markPrompted = true)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions(activity = activity)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchWifiPanel() {
        runCatching {
            context.startActivity(viewModel.permissionManager.createEnableWifiIntent())
        }.onFailure {
            runCatching {
                context.startActivity(viewModel.permissionManager.createWifiSettingsFallbackIntent())
            }
        }
    }

    fun launchLocationSettings() {
        runCatching {
            context.startActivity(viewModel.permissionManager.createLocationSettingsIntent())
        }
    }

    fun launchAppSettings() {
        runCatching {
            context.startActivity(viewModel.permissionManager.createAppDetailsSettingsIntent())
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBlack, DeepNavy, ObsidianBlack)
                )
            )
    ) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = NavySurface,
                        tonalElevation = 8.dp
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanTelemetry,
                                    selectedTextColor = CyanTelemetry,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = NavySurface
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanTelemetry,
                                    selectedTextColor = CyanTelemetry,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.DASHBOARD,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    composable(AppRoutes.DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onScanClick = { viewModel.scanNetworks() },
                            onRefreshClick = { viewModel.refreshCachedResults() },
                            onEnableWifiClick = { launchWifiPanel() },
                            onRequestPermissionsClick = {
                                val perms = viewModel.permissionManager.requiredRuntimePermissions()
                                permissionLauncher.launch(perms.toTypedArray())
                            },
                            onOpenAppSettingsClick = { launchAppSettings() },
                            onEnableLocationClick = { launchLocationSettings() },
                            onFilterSelected = { viewModel.selectFilter(it) },
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onNetworkClick = { network ->
                                viewModel.selectNetwork(network)
                                navigateTopLevel(AppRoutes.TESTING)
                            },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }

                    composable(AppRoutes.TESTING) {
                        TestingScreen(
                            uiState = uiState,
                            onSelectNetworkFromDashboard = { navigateTopLevel(AppRoutes.DASHBOARD) },
                            onPasswordChange = { slotIdx, value ->
                                viewModel.updatePasswordSlot(slotIdx, value)
                            },
                            onClearPassword = { slotIdx ->
                                viewModel.clearPasswordSlot(slotIdx)
                            },
                            onStartTest = { viewModel.startTestFromSlotOne() },
                            onRetryCurrent = { viewModel.retryCurrentPassword() },
                            onTryNext = { viewModel.tryNextPassword() },
                            onCancelTest = { viewModel.cancelActiveTest() },
                            onDisconnectSession = { viewModel.disconnectTestSession() },
                            onSuggestNetwork = { viewModel.suggestCurrentVerifiedNetwork() },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }

                    composable(AppRoutes.HISTORY) {
                        HistoryScreen(
                            entries = uiState.historyEntries,
                            onClearHistory = { viewModel.clearHistory() },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        SettingsAboutScreen(
                            settings = uiState.settings,
                            onSavePasswordsChanged = { viewModel.setSavePasswordsLocally(it) },
                            onWipeSavedPasswords = { viewModel.wipeSavedPasswords() },
                            onTimeoutChanged = { viewModel.setTimeoutSeconds(it) },
                            onGroupDuplicatesChanged = { viewModel.setGroupDuplicateSsids(it) },
                            onShowHiddenChanged = { viewModel.setShowHiddenNetworks(it) },
                            onOpenWifiPanel = { launchWifiPanel() },
                            onOpenLocationSettings = { launchLocationSettings() },
                            onOpenAppSettings = { launchAppSettings() },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
