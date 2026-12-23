package com.velvet.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.update.AppUpdateInfo
import com.velvet.app.data.update.UpdateInstallResult
import com.velvet.app.di.VelvetContainer
import com.velvet.app.ui.components.FloatingGlassNavBar
import com.velvet.app.ui.components.TvGlassNavRail
import com.velvet.app.ui.components.UpdatePromptBanner
import com.velvet.app.ui.components.VelvetNavItem
import com.velvet.app.ui.components.rememberIsTvOrWideLayout
import com.velvet.app.ui.screens.auth.AuthScreen
import com.velvet.app.ui.screens.detail.DetailScreen
import com.velvet.app.ui.screens.downloads.DownloadsScreen
import com.velvet.app.ui.screens.home.HomeScreen
import com.velvet.app.ui.screens.jellyseerr.JellyseerrScreen
import com.velvet.app.ui.screens.library.LibraryScreen
import com.velvet.app.ui.screens.player.PlayerScreen
import com.velvet.app.ui.screens.search.SearchScreen
import com.velvet.app.ui.screens.settings.SettingsScreen
import com.velvet.app.ui.screens.splash.VelvetSplashScreen
import com.velvet.app.ui.theme.VelvetTheme
import kotlinx.coroutines.launch

object VelvetRoutes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val JELLYSEERR = "jellyseerr"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{itemId}"
    const val PLAYER = "player/{itemId}"

    fun detail(itemId: String) = "detail/$itemId"
    fun player(itemId: String) = "player/$itemId"
}

