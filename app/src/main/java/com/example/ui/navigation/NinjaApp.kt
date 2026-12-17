package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.UserEntity
import com.example.ui.components.CyberBackground
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.CloudSyncScreen
import com.example.ui.screens.CommandCenterScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FileToolsScreen
import com.example.ui.screens.ForgotPasswordScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageToolsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MusicSearchScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrAndPdfScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.screens.VideoToolsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.AiChatViewModel
import com.example.viewmodel.AppContainer
import com.example.viewmodel.AuthSessionUiState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.ToolsAndCommandsViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File

@Serializable data object RouteWelcome
@Serializable data object RouteLogin
@Serializable data object RouteRegister
@Serializable data object RouteForgotPassword

@Serializable data object RouteHome
@Serializable data object RouteAiChat
@Serializable data object RouteCommands
@Serializable data object RouteDownloads
@Serializable data object RouteProfile

@Serializable data object RouteMusic
@Serializable data object RouteVideo
@Serializable data object RouteImageTools
@Serializable data class RouteQrPdf(val pdfPath: String? = null)
@Serializable data object RouteFileTools
@Serializable data object RouteHistory
@Serializable data object RouteSettings
@Serializable data object RouteAdmin
@Serializable data object RouteUpdates
@Serializable data object RouteCloudSync

