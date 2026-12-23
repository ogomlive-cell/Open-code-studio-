package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AgentPhase
import com.example.model.StudioTab
import com.example.ui.components.CyberAmbientBackdrop
import com.example.ui.components.EndpointSettingsSheet
import com.example.ui.components.FloatingDock
import com.example.ui.components.NineRouterSheet
import com.example.ui.components.OfflineModelSheet
import com.example.ui.components.OpenCodeSheet
import com.example.ui.components.SignalWaveformStrip
import com.example.ui.components.StudioTopBar
import com.example.ui.components.TermuxLocalhostSheet
import com.example.ui.components.shimmerSweep
import com.example.ui.screens.InstalledSkillsScreen
import com.example.ui.screens.SkillsStoreScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.delay

@Composable
fun StudioApp(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val localSkills by viewModel.localSkills.collectAsStateWithLifecycle()
    val activeSkills by viewModel.activeSkills.collectAsStateWithLifecycle()
    val agentPhase by viewModel.agentPhase.collectAsStateWithLifecycle()
    val consoleEntries by viewModel.consoleEntries.collectAsStateWithLifecycle()
    val promptInput by viewModel.promptInput.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val storeState by viewModel.storeState.collectAsStateWithLifecycle()
    val installStates by viewModel.installStates.collectAsStateWithLifecycle()
    val previewRepo by viewModel.previewRepo.collectAsStateWithLifecycle()
    val previewFile by viewModel.previewFile.collectAsStateWithLifecycle()
    val isLoadingPreview by viewModel.isLoadingPreview.collectAsStateWithLifecycle()
    val previewError by viewModel.previewError.collectAsStateWithLifecycle()
    val pingStatus by viewModel.pingStatus.collectAsStateWithLifecycle()
    val isPinging by viewModel.isPinging.collectAsStateWithLifecycle()
    val termuxDetected by viewModel.termuxDetected.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val spokenCaption by viewModel.spokenCaption.collectAsStateWithLifecycle()
    val isAutopilotActive by viewModel.isAutopilotActive.collectAsStateWithLifecycle()

    val termuxAppInstalled = remember {
        context.packageManager.getLaunchIntentForPackage("com.termux") != null
    }

    val highMotion = LocalHighMotion.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showOpenCodeSheet by remember { mutableStateOf(false) }
    var showOfflineSheet by remember { mutableStateOf(false) }
    var showTermuxSheet by remember { mutableStateOf(false) }
    var showRouterSheet by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(highMotion) }

    LaunchedEffect(Unit) {
        if (showIntro) {
            delay(900)
            showIntro = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (selectedTab != StudioTab.WORKSPACE && previewRepo == null) {
        BackHandler {
            viewModel.selectTab(StudioTab.WORKSPACE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .imePadding()
    ) {
        CyberAmbientBackdrop(
            phase = agentPhase,
            isAutopilotActive = isAutopilotActive,
            isSpeaking = isSpeaking
        )

        Column(modifier = Modifier.fillMaxSize()) {
            StudioTopBar(
                highMotionEnabled = settings.highMotionEnabled,
                voiceEnabled = voiceEnabled,
                isSpeaking = isSpeaking,
                activeSkillCount = activeSkills.size,
                onToggleHighMotion = { viewModel.toggleHighMotion() },
                onToggleVoice = { viewModel.toggleVoiceNarration() },
                onOpenSettings = {
                    viewModel.speak("Opening studio settings.")
                    showSettingsSheet = true
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        if (highMotion) {
                            (fadeIn(tween(240)) + slideInHorizontally(tween(280)) { it / 8 * dir }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -it / 10 * dir })
                        } else {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        }
                    },
                    label = "studio_tab_switch"
                ) { tab ->
                    when (tab) {
                        StudioTab.WORKSPACE -> WorkspaceScreen(
                            settings = settings,
                            phase = agentPhase,
                            entries = consoleEntries,
                            activeSkills = activeSkills,
                            promptInput = promptInput,
                            termuxDetected = termuxDetected,
                            isAutopilotActive = isAutopilotActive,
                            isSpeaking = isSpeaking,
                            spokenCaption = spokenCaption,
                            onPromptChange = viewModel::updatePromptInput,
                            onSubmit = viewModel::submitInput,
                            onStop = viewModel::stopExecution,
                            onClear = viewModel::clearConsole,
                            onSwitchMode = viewModel::switchEngineMode,
                            onToggleOfflineMode = viewModel::toggleOfflineMode,
                            onOpenOpenCode = { showOpenCodeSheet = true },
                            onOpenOfflineModels = { showOfflineSheet = true },
                            onOpenTermux = { showTermuxSheet = true },
                            onOpenNineRouter = { showRouterSheet = true },
                            onToggleAutopilot = viewModel::toggleAutopilot,
                            onRunAutopilotMission = viewModel::runAutopilotMission,
                            onInjectSkill = viewModel::injectSkillIntoPrompt,
                            onRunQuickShell = viewModel::runQuickShellCommand,
                            onOpenSettings = {
                                viewModel.speak("Opening endpoint settings.")
                                showSettingsSheet = true
                            },
                            onSpeak = viewModel::speak,
                            onCopyFeedback = viewModel::showMessage,
                            buildExportText = viewModel::buildExportTranscript
                        )

                        StudioTab.SKILLS -> InstalledSkillsScreen(
                            skills = localSkills,
                            onToggleActive = viewModel::toggleSkillActive,
                            onCreateSkill = viewModel::createCustomSkill,
                            onUpdateSkill = viewModel::updateExistingSkill,
                            onDeleteSkill = viewModel::deleteSkill,
                            onImportFileUri = viewModel::importSkillFromUri
                        )

                        StudioTab.STORE -> SkillsStoreScreen(
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            storeState = storeState,
                            installStates = installStates,
                            previewRepo = previewRepo,
                            previewFile = previewFile,
                            isLoadingPreview = isLoadingPreview,
                            previewError = previewError,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCategorySelected = { category ->
                                viewModel.speak("Filtering store by ${category.label}.")
                                viewModel.selectCategory(category)
                            },
                            onRefresh = {
                                viewModel.speak("Refreshing GitHub skills store.")
                                viewModel.loadStoreSkills(immediate = true)
                            },
                            onOpenPreview = viewModel::openRepoPreview,
                            onClosePreview = viewModel::closeRepoPreview,
                            onInstall = viewModel::installRemoteSkill
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = ObsidianElevated,
                        contentColor = TextPrimary
                    )
                }
            }

            FloatingDock(
                selectedTab = selectedTab,
                activeSkillCount = activeSkills.size,
                onTabSelected = viewModel::selectTab
            )
        }

        AnimatedVisibility(
            visible = showIntro,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(320)) + scaleOut(targetScale = 1.06f, animationSpec = tween(320))
        ) {
            MotionLaunchOverlay()
        }
    }

    if (showSettingsSheet) {
        EndpointSettingsSheet(
            settings = settings,
            termuxDetected = termuxDetected,
            skillsDirectoryPath = viewModel.skillsDirectoryPath,
            pingStatus = pingStatus,
            isPinging = isPinging,
            onTestConnection = viewModel::testEndpointConnection,
            onSave = viewModel::updateEndpointSettings,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showOpenCodeSheet) {
        OpenCodeSheet(
            pingStatus = pingStatus,
            isPinging = isPinging,
            onConnectLocalServer = viewModel::connectOpenCodeServer,
            onPingServer = { url -> viewModel.testEndpointConnection(url, "") },
            onRunInConsole = viewModel::runQuickShellCommand,
            onSpeak = viewModel::speak,
            onCopyMessage = viewModel::showMessage,
            onDismiss = { showOpenCodeSheet = false }
        )
    }

    if (showOfflineSheet) {
        OfflineModelSheet(
            settings = settings,
            pingStatus = pingStatus,
            isPinging = isPinging,
            onTestConnection = viewModel::testEndpointConnection,
            onSpeak = viewModel::speak,
            onSave = viewModel::saveOfflineModelConfig,
            onDismiss = { showOfflineSheet = false }
        )
    }

    if (showTermuxSheet) {
        TermuxLocalhostSheet(
            termuxInstalled = termuxAppInstalled || termuxDetected,
            pingStatus = pingStatus,
            onTestPort = { url -> viewModel.testEndpointConnection(url, "") },
            onRunInConsole = { cmd -> viewModel.runQuickShellCommand(cmd) },
            onSpeak = viewModel::speak,
            onCopyMessage = viewModel::showMessage,
            onDismiss = { showTermuxSheet = false }
        )
    }

    if (showRouterSheet) {
        NineRouterSheet(
            settings = settings,
            onSpeak = viewModel::speak,
            onApplyKey = viewModel::applyRouterApiKey,
            onDismiss = { showRouterSheet = false }
        )
    }
}

@Composable
private fun MotionLaunchOverlay() {
    val logoScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(280))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        CyberAmbientBackdrop(
            phase = AgentPhase.STREAMING,
            isAutopilotActive = false,
            isSpeaking = true
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(32.dp)
                .graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = contentAlpha.value
                }
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .shimmerSweep(enabled = true, durationMs = 1_500, maxAlpha = 0.25f),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_opencode_logo_1797985748696),
                    contentDescription = "OpenCode Studio logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(26.dp))
                )
            }
            Text(
                text = "OpenCode Studio",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Text(
                text = "VOICE + OFFLINE AI + 9ROUTER READY",
                style = MaterialTheme.typography.labelSmall,
                color = CyberEmerald
            )
            SignalWaveformStrip(
                phase = AgentPhase.STREAMING,
                isSpeaking = true,
                barCount = 22,
                modifier = Modifier.padding(horizontal = 42.dp)
            )
        }
    }
}