@Composable
fun VelvetApp(container: VelvetContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session by container.preferencesStore.sessionFlow.collectAsState(initial = VelvetSessionState())
    val isWideLayout = rememberIsTvOrWideLayout()
    val navController = rememberNavController()
    var pendingJellyseerrQuery by remember { mutableStateOf("") }

    // Global auto-update state
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateDismissed by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.autoCheckUpdates) {
        if (session.autoCheckUpdates && availableUpdate == null) {
            container.appUpdateManager.checkForUpdate().onSuccess { found ->
                availableUpdate = found
            }
        }
    }

    // Only redirect to login if the server explicitly rejects the saved AccessToken with HTTP 401
    LaunchedEffect(Unit) {
        container.jellyfinRepository.sessionExpiredFlow.collect {
            if (navController.currentDestination?.route != VelvetRoutes.AUTH) {
                navController.navigate(VelvetRoutes.AUTH) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    fun triggerUpdateInstall() {
        val target = availableUpdate ?: return
        if (isDownloadingUpdate) return
        scope.launch {
            isDownloadingUpdate = true
            updateProgress = 0f
            updateStatusMessage = "Baixando Velvet v${target.latestVersion}..."
            when (val res = container.appUpdateManager.downloadAndInstall(context, target) { updateProgress = it }) {
                UpdateInstallResult.InstallerLaunched -> {
                    updateStatusMessage = "Instalador aberto. Confirme para atualizar."
                }
                UpdateInstallResult.NeedsInstallPermission -> {
                    updateStatusMessage = "Permita instalar apps do Velvet e toque em Atualizar novamente."
                }
                is UpdateInstallResult.Error -> {
                    updateStatusMessage = res.message
                }
            }
            isDownloadingUpdate = false
        }
    }

    val topLevelItems = remember {
        listOf(
            VelvetNavItem(VelvetRoutes.HOME, "Início", Icons.Rounded.Home),
            VelvetNavItem(VelvetRoutes.LIBRARY, "Catálogo", Icons.Rounded.VideoLibrary),
            VelvetNavItem(VelvetRoutes.SEARCH, "Buscar", Icons.Rounded.Search),
            VelvetNavItem(VelvetRoutes.JELLYSEERR, "Pedidos", Icons.Rounded.AutoAwesome),
            VelvetNavItem(VelvetRoutes.DOWNLOADS, "Offline", Icons.Rounded.DownloadForOffline),
            VelvetNavItem(VelvetRoutes.SETTINGS, "Ajustes", Icons.Rounded.Settings),
        )
    }
    val topLevelRoutes = remember(topLevelItems) { topLevelItems.map { it.route }.toSet() }

    VelvetTheme(
        preset = session.themePreset,
        appearance = com.velvet.app.ui.theme.VelvetAppearanceConfig(
            enableScanlines = session.enableScanlines,
            showPosterRatings = session.showPosterRatings,
        ),
    ) {
        val navBackStack by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStack?.destination?.route.orEmpty()
        val showChrome = currentRoute in topLevelRoutes
        val showUpdateBanner = availableUpdate != null &&
            !updateDismissed &&
            currentRoute != VelvetRoutes.SPLASH &&
            !currentRoute.startsWith("player/")

        fun navigateTopLevel(route: String) {
            if (route == currentRoute) return
            navController.navigate(route) {
                popUpTo(VelvetRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showChrome && isWideLayout) {
                    TvGlassNavRail(
                        items = topLevelItems,
                        currentRoute = currentRoute,
                        onSelect = ::navigateTopLevel,
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = VelvetRoutes.SPLASH,
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(160)) },
                    ) {
                        composable(VelvetRoutes.SPLASH) {
                            VelvetSplashScreen(
                                fullAnimation = session.fullSplashAnimation,
                                onFinished = {
                                    scope.launch {
                                        val persisted = container.preferencesStore.currentSession()
                                        val target = if (persisted.isAuthenticated) VelvetRoutes.HOME else VelvetRoutes.AUTH
                                        navController.navigate(target) {
                                            popUpTo(VelvetRoutes.SPLASH) { inclusive = true }
                                        }
                                    }
                                },
                            )
                        }

                        composable(VelvetRoutes.AUTH) {
                            AuthScreen(
                                jellyfinRepository = container.jellyfinRepository,
                                onAuthenticated = {
                                    navController.navigate(VelvetRoutes.HOME) {
                                        popUpTo(VelvetRoutes.AUTH) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(VelvetRoutes.HOME) {
                            HomeScreen(
                                jellyfinRepository = container.jellyfinRepository,
                                isWideLayout = isWideLayout,
                                onOpenDetail = { navController.navigate(VelvetRoutes.detail(it)) },
                                onPlayItem = { navController.navigate(VelvetRoutes.player(it)) },
                            )
                        }

                        composable(VelvetRoutes.LIBRARY) {
                            LibraryScreen(
                                jellyfinRepository = container.jellyfinRepository,
                                isWideLayout = isWideLayout,
                                onOpenDetail = { navController.navigate(VelvetRoutes.detail(it)) },
                            )
                        }

                        composable(VelvetRoutes.SEARCH) {
                            SearchScreen(
                                jellyfinRepository = container.jellyfinRepository,
                                isWideLayout = isWideLayout,
                                onOpenDetail = { navController.navigate(VelvetRoutes.detail(it)) },
                                onPlayItem = { navController.navigate(VelvetRoutes.player(it)) },
                                onSearchInJellyseerr = { query ->
                                    pendingJellyseerrQuery = query
                                    navigateTopLevel(VelvetRoutes.JELLYSEERR)
                                },
                            )
                        }

                        composable(VelvetRoutes.JELLYSEERR) {
                            JellyseerrScreen(
                                jellyseerrRepository = container.jellyseerrRepository,
                                preferencesStore = container.preferencesStore,
                                isWideLayout = isWideLayout,
                                initialSearchQuery = pendingJellyseerrQuery,
                                onClearInitialQuery = { pendingJellyseerrQuery = "" },
                            )
                        }

                        composable(VelvetRoutes.DOWNLOADS) {
                            DownloadsScreen(
                                downloadRepository = container.downloadRepository,
                                isWideLayout = isWideLayout,
                                onPlayOffline = { navController.navigate(VelvetRoutes.player(it)) },
                            )
                        }

                        composable(VelvetRoutes.SETTINGS) {
                            SettingsScreen(
                                preferencesStore = container.preferencesStore,
                                jellyfinRepository = container.jellyfinRepository,
                                jellyseerrRepository = container.jellyseerrRepository,
                                downloadRepository = container.downloadRepository,
                                availableUpdate = availableUpdate,
                                isDownloadingUpdate = isDownloadingUpdate,
                                updateProgress = updateProgress,
                                onCheckForUpdates = {
                                    container.appUpdateManager.checkForUpdate().fold(
                                        onSuccess = { found ->
                                            availableUpdate = found
                                            updateDismissed = false
                                            if (found != null) {
                                                "Nova versão v${found.latestVersion} encontrada!"
                                            } else {
                                                "Você já está na versão mais recente."
                                            }
                                        },
                                        onFailure = { "Não foi possível verificar agora." },
                                    )
                                },
                                onInstallUpdate = ::triggerUpdateInstall,
                                isWideLayout = isWideLayout,
                                onLoggedOut = {
                                    navController.navigate(VelvetRoutes.AUTH) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(
                            route = VelvetRoutes.DETAIL,
                            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(240)) + fadeIn(tween(200))
                            },
                            exitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(220)) + fadeOut(tween(180))
                            },
                        ) { backStack ->
                            val itemId = backStack.arguments?.getString("itemId").orEmpty()
                            DetailScreen(
                                itemId = itemId,
                                jellyfinRepository = container.jellyfinRepository,
                                downloadRepository = container.downloadRepository,
                                isWideLayout = isWideLayout,
                                onBack = { navController.popBackStack() },
                                onPlayItem = { navController.navigate(VelvetRoutes.player(it)) },
                            )
                        }

                        composable(
                            route = VelvetRoutes.PLAYER,
                            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
                        ) { backStack ->
                            val itemId = backStack.arguments?.getString("itemId").orEmpty()
                            PlayerScreen(
                                itemId = itemId,
                                jellyfinRepository = container.jellyfinRepository,
                                downloadRepository = container.downloadRepository,
                                preferencesStore = container.preferencesStore,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    if (showChrome && !isWideLayout) {
                        FloatingGlassNavBar(
                            items = topLevelItems,
                            currentRoute = currentRoute,
                            onSelect = ::navigateTopLevel,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }

                    // Global non-intrusive Linear/Apple update banner
                    UpdatePromptBanner(
                        update = if (showUpdateBanner) availableUpdate else null,
                        isDownloading = isDownloadingUpdate,
                        progress = updateProgress,
                        statusMessage = updateStatusMessage,
                        onUpdateClick = ::triggerUpdateInstall,
                        onDismiss = { updateDismissed = true },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}