private data class TopLevelTab(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun NinjaXMdRoot(container: AppContainer) {
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
    val sessionState by mainViewModel.sessionState.collectAsStateWithLifecycle()
    val authFormState by mainViewModel.authFormState.collectAsStateWithLifecycle()
    val appConfig by mainViewModel.appConfig.collectAsStateWithLifecycle()
    val announcements by mainViewModel.activeAnnouncements.collectAsStateWithLifecycle()
    val updateState by mainViewModel.updateUiState.collectAsStateWithLifecycle()
    val backendHealthText by mainViewModel.backendHealthText.collectAsStateWithLifecycle()

    when (val session = sessionState) {
        AuthSessionUiState.Splash -> SplashScreen()
        is AuthSessionUiState.Unauthenticated -> {
            AuthNavFlow(
                hasUsers = session.hasUsers,
                hasAdmin = session.hasAdmin,
                emailRecoveryConfigured = appConfig.emailRecoveryConfigured,
                formState = authFormState,
                onClearFeedback = mainViewModel::clearAuthFeedback,
                onLogin = mainViewModel::login,
                onRegister = mainViewModel::register
            )
        }
        is AuthSessionUiState.Authenticated -> {
            AuthenticatedShell(
                container = container,
                user = session.user,
                mainViewModel = mainViewModel,
                appConfig = appConfig,
                announcements = announcements,
                updateState = updateState,
                backendHealthText = backendHealthText
            )
        }
    }
}

@Composable
private fun AuthNavFlow(
    hasUsers: Boolean,
    hasAdmin: Boolean,
    emailRecoveryConfigured: Boolean,
    formState: com.example.viewmodel.AuthFormState,
    onClearFeedback: () -> Unit,
    onLogin: (String, String, Boolean, Boolean) -> Unit,
    onRegister: (String, String, String, String, Boolean) -> Unit
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = RouteWelcome) {
        composable<RouteWelcome> {
            WelcomeScreen(
                hasUsers = hasUsers,
                onNavigateLogin = {
                    onClearFeedback()
                    navController.navigate(RouteLogin)
                },
                onNavigateRegister = {
                    onClearFeedback()
                    navController.navigate(RouteRegister)
                }
            )
        }
        composable<RouteLogin> {
            LoginScreen(
                formState = formState,
                onLogin = onLogin,
                onNavigateRegister = {
                    onClearFeedback()
                    navController.navigate(RouteRegister)
                },
                onNavigateForgotPassword = {
                    onClearFeedback()
                    navController.navigate(RouteForgotPassword)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<RouteRegister> {
            RegisterScreen(
                hasAdmin = hasAdmin,
                formState = formState,
                onRegister = onRegister,
                onNavigateLogin = {
                    onClearFeedback()
                    navController.navigate(RouteLogin)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<RouteForgotPassword> {
            ForgotPasswordScreen(
                emailRecoveryConfigured = emailRecoveryConfigured,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    container: AppContainer,
    user: UserEntity,
    mainViewModel: MainViewModel,
    appConfig: com.example.data.local.AppConfigEntity,
    announcements: List<com.example.data.local.AppAnnouncementEntity>,
    updateState: com.example.viewmodel.UpdateUiState,
    backendHealthText: String?
) {
    val navController = rememberNavController()
    val aiViewModel: AiChatViewModel = viewModel(
        key = "ai_vm_${user.id}",
        factory = AiChatViewModel.Factory(container, user.id, appConfig.defaultGeminiModel)
    )
    val toolsViewModel: ToolsAndCommandsViewModel = viewModel(
        key = "tools_vm_${user.id}",
        factory = ToolsAndCommandsViewModel.Factory(container, user)
    )

    val aiSessions by aiViewModel.sessions.collectAsStateWithLifecycle()
    val commandHistory by toolsViewModel.commandHistory.collectAsStateWithLifecycle()
    val downloads by toolsViewModel.downloads.collectAsStateWithLifecycle()
    val firebaseUser by container.cloudSyncRepository
        .authStateFlow()
        .collectAsStateWithLifecycle(initialValue = container.firebaseAuth.currentUser)
    val appScope = androidx.compose.runtime.rememberCoroutineScope()

    val tabs = remember {
        listOf(
            TopLevelTab("Home", RouteHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelTab("AI Chat", RouteAiChat, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
            TopLevelTab("Commands", RouteCommands, Icons.Filled.Terminal, Icons.Outlined.Terminal, "nav_commands"),
            TopLevelTab("Downloads", RouteDownloads, Icons.Filled.Download, Icons.Outlined.Download, "nav_downloads"),
            TopLevelTab("Profile", RouteProfile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isTopLevel = currentDest?.let { dest ->
        dest.hasRoute<RouteHome>() ||
            dest.hasRoute<RouteAiChat>() ||
            dest.hasRoute<RouteCommands>() ||
            dest.hasRoute<RouteDownloads>() ||
            dest.hasRoute<RouteProfile>()
    } ?: true

    fun navigateTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && isTopLevel

        CyberBackground {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CyberDeepNavy,
                        contentColor = TextPrimary
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = if (isTopLevel) WindowInsets.statusBars else WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (isTopLevel && !useRail) {
                            NavigationBar(
                                containerColor = CyberDeepNavy,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopTab(tab.route) },
                                        icon = {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CyberObsidian,
                                            selectedTextColor = NeonCyan,
                                            indicatorColor = NeonCyan,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = RouteHome,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable<RouteHome> {
                            HomeScreen(
                                user = user,
                                appConfig = appConfig,
                                announcements = announcements,
                                updateState = updateState,
                                recentCommands = commandHistory,
                                recentDownloads = downloads,
                                onOpenAi = { navigateTopTab(RouteAiChat) },
                                onOpenCommands = { navigateTopTab(RouteCommands) },
                                onOpenMusic = { navController.navigate(RouteMusic) },
                                onOpenVideo = { navController.navigate(RouteVideo) },
                                onOpenImageTools = { navController.navigate(RouteImageTools) },
                                onOpenQrPdf = { navController.navigate(RouteQrPdf()) },
                                onOpenFileTools = { navController.navigate(RouteFileTools) },
                                onOpenDownloads = { navigateTopTab(RouteDownloads) },
                                onOpenHistory = { navController.navigate(RouteHistory) },
                                onOpenSettings = { navController.navigate(RouteSettings) },
                                onOpenUpdates = { navController.navigate(RouteUpdates) },
                                onOpenAdmin = { navController.navigate(RouteAdmin) },
                                onOpenProfile = { navigateTopTab(RouteProfile) },
                                onOpenCloudSync = { navController.navigate(RouteCloudSync) }
                            )
                        }
                        composable<RouteAiChat> {
                            AiChatScreen(
                                viewModel = aiViewModel,
                                aiEnabled = appConfig.aiEnabled,
                                onSaveToCloud = { title, content, modeId, modelUsed ->
                                    if (firebaseUser == null) {
                                        navController.navigate(RouteCloudSync)
                                    } else {
                                        appScope.launch {
                                            container.cloudSyncRepository.saveCloudNote(title, content, modeId, modelUsed)
                                        }
                                        navController.navigate(RouteCloudSync)
                                    }
                                }
                            )
                        }
                        composable<RouteCommands> {
                            CommandCenterScreen(
                                viewModel = toolsViewModel,
                                prefix = user.customPrefix ?: appConfig.commandPrefix
                            )
                        }
                        composable<RouteDownloads> {
                            DownloadsScreen(viewModel = toolsViewModel)
                        }
                        composable<RouteProfile> {
                            ProfileScreen(
                                user = user,
                                appConfig = appConfig,
                                commandCount = commandHistory.size,
                                downloadCount = downloads.size,
                                chatCount = aiSessions.size,
                                cloudEmail = firebaseUser?.email,
                                onOpenCloudSync = { navController.navigate(RouteCloudSync) },
                                onOpenSettings = { navController.navigate(RouteSettings) },
                                onOpenHistory = { navController.navigate(RouteHistory) },
                                onOpenUpdates = { navController.navigate(RouteUpdates) },
                                onOpenAdmin = { navController.navigate(RouteAdmin) },
                                onLogout = mainViewModel::logout
                            )
                        }
                        composable<RouteMusic> {
                            MusicSearchScreen(
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenDownloads = { navigateTopTab(RouteDownloads) }
                            )
                        }
                        composable<RouteVideo> {
                            VideoToolsScreen(
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenDownloads = { navigateTopTab(RouteDownloads) }
                            )
                        }
                        composable<RouteImageTools> {
                            ImageToolsScreen(
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenPdfViewer = { file ->
                                    navController.navigate(RouteQrPdf(pdfPath = file.absolutePath))
                                }
                            )
                        }
                        composable<RouteQrPdf> { entry ->
                            val pdfPath = entry.arguments?.getString("pdfPath")
                            QrAndPdfScreen(
                                viewModel = toolsViewModel,
                                initialPdfFile = pdfPath?.let { File(it) }?.takeIf { it.exists() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteFileTools> {
                            FileToolsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenPdf = { file ->
                                    navController.navigate(RouteQrPdf(pdfPath = file.absolutePath))
                                }
                            )
                        }
                        composable<RouteHistory> {
                            HistoryScreen(
                                viewModel = toolsViewModel,
                                aiSessions = aiSessions,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteSettings> {
                            SettingsScreen(
                                appConfig = appConfig,
                                backendHealthText = backendHealthText,
                                onSaveSettings = mainViewModel::updateUserSettings,
                                onTestBackend = mainViewModel::testCustomBackend,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteAdmin> {
                            AdminDashboardScreen(
                                currentUser = user,
                                appConfig = appConfig,
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteUpdates> {
                            UpdateScreen(
                                appConfig = appConfig,
                                updateState = updateState,
                                toolsViewModel = toolsViewModel,
                                onCheckUpdates = mainViewModel::checkForUpdates,
                                onOpenDownloads = { navigateTopTab(RouteDownloads) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteCloudSync> {
                            CloudSyncScreen(
                                container = container,
                                localUser = user,
                                appConfig = appConfig,
                                onRunCommandInTerminal = { cmdText ->
                                    toolsViewModel.executeCommand(cmdText, user.customPrefix ?: appConfig.commandPrefix)
                                    navigateTopTab(RouteCommands)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
