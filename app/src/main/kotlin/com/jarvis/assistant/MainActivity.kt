package com.jarvis.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jarvis.assistant.ui.screens.*
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.theme.JarvisTheme
import com.jarvis.assistant.ui.viewmodel.JarvisViewModel

private enum class JarvisRoute(val route: String, val label: String) {
    DASHBOARD("dashboard", "Core"),
    CHAT("chat", "Chat"),
    MODELS("models", "Models"),
    TASKS("tasks", "Tasks"),
    MEMORY("memory", "Memory"),
    DEVICE("device", "Device"),
    PRIVACY("privacy", "Privacy")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as JarvisApplication).container

        setContent {
            JarvisTheme {
                val viewModel: JarvisViewModel = viewModel(factory = JarvisViewModel.Factory(appContainer))
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.statusBanner) {
                    val banner = state.statusBanner
                    if (!banner.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(banner)
                        viewModel.clearBanner()
                    }
                }

                if (!state.onboardingCompleted) {
                    Surface(color = JarvisColors.DeepNavy) {
                        OnboardingScreen(
                            onComplete = { name, lang ->
                                viewModel.completeOnboarding(name, lang)
                            }
                        )
                    }
                } else {
                    val navController = rememberNavController()
                    val backStack by navController.currentBackStackEntryAsState()
                    val currentRoute = backStack?.destination?.route ?: JarvisRoute.DASHBOARD.route

                    val topTabs = listOf(
                        JarvisRoute.DASHBOARD to Icons.Outlined.Hub,
                        JarvisRoute.CHAT to Icons.AutoMirrored.Outlined.Chat,
                        JarvisRoute.MODELS to Icons.Outlined.Psychology,
                        JarvisRoute.TASKS to Icons.Outlined.Alarm,
                        JarvisRoute.DEVICE to Icons.Outlined.PhoneAndroid
                    )

                    Scaffold(
                        containerColor = JarvisColors.DeepNavy,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar(containerColor = JarvisColors.SurfaceNavy) {
                                topTabs.forEach { (dest, icon) ->
                                    NavigationBarItem(
                                        selected = currentRoute == dest.route,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(JarvisRoute.DASHBOARD.route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(icon, contentDescription = dest.label) },
                                        label = { Text(dest.label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = JarvisRoute.DASHBOARD.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(JarvisRoute.DASHBOARD.route) {
                                DashboardScreen(
                                    state = state,
                                    onOpenChat = { navController.navigate(JarvisRoute.CHAT.route) },
                                    onOpenModels = { navController.navigate(JarvisRoute.MODELS.route) },
                                    onOpenTasks = { navController.navigate(JarvisRoute.TASKS.route) },
                                    onOpenMemory = { navController.navigate(JarvisRoute.MEMORY.route) },
                                    onOpenDeviceControl = { navController.navigate(JarvisRoute.DEVICE.route) },
                                    onOpenPrivacySettings = { navController.navigate(JarvisRoute.PRIVACY.route) },
                                    onModeChange = viewModel::setBrainMode,
                                    onRefreshTelemetry = viewModel::refreshSystemSnapshot
                                )
                            }
                            composable(JarvisRoute.CHAT.route) {
                                ConversationScreen(
                                    state = state,
                                    onSendMessage = viewModel::sendMessage,
                                    onResolveConfirmation = viewModel::resolveConfirmation,
                                    onClearChat = viewModel::clearConversation,
                                    onModeChange = viewModel::setBrainMode
                                )
                            }
                            composable(JarvisRoute.MODELS.route) {
                                ModelsScreen(
                                    state = state,
                                    onModeChange = viewModel::setBrainMode,
                                    onSaveOnlineConfig = viewModel::saveOnlineProviderConfig,
                                    onClearApiKey = viewModel::clearOnlineApiKey,
                                    onTestConnection = viewModel::testOnlineConnection,
                                    onSelectOfflineModel = viewModel::selectOfflineModel,
                                    onDeleteOfflineModel = viewModel::deleteOfflineModelFiles
                                )
                            }
                            composable(JarvisRoute.TASKS.route) {
                                TasksScreen(
                                    state = state,
                                    onAddReminder = viewModel::addReminder,
                                    onToggleReminder = viewModel::toggleReminderCompleted,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onAddNote = viewModel::addNote,
                                    onDeleteNote = viewModel::deleteNote
                                )
                            }
                            composable(JarvisRoute.MEMORY.route) {
                                MemoryScreen(
                                    state = state,
                                    onToggleMemoryEnabled = viewModel::setMemoryEnabled,
                                    onAddMemory = viewModel::addMemory,
                                    onDeleteMemory = viewModel::deleteMemory,
                                    onExportJson = viewModel::exportMemoriesJson,
                                    onImportJson = viewModel::importMemoriesJson,
                                    onShareExport = viewModel::shareSummary,
                                    onWipeAllData = viewModel::wipeAllLocalData
                                )
                            }
                            composable(JarvisRoute.DEVICE.route) {
                                DeviceControlScreen(
                                    state = state,
                                    onLaunchApp = viewModel::launchInstalledApp,
                                    onOpenShortcut = viewModel::openShortcut,
                                    onOpenCamera = viewModel::openCameraApp,
                                    onRefreshApps = viewModel::refreshSystemSnapshot
                                )
                            }
                            composable(JarvisRoute.PRIVACY.route) {
                                PrivacySettingsScreen(
                                    state = state,
                                    onRefreshPermissions = viewModel::refreshSystemSnapshot,
                                    onOpenShortcut = viewModel::openShortcut,
                                    onUpdatePersonality = viewModel::updatePersonality
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
