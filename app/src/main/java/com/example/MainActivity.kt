package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.browser.ChromeLauncher
import com.example.ui.navigation.AgentWorkspaceRoute
import com.example.ui.navigation.ChromeBrowserRoute
import com.example.ui.navigation.ProjectEditorRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StudioHomeRoute
import com.example.ui.screens.AetherWorkspaceScreen
import com.example.ui.screens.ChromeBrowserScreen
import com.example.ui.screens.ProjectEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.AetherAccent
import com.example.ui.theme.AetherAccentContainer
import com.example.ui.theme.AetherBg
import com.example.ui.theme.AetherBorder
import com.example.ui.theme.AetherCard
import com.example.ui.theme.AetherCardElevated
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherInk
import com.example.ui.theme.AetherInkSecondary
import com.example.ui.theme.AetherStudioTheme
import com.example.ui.theme.AetherSurface
import com.example.ui.viewmodel.AgentViewModel
import com.example.ui.viewmodel.AppContainer
import com.example.ui.viewmodel.CopilotViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.example.updates.AppUpdateUiState

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AetherBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AetherSurface.toArgb()),
        )
        appContainer = AppContainer(applicationContext)

        setContent {
            AetherStudioTheme {
                AetherStudioApp(appContainer = appContainer)
            }
        }
    }
}

