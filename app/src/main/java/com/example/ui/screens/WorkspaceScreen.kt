package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgentPhase
import com.example.model.ConsoleEntry
import com.example.model.EngineMode
import com.example.model.EntryRole
import com.example.model.LocalSkill
import com.example.model.StudioSettings
import com.example.ui.components.AgentPulseOrb
import com.example.ui.components.AutopilotActionButton
import com.example.ui.components.SignalWaveformStrip
import com.example.ui.components.ambientBreathingScale
import com.example.ui.components.animatedCyberBorder
import com.example.ui.components.shimmerSweep
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.TerminalPromptStyle
import com.example.ui.theme.tactilePressScale

private sealed interface MessageSegment {
    data class Plain(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

@Composable
fun WorkspaceScreen(
    settings: StudioSettings,
    phase: AgentPhase,
    entries: List<ConsoleEntry>,
    activeSkills: List<LocalSkill>,
    promptInput: String,
    termuxDetected: Boolean,
    isAutopilotActive: Boolean,
    isSpeaking: Boolean,
    spokenCaption: String?,
    onPromptChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
    onSwitchMode: (EngineMode) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onOpenOpenCode: () -> Unit,
    onOpenOfflineModels: () -> Unit,
    onOpenTermux: () -> Unit,
    onOpenNineRouter: () -> Unit,
    onToggleAutopilot: () -> Unit,
    onRunAutopilotMission: (String, String) -> Unit,
    onInjectSkill: (LocalSkill) -> Unit,
    onRunQuickShell: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSpeak: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    buildExportText: () -> String,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isRunning = phase == AgentPhase.THINKING ||
        phase == AgentPhase.STREAMING ||
        phase == AgentPhase.EXECUTING

    // Auto-scroll smoothly to latest entry / streamed line
    LaunchedEffect(entries.size, entries.lastOrNull()?.text?.length) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Compact Live Agent Pulse Hero Card with rotating cyber sweep border
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .animatedCyberBorder(
                        active = true,
                        cornerRadius = 20.dp,
                        strokeWidth = if (isRunning) 1.8.dp else 1.2.dp
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_console_banner_1797985746467),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.55f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianDeep.copy(alpha = 0.96f),
                                        ObsidianDeep.copy(alpha = 0.72f),
                                        ObsidianDeep.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AgentPulseOrb(phase = phase, size = 46.dp)
                                Column {
                                    Text(
                                        text = phase.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = when (phase) {
                                            AgentPhase.ERROR -> CoralError
                                            AgentPhase.THINKING -> StudioGold
                                            AgentPhase.STREAMING -> CyanStream
                                            else -> CyberEmerald
                                        }
                                    )
                                    Text(
                                        text = when {
                                            settings.isOfflineMode -> "Offline • ${settings.offlineModelName}"
                                            settings.engineMode == EngineMode.SHELL ->
                                                if (termuxDetected) "Termux shell ready" else "Android sh sandbox"
                                            else -> settings.apiBaseUrl.removePrefix("http://").removePrefix("https://")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (settings.isOfflineMode) StudioGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onSpeak("Exporting console session transcript.")
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "OpenCode Session Export")
                                            putExtra(Intent.EXTRA_TEXT, buildExportText())
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Session"))
                                    },
                                    modifier = Modifier.testTag("export_console_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.IosShare,
                                        contentDescription = stringResource(R.string.cd_export_output),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClear()
                                    },
                                    modifier = Modifier.testTag("clear_console_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = stringResource(R.string.cd_clear_console),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Live harmonic waveform telemetry reacting to AgentPhase & TTS voice
                        SignalWaveformStrip(
                            phase = phase,
                            isSpeaking = isSpeaking || isAutopilotActive
                        )

                        // Compact SH / API mode switch row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EngineMode.entries.forEach { mode ->
                                val selected = mode == settings.engineMode
                                val bg by animateColorAsState(
                                    targetValue = if (selected) CyberEmeraldContainer else ObsidianVoid.copy(alpha = 0.65f),
                                    label = "chip_mode_bg"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (selected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "chip_mode_fg"
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) CyberEmerald.copy(alpha = 0.7f) else ObsidianBorder
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSwitchMode(mode)
                                        }
                                        .testTag("workspace_mode_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (mode == EngineMode.SHELL) Icons.Outlined.Terminal
                                            else Icons.Outlined.AutoAwesome,
                                            contentDescription = mode.label,
                                            tint = fg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Streaming Terminal / Agent Console List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(180)) + slideInVertically { it / 6 },
                        exit = fadeOut()
                    ) {
                        ConsoleEntryCard(
                            entry = entry,
                            onCopy = { text -> onCopyFeedback(text) },
                            onOpenSettings = onOpenSettings,
                            onSwitchToShell = { onSwitchMode(EngineMode.SHELL) }
                        )
                    }
                }
            }

            // Floating Horizontal Quick-Action Skill & Command Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeSkills, key = { it.id }) { skill ->
                    val src = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioGoldContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(src)
                            .clickable(
                                interactionSource = src,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onInjectSkill(skill)
                                }
                            )
                            .testTag("skill_chip_${skill.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Inject skill",
                                tint = StudioGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = skill.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = StudioGold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (settings.engineMode == EngineMode.SHELL) {
                    val quickCommands = listOf(
                        "ls -la opencode_skills" to "ls skills",
                        "pwd && uname -a" to "sys info",
                        "env | head -n 12" to "env check"
                    )
                    items(quickCommands) { (cmd, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorderBright),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .shimmerSweep(enabled = true, color = CyberEmerald, durationMs = 3_400, maxAlpha = 0.14f)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRunQuickShell(cmd)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "$",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberEmerald
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // One-tap Autopilot Mission Chips displayed when Autopilot is armed & idle
            AnimatedVisibility(
                visible = isAutopilotActive && !isRunning,
                enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(150))
            ) {
                val missions = listOf(
                    "Scan Skills" to "ls -la opencode_skills",
                    "Build Report" to "mkdir -p opencode_workspace && printf '# OpenCode Report\\nGenerated by Autopilot\\n' > opencode_workspace/report.md && ls -la opencode_workspace && cat opencode_workspace/report.md",
                    "System Audit" to "pwd && uname -a && ls -la"
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(missions) { (label, cmd) ->
                        val mSrc = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyberEmeraldContainer,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tactilePressScale(mSrc, targetScale = 0.93f)
                                .clip(RoundedCornerShape(12.dp))
                                .animatedCyberBorder(active = true, cornerRadius = 12.dp, strokeWidth = 1.2.dp)
                                .shimmerSweep(enabled = true, color = CyanStream, durationMs = 1_800, maxAlpha = 0.25f)
                                .clickable(
                                    interactionSource = mSrc,
                                    indication = null,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRunAutopilotMission(label, cmd)
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = label,
                                    tint = CyanStream,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyanStream
                                )
                            }
                        }
                    }
                }
            }

