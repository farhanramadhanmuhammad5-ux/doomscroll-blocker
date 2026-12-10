package com.tiktokinboxguard.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tiktokinboxguard.app.data.AppLanguage
import com.tiktokinboxguard.app.ui.GuardUiState
import com.tiktokinboxguard.app.ui.MainViewModel
import com.tiktokinboxguard.app.ui.screens.AboutScreen
import com.tiktokinboxguard.app.ui.screens.DashboardScreen
import com.tiktokinboxguard.app.ui.screens.DiagnosticsScreen
import com.tiktokinboxguard.app.ui.screens.PermissionsScreen
import com.tiktokinboxguard.app.ui.screens.SettingsScreen
import com.tiktokinboxguard.app.ui.screens.SettingsTab
import com.tiktokinboxguard.app.ui.theme.TikTokInboxGuardTheme
import java.util.Locale

object GuardRoutes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val PERMISSIONS = "permissions"
    const val DIAGNOSTICS = "diagnostics"
    const val ABOUT = "about"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as GuardApplication).container
        val factory = MainViewModel.Factory(
            settingsDataStore = container.settingsDataStore,
            diagnosticsRepository = container.diagnosticsRepository,
            packageStatusChecker = container.packageStatusChecker
        )

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironmentStatus()
            }

            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, uiState.preferences.language) {
                applyLanguageOverride(baseContext, uiState.preferences.language)
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
                TikTokInboxGuardTheme(themeMode = uiState.preferences.themeMode) {
                    TikTokInboxGuardAppShell(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenAccessibilitySettings = ::openAccessibilitySettings
                    )
                }
            }
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun applyLanguageOverride(context: Context, language: AppLanguage): Context {
        val tag = language.languageTag ?: return context
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}

@Composable
fun TikTokInboxGuardAppShell(
    uiState: GuardUiState,
    viewModel: MainViewModel,
    onOpenAccessibilitySettings: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GuardRoutes.DASHBOARD
    var selectedSettingsTab by rememberSaveable { mutableStateOf(SettingsTab.TIKTOK) }

    val navItems = remember {
        listOf(
            NavDestinationItem(
                route = GuardRoutes.DASHBOARD,
                labelRes = R.string.nav_dashboard,
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                testTag = "nav_dashboard"
            ),
            NavDestinationItem(
                route = GuardRoutes.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings"
            ),
            NavDestinationItem(
                route = GuardRoutes.PERMISSIONS,
                labelRes = R.string.nav_permissions,
                selectedIcon = Icons.Filled.AdminPanelSettings,
                unselectedIcon = Icons.Outlined.AdminPanelSettings,
                testTag = "nav_permissions"
            ),
            NavDestinationItem(
                route = GuardRoutes.DIAGNOSTICS,
                labelRes = R.string.nav_diagnostics,
                selectedIcon = Icons.Filled.BugReport,
                unselectedIcon = Icons.Outlined.BugReport,
                testTag = "nav_diagnostics"
            ),
            NavDestinationItem(
                route = GuardRoutes.ABOUT,
                labelRes = R.string.nav_about,
                selectedIcon = Icons.Filled.Info,
                unselectedIcon = Icons.Outlined.Info,
                testTag = "nav_about"
            )
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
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
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = GuardRoutes.DASHBOARD,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(GuardRoutes.DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onToggleTikTokEnabled = viewModel::setTikTokEnabled,
                            onToggleInstagramEnabled = viewModel::setInstagramEnabled,
                            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                            onNavigateToPermissions = { navigateTo(GuardRoutes.PERMISSIONS) },
                            onConfigureTikTok = {
                                selectedSettingsTab = SettingsTab.TIKTOK
                                navigateTo(GuardRoutes.SETTINGS)
                            },
                            onConfigureInstagram = {
                                selectedSettingsTab = SettingsTab.INSTAGRAM
                                navigateTo(GuardRoutes.SETTINGS)
                            }
                        )
                    }
                    composable(GuardRoutes.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            selectedTab = selectedSettingsTab,
                            onSelectTab = { selectedSettingsTab = it },
                            viewModel = viewModel
                        )
                    }
                    composable(GuardRoutes.PERMISSIONS) {
                        PermissionsScreen(
                            uiState = uiState,
                            onMarkReviewed = { viewModel.setOnboardingCompleted(true) },
                            onOpenAccessibilitySettings = onOpenAccessibilitySettings
                        )
                    }
                    composable(GuardRoutes.DIAGNOSTICS) {
                        DiagnosticsScreen(
                            uiState = uiState,
                            onResetTelemetry = viewModel::resetSessionTelemetry
                        )
                    }
                    composable(GuardRoutes.ABOUT) {
                        AboutScreen()
                    }
                }
            }
        }
    }
}