@Composable
private fun AetherStudioApp(appContainer: AppContainer) {
    val factory = appContainer.studioViewModelFactory()
    val agentViewModel: AgentViewModel = viewModel(factory = factory)
    val studioViewModel: StudioViewModel = viewModel(factory = factory)
    val copilotViewModel: CopilotViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    val context = LocalContext.current
    val activity = context as? Activity

    val updateState by settingsViewModel.updateState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        settingsViewModel.checkForUpdates(userInitiated = false)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isInEditor = currentDestination?.hasRoute<ProjectEditorRoute>() == true

    val agentLabel = stringResource(R.string.nav_agent)
    val studioLabel = stringResource(R.string.nav_studio)
    val browserLabel = stringResource(R.string.nav_browser)
    val settingsLabel = stringResource(R.string.nav_settings)

    val isAgentSelected = currentDestination?.hasRoute<AgentWorkspaceRoute>() == true
    val isStudioSelected = currentDestination?.hasRoute<StudioHomeRoute>() == true
    val isBrowserSelected = currentDestination?.hasRoute<ChromeBrowserRoute>() == true
    val isSettingsSelected = currentDestination?.hasRoute<SettingsRoute>() == true

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isInEditor

        Scaffold(
            containerColor = AetherBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail && !isInEditor) {
                    NavigationBar(
                        containerColor = AetherSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        NavigationBarItem(
                            selected = isAgentSelected,
                            onClick = { navigateTopLevel(AgentWorkspaceRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isAgentSelected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = agentLabel,
                                )
                            },
                            label = { Text(agentLabel) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                            modifier = Modifier.testTag("nav_agent"),
                        )
                        NavigationBarItem(
                            selected = isStudioSelected,
                            onClick = { navigateTopLevel(StudioHomeRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isStudioSelected) Icons.Rounded.Movie else Icons.Outlined.Movie,
                                    contentDescription = studioLabel,
                                )
                            },
                            label = { Text(studioLabel) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                            modifier = Modifier.testTag("nav_studio"),
                        )
                        NavigationBarItem(
                            selected = isBrowserSelected,
                            onClick = { navigateTopLevel(ChromeBrowserRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isBrowserSelected) Icons.Rounded.Public else Icons.Outlined.Public,
                                    contentDescription = browserLabel,
                                )
                            },
                            label = { Text(browserLabel) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                            modifier = Modifier.testTag("nav_browser"),
                        )
                        NavigationBarItem(
                            selected = isSettingsSelected,
                            onClick = { navigateTopLevel(SettingsRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = settingsLabel,
                                )
                            },
                            label = { Text(settingsLabel) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                            modifier = Modifier.testTag("nav_settings"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = AetherSurface,
                        contentColor = Color.White,
                    ) {
                        NavigationRailItem(
                            selected = isAgentSelected,
                            onClick = { navigateTopLevel(AgentWorkspaceRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isAgentSelected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = agentLabel,
                                )
                            },
                            label = { Text(agentLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                        )
                        NavigationRailItem(
                            selected = isStudioSelected,
                            onClick = { navigateTopLevel(StudioHomeRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isStudioSelected) Icons.Rounded.Movie else Icons.Outlined.Movie,
                                    contentDescription = studioLabel,
                                )
                            },
                            label = { Text(studioLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                        )
                        NavigationRailItem(
                            selected = isBrowserSelected,
                            onClick = { navigateTopLevel(ChromeBrowserRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isBrowserSelected) Icons.Rounded.Public else Icons.Outlined.Public,
                                    contentDescription = browserLabel,
                                )
                            },
                            label = { Text(browserLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                        )
                        NavigationRailItem(
                            selected = isSettingsSelected,
                            onClick = { navigateTopLevel(SettingsRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = settingsLabel,
                                )
                            },
                            label = { Text(settingsLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AetherAccent,
                                selectedTextColor = AetherAccent,
                                indicatorColor = AetherAccentContainer,
                                unselectedIconColor = AetherInkSecondary,
                                unselectedTextColor = AetherInkSecondary,
                            ),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AgentWorkspaceRoute,
                    ) {
                        composable<AgentWorkspaceRoute> {
                            val messages by copilotViewModel.messages.collectAsStateWithLifecycle()
                            val copilotUiState by copilotViewModel.uiState.collectAsStateWithLifecycle()
                            val personaMode by copilotViewModel.personaMode.collectAsStateWithLifecycle()
                            val attachedChatImageUri by copilotViewModel.attachedImageUri.collectAsStateWithLifecycle()
                            val prefs by copilotViewModel.preferences.collectAsStateWithLifecycle()

                            val runs by agentViewModel.runs.collectAsStateWithLifecycle()
                            val selectedRunId by agentViewModel.selectedRunId.collectAsStateWithLifecycle()
                            val activeSteps by agentViewModel.activeSteps.collectAsStateWithLifecycle()
                            val artifacts by agentViewModel.artifacts.collectAsStateWithLifecycle()
                            val isAgentRunning by agentViewModel.isRunning.collectAsStateWithLifecycle()
                            val attachedMediaUri by agentViewModel.attachedMediaUri.collectAsStateWithLifecycle()
                            val attachedMediaIsVideo by agentViewModel.attachedMediaIsVideo.collectAsStateWithLifecycle()

                            AetherWorkspaceScreen(
                                messages = messages,
                                copilotUiState = copilotUiState,
                                personaMode = personaMode,
                                attachedChatImageUri = attachedChatImageUri,
                                aiDepthMode = prefs.aiDepthMode,
                                connectedConnectorIds = prefs.connectedConnectorIds,
                                runs = runs,
                                selectedRunId = selectedRunId,
                                activeSteps = activeSteps,
                                artifacts = artifacts,
                                isAgentRunning = isAgentRunning,
                                attachedMediaUri = attachedMediaUri,
                                attachedMediaIsVideo = attachedMediaIsVideo,
                                isAiKeyConfigured = copilotViewModel.isAiKeyConfigured,
                                onSelectPersona = copilotViewModel::setPersonaMode,
                                onToggleAiDepthMode = copilotViewModel::setAiDepthMode,
                                onAttachChatImage = copilotViewModel::attachImage,
                                onSendChatMessage = copilotViewModel::sendMessage,
                                onClearChatHistory = copilotViewModel::clearHistory,
                                onDismissChatError = copilotViewModel::dismissError,
                                onToggleConnectorActive = copilotViewModel::toggleConnectorActive,
                                onMarkConnectorActive = copilotViewModel::markConnectorActive,
                                onSelectRun = agentViewModel::selectRun,
                                onNewMission = agentViewModel::startNewMissionView,
                                onAttachAgentMedia = agentViewModel::attachMedia,
                                onStartAgentGoal = agentViewModel::startAutonomousGoal,
                                onStopAgentExecution = agentViewModel::stopExecution,
                                onDeleteRun = agentViewModel::deleteRun,
                                onDeleteArtifact = agentViewModel::deleteArtifact,
                                onReadArtifactText = agentViewModel::readArtifactText,
                                onBuildArtifactShareIntent = agentViewModel::buildArtifactShareIntent,
                                onOpenInAppBrowser = { url ->
                                    agentViewModel.openUrlInMiniBrowser(url)
                                    navigateTopLevel(ChromeBrowserRoute)
                                },
                                onOpenVideoStudio = { navigateTopLevel(StudioHomeRoute) },
                                onOpenStudioProject = { projectId ->
                                    studioViewModel.selectProject(projectId)
                                    navController.navigate(ProjectEditorRoute(projectId))
                                },
                            )
                        }

                        composable<StudioHomeRoute> {
                            val projects by studioViewModel.projects.collectAsStateWithLifecycle()
                            StudioHomeScreen(
                                projects = projects,
                                isAiKeyConfigured = studioViewModel.isAiKeyConfigured,
                                loadThumbnail = studioViewModel::loadCardThumbnail,
                                onCreateProject = { title, topic, aspectRatio ->
                                    studioViewModel.createProject(title, topic, aspectRatio) { newId ->
                                        navController.navigate(ProjectEditorRoute(newId))
                                    }
                                },
                                onOpenProject = { id ->
                                    studioViewModel.selectProject(id)
                                    navController.navigate(ProjectEditorRoute(id))
                                },
                                onDeleteProject = studioViewModel::deleteProject,
                                onOpenCopilot = { navigateTopLevel(AgentWorkspaceRoute) },
                            )
                        }

                        composable<ProjectEditorRoute> { entry ->
                            val route = entry.toRoute<ProjectEditorRoute>()
                            LaunchedEffect(route.projectId) {
                                studioViewModel.selectProject(route.projectId)
                            }
                            val activeProject by studioViewModel.activeProject.collectAsStateWithLifecycle()
                            val frameStrip by studioViewModel.frameStrip.collectAsStateWithLifecycle()
                            val thumbnailBitmap by studioViewModel.thumbnailBitmap.collectAsStateWithLifecycle()
                            val aiState by studioViewModel.aiState.collectAsStateWithLifecycle()
                            val isImportingVideo by studioViewModel.isImportingVideo.collectAsStateWithLifecycle()
                            val gallerySaveMessage by studioViewModel.gallerySaveMessage.collectAsStateWithLifecycle()
                            val exportState by studioViewModel.exportState.collectAsStateWithLifecycle()
                            val isTtsReady by studioViewModel.isTtsReady.collectAsStateWithLifecycle()
                            val isTtsSpeaking by studioViewModel.isTtsSpeaking.collectAsStateWithLifecycle()

                            ProjectEditorScreen(
                                project = activeProject,
                                frameStrip = frameStrip,
                                thumbnailBitmap = thumbnailBitmap,
                                aiState = aiState,
                                isImportingVideo = isImportingVideo,
                                gallerySaveMessage = gallerySaveMessage,
                                exportState = exportState,
                                isTtsReady = isTtsReady,
                                isTtsSpeaking = isTtsSpeaking,
                                onBack = {
                                    studioViewModel.stopNarration()
                                    navController.popBackStack()
                                },
                                onUpdateTitleTopic = studioViewModel::updateTitleAndTopic,
                                onVideoPicked = studioViewModel::attachVideoUri,
                                onTrimChanged = studioViewModel::updateTrimRange,
                                onAspectRatioChanged = studioViewModel::updateAspectRatio,
                                onRemoveAudioChanged = studioViewModel::updateRemoveAudio,
                                onMonetizationPreparedChanged = studioViewModel::updateMonetizationPrepared,
                                onMetadataChanged = studioViewModel::updateMetadata,
                                onAutoEditAndFill = studioViewModel::autoEditAndFillProject,
                                onRegenerateThumbnail = studioViewModel::regenerateThumbnailWithAi,
                                onSaveThumbnailToGallery = studioViewModel::saveThumbnailToGallery,
                                onClearGalleryMessage = studioViewModel::clearGalleryMessage,
                                onGenerateAiPackage = studioViewModel::generateCreatorPackage,
                                onToggleTts = studioViewModel::toggleNarrationPlayback,
                                onExportVideo = studioViewModel::exportProjectVideo,
                                onCancelExport = studioViewModel::cancelVideoExport,
                                onBuildYouTubePublishIntent = studioViewModel::buildYouTubePublishIntent,
                                onBuildThumbnailShareIntent = studioViewModel::buildThumbnailShareIntent,
                                onOpenInMiniBrowser = { url ->
                                    agentViewModel.openUrlInMiniBrowser(url)
                                    navigateTopLevel(ChromeBrowserRoute)
                                },
                            )
                        }

                        composable<ChromeBrowserRoute> {
                            val tabs by agentViewModel.browserTabs.collectAsStateWithLifecycle()
                            val activeTabId by agentViewModel.activeBrowserTabId.collectAsStateWithLifecycle()
                            val desktopMode by agentViewModel.desktopMode.collectAsStateWithLifecycle()
                            val analysisState by agentViewModel.browserAnalysisState.collectAsStateWithLifecycle()

                            ChromeBrowserScreen(
                                tabs = tabs,
                                activeTabId = activeTabId,
                                desktopMode = desktopMode,
                                analysisState = analysisState,
                                onNavigate = agentViewModel::navigateBrowser,
                                onGoHome = agentViewModel::goBrowserHome,
                                onAddTab = { agentViewModel.addBrowserTab() },
                                onSelectTab = agentViewModel::selectBrowserTab,
                                onCloseTab = agentViewModel::closeBrowserTab,
                                onSyncTabMetadata = agentViewModel::syncTabMetadata,
                                onToggleDesktopMode = agentViewModel::toggleDesktopMode,
                                onAnalyzePage = agentViewModel::analyzeBrowserPage,
                                onDismissAnalysis = agentViewModel::dismissBrowserAnalysis,
                                onCreateStudioProject = { title, url, markdown ->
                                    agentViewModel.createProjectFromBrowserResult(title, url, markdown) { newId ->
                                        studioViewModel.selectProject(newId)
                                        navController.navigate(ProjectEditorRoute(newId))
                                    }
                                },
                            )
                        }

                        composable<SettingsRoute> {
                            val prefs by settingsViewModel.preferences.collectAsStateWithLifecycle()
                            val isTtsReady by settingsViewModel.isTtsReady.collectAsStateWithLifecycle()
                            val isTtsSpeaking by settingsViewModel.isTtsSpeaking.collectAsStateWithLifecycle()
                            SettingsScreen(
                                preferences = prefs,
                                currentVersionInfo = settingsViewModel.currentVersionInfo,
                                updateState = updateState,
                                isAiKeyConfigured = settingsViewModel.isAiKeyConfigured,
                                isTtsReady = isTtsReady,
                                isTtsSpeaking = isTtsSpeaking,
                                onSelectAspectRatio = settingsViewModel::setDefaultAspectRatio,
                                onChangeTtsRate = settingsViewModel::setTtsSpeechRate,
                                onSelectCreatorStyle = settingsViewModel::setCreatorStyle,
                                onSelectAiDepthMode = settingsViewModel::setAiDepthMode,
                                onSelectUpdateChannel = settingsViewModel::setUpdateChannel,
                                onSaveRemoteManifestUrl = settingsViewModel::setRemoteManifestUrl,
                                onCheckUpdatesNow = { settingsViewModel.checkForUpdates(userInitiated = true) },
                                onPreviewUpdateDialog = settingsViewModel::previewUpdateDialog,
                                onTestTtsVoice = settingsViewModel::testTtsVoice,
                            )
                        }
                    }
                }
            }
        }
    }

    // Global In-App Update Dialogs (Google Play & Remote JSON/GitHub APK)
    when (val state = updateState) {
        is AppUpdateUiState.RemoteUpdateAvailable -> {
            AlertDialog(
                onDismissRequest = {
                    if (!state.mandatory) settingsViewModel.dismissUpdatePrompt()
                },
                containerColor = AetherCardElevated,
                titleContentColor = AetherInk,
                textContentColor = AetherInkSecondary,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = AetherAccent,
                        modifier = Modifier.size(30.dp),
                    )
                },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = AetherAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, AetherAccent.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = if (state.isPreview) {
                                    "Vista previa • v${state.versionName}"
                                } else {
                                    "Disponible • v${state.versionName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(text = state.title, style = MaterialTheme.typography.titleLarge)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Qué hay de nuevo:",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherInk,
                        )
                        Text(
                            text = state.changelog,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherInkSecondary,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            settingsViewModel.dismissUpdatePrompt()
                            ChromeLauncher.openInGoogleChrome(context, state.downloadUrl)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AetherAccent,
                            contentColor = AetherBg,
                        ),
                        modifier = Modifier.testTag("update_dialog_download_button"),
                    ) {
                        Text("Actualizar aplicación")
                    }
                },
                dismissButton = {
                    if (!state.mandatory) {
                        TextButton(onClick = settingsViewModel::dismissUpdatePrompt) {
                            Text("Más tarde", color = AetherInkSecondary)
                        }
                    }
                },
            )
        }

        is AppUpdateUiState.PlayUpdateAvailable -> {
            AlertDialog(
                onDismissRequest = settingsViewModel::dismissUpdatePrompt,
                containerColor = AetherCardElevated,
                titleContentColor = AetherInk,
                textContentColor = AetherInkSecondary,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = AetherEmerald,
                        modifier = Modifier.size(30.dp),
                    )
                },
                title = {
                    Text(
                        text = "Actualización en Google Play",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    Text(
                        text = "Hay una nueva versión de Aether Studio (${state.availableVersionCode}) lista en Google Play con mejoras y nuevas funciones.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (activity != null) {
                                settingsViewModel.startPlayUpdate(activity, state.appUpdateInfo)
                            }
                            settingsViewModel.dismissUpdatePrompt()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AetherEmerald,
                            contentColor = AetherBg,
                        ),
                    ) {
                        Text("Actualizar ahora")
                    }
                },
                dismissButton = {
                    TextButton(onClick = settingsViewModel::dismissUpdatePrompt) {
                        Text("Luego", color = AetherInkSecondary)
                    }
                },
            )
        }

        is AppUpdateUiState.PlayUpdateReadyToInstall -> {
            AlertDialog(
                onDismissRequest = settingsViewModel::dismissUpdatePrompt,
                containerColor = AetherCardElevated,
                titleContentColor = AetherInk,
                textContentColor = AetherInkSecondary,
                title = { Text("Actualización descargada") },
                text = {
                    Text("La nueva versión de Aether Studio se descargó desde Google Play. Reinicia ahora para completar la instalación.")
                },
                confirmButton = {
                    Button(
                        onClick = settingsViewModel::completePlayUpdate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AetherEmerald,
                            contentColor = AetherBg,
                        ),
                    ) {
                        Text("Instalar y reiniciar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = settingsViewModel::dismissUpdatePrompt) {
                        Text("Más tarde", color = AetherInkSecondary)
                    }
                },
            )
        }

        else -> Unit
    }
}