            // Input Bar docked above the Autopilot button & floating navigation bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 6.dp)
                    .animatedCyberBorder(
                        active = isAutopilotActive || isRunning || promptInput.isNotEmpty(),
                        cornerRadius = 20.dp,
                        strokeWidth = if (isAutopilotActive || isRunning) 1.6.dp else 1.1.dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (settings.engineMode == EngineMode.SHELL) "$ " else "> ",
                        style = TerminalPromptStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (settings.engineMode == EngineMode.SHELL) CyberEmerald else CyanStream
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (promptInput.isEmpty()) {
                            Text(
                                text = if (settings.engineMode == EngineMode.SHELL) {
                                    "Enter shell command (e.g. ls -la)"
                                } else {
                                    stringResource(R.string.prompt_placeholder)
                                },
                                style = TerminalPromptStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = promptInput,
                            onValueChange = onPromptChange,
                            textStyle = TerminalPromptStyle.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(CyberEmerald),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("console_input")
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val sendSource = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = if (isRunning) CoralError else CyberEmerald,
                        modifier = Modifier
                            .size(48.dp)
                            .ambientBreathingScale(active = isRunning || isAutopilotActive, peakScale = 1.07f, durationMs = 900)
                            .tactilePressScale(sendSource, targetScale = 0.90f)
                            .clip(CircleShape)
                            .shimmerSweep(
                                enabled = true,
                                color = Color.White,
                                durationMs = 1_900,
                                maxAlpha = 0.28f
                            )
                            .testTag(if (isRunning) "stop_button" else "send_button")
                            .clickable(
                                interactionSource = sendSource,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isRunning) onStop() else onSubmit()
                                }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(
                                    if (isRunning) R.string.cd_stop_execution else R.string.cd_send_command
                                ),
                                tint = if (isRunning) ObsidianVoid else OnCyberEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Autopilot Automation Button DIRECTLY BELOW chat/command input box
            AutopilotActionButton(
                isAutopilotActive = isAutopilotActive,
                isRunningTask = isRunning,
                isSpeaking = isSpeaking,
                spokenCaption = spokenCaption,
                onToggleAutopilot = onToggleAutopilot,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp)
            )

            // Studio Utility Action Row: OpenCode | Offline/Online AI Mode | Model Picker | Termux Localhost | 9Router API Key
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "utility_opencode") {
                    val opencodeSrc = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CyberEmeraldContainer,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(opencodeSrc, targetScale = 0.94f)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerSweep(
                                enabled = true,
                                color = CyberEmerald,
                                durationMs = 2_800,
                                maxAlpha = 0.20f
                            )
                            .testTag("opencode_button")
                            .clickable(
                                interactionSource = opencodeSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSpeak("Opening OpenCode.")
                                    onOpenOpenCode()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_opencode_logo_1797985748696),
                                contentDescription = "Open OpenCode",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OpenCode",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyberEmerald,
                                maxLines = 1
                            )
                        }
                    }
                }

                item(key = "utility_offline_toggle") {
                    val offlineSrc = remember { MutableInteractionSource() }
                    val offlineBg by animateColorAsState(
                        targetValue = if (settings.isOfflineMode) StudioGoldContainer else ObsidianCard,
                        label = "offline_btn_bg"
                    )
                    val offlineFg by animateColorAsState(
                        targetValue = if (settings.isOfflineMode) StudioGold else CyberEmerald,
                        label = "offline_btn_fg"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = offlineBg,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(offlineSrc, targetScale = 0.94f)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerSweep(
                                enabled = settings.isOfflineMode,
                                color = StudioGold,
                                durationMs = 2_400,
                                maxAlpha = 0.22f
                            )
                            .testTag("offline_online_mode_button")
                            .clickable(
                                interactionSource = offlineSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleOfflineMode()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (settings.isOfflineMode) Icons.Outlined.CloudOff else Icons.Outlined.CloudQueue,
                                contentDescription = "Toggle offline or online mode",
                                tint = offlineFg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (settings.isOfflineMode) "Offline" else "Online",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = offlineFg,
                                maxLines = 1
                            )
                        }
                    }
                }

                item(key = "utility_model_picker") {
                    // Compact button to choose any offline AI model (.gguf / Ollama / llama.cpp)
                    val modelSrc = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .tactilePressScale(modelSrc, targetScale = 0.93f)
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("offline_model_picker_button")
                            .clickable(
                                interactionSource = modelSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSpeak("Opening offline AI model setup.")
                                    onOpenOfflineModels()
                                }
                            )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = "Configure offline AI model",
                                tint = StudioGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                item(key = "utility_termux") {
                    val termuxSrc = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(termuxSrc, targetScale = 0.94f)
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("termux_localhost_button")
                            .clickable(
                                interactionSource = termuxSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSpeak("Opening Termux terminal for localhost.")
                                    onOpenTermux()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = "Open Termux localhost terminal",
                                tint = CyberEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Termux",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyberEmerald,
                                maxLines = 1
                            )
                        }
                    }
                }

                item(key = "utility_ninerouter") {
                    val routerSrc = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(routerSrc, targetScale = 0.94f)
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("nine_router_button")
                            .clickable(
                                interactionSource = routerSrc,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSpeak("Opening 9Router to get your API key.")
                                    onOpenNineRouter()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Router,
                                contentDescription = "Open 9Router for API key",
                                tint = CyanStream,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "9Router",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyanStream,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleEntryCard(
    entry: ConsoleEntry,
    onCopy: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchToShell: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val highMotion = LocalHighMotion.current

    val accentColor = when (entry.role) {
        EntryRole.SYSTEM -> StudioGold
        EntryRole.USER -> CyberEmerald
        EntryRole.AGENT -> CyanStream
        EntryRole.SHELL_OUT -> CyberEmerald
        EntryRole.SHELL_ERR, EntryRole.ERROR -> CoralError
    }
    val cardBg = when (entry.role) {
        EntryRole.USER -> ObsidianElevated
        EntryRole.ERROR, EntryRole.SHELL_ERR -> CoralErrorContainer.copy(alpha = 0.48f)
        EntryRole.SYSTEM -> ObsidianDeep
        else -> ObsidianCard
    }

    val segments = remember(entry.text) { parseMarkdownCodeBlocks(entry.text) }

    val cursorAlpha = if (entry.isStreaming && highMotion) {
        val t = rememberInfiniteTransition(label = "stream_cursor")
        val a by t.animateFloat(
            initialValue = 1f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
            label = "cursor_blink"
        )
        a
    } else 1f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (entry.role == EntryRole.USER) 0.45f else 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    if (entry.exitCode != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (entry.exitCode == 0) CyberEmeraldContainer else CoralErrorContainer
                        ) {
                            Text(
                                text = "EXIT ${entry.exitCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.exitCode == 0) CyberEmerald else CoralError,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (entry.text.isNotBlank() && !entry.isStreaming) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(entry.text))
                            onCopy("Copied output to clipboard")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_code),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (entry.injectedSkills.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.injectedSkills.forEach { title ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioGoldContainer
                        ) {
                            Text(
                                text = "@$title",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (entry.text.isEmpty() && entry.isStreaming) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "▌",
                        style = CodeTextStyle,
                        color = accentColor.copy(alpha = cursorAlpha)
                    )
                    Text(
                        text = "Waiting for stream…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    segments.forEach { segment ->
                        when (segment) {
                            is MessageSegment.Plain -> {
                                Text(
                                    text = if (entry.isStreaming && segment === segments.last()) {
                                        "${segment.text} ▌"
                                    } else segment.text,
                                    style = if (entry.role == EntryRole.SHELL_OUT || entry.role == EntryRole.SHELL_ERR) {
                                        CodeTextStyle
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                    color = if (entry.role == EntryRole.ERROR) CoralError
                                    else MaterialTheme.colorScheme.onBackground
                                )
                            }

                            is MessageSegment.CodeBlock -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianVoid,
                                    border = BorderStroke(1.dp, ObsidianBorderBright),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ObsidianElevated)
                                                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = segment.language.uppercase().ifBlank { "CODE" },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = CyberEmerald
                                            )
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(segment.code))
                                                    onCopy("Code block copied")
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentCopy,
                                                    contentDescription = stringResource(R.string.cd_copy_code),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = segment.code,
                                                style = CodeTextStyle,
                                                color = Color(0xFFD6F7EA)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (entry.role == EntryRole.ERROR && entry.title == "Endpoint Unreachable") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    TextButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = CyberEmerald
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Configure Endpoint", color = CyberEmerald)
                    }
                    TextButton(onClick = onSwitchToShell) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = StudioGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Switch to Shell", color = StudioGold)
                    }
                }
            }
        }
    }
}

private fun parseMarkdownCodeBlocks(raw: String): List<MessageSegment> {
    if (!raw.contains("```")) return listOf(MessageSegment.Plain(raw))
    val result = mutableListOf<MessageSegment>()
    val regex = Regex("```([a-zA-Z0-9_+\\-]*)\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val plain = raw.substring(cursor, match.range.first).trim()
            if (plain.isNotEmpty()) result.add(MessageSegment.Plain(plain))
        }
        result.add(
            MessageSegment.CodeBlock(
                language = match.groupValues[1],
                code = match.groupValues[2].trimEnd()
            )
        )
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MessageSegment.Plain(tail))
    }
    return result.ifEmpty { listOf(MessageSegment.Plain(raw)) }
}
