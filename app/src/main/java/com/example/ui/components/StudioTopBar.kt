package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.tactilePressScale

@Composable
fun StudioTopBar(
    highMotionEnabled: Boolean,
    voiceEnabled: Boolean,
    isSpeaking: Boolean,
    activeSkillCount: Int,
    onToggleHighMotion: () -> Unit,
    onToggleVoice: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val motionSource = remember { MutableInteractionSource() }
    var gearTarget by remember { mutableFloatStateOf(0f) }
    val gearRotation by animateFloatAsState(
        targetValue = gearTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "settings_gear_spin"
    )
    val motionBg by animateColorAsState(
        targetValue = if (highMotionEnabled) CyberEmeraldContainer else StudioGoldContainer,
        label = "motion_pill_bg"
    )
    val motionFg by animateColorAsState(
        targetValue = if (highMotionEnabled) CyberEmerald else StudioGold,
        label = "motion_pill_fg"
    )

    Surface(
        color = ObsidianDeep.copy(alpha = 0.90f),
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .animatedCyberBorder(active = highMotionEnabled, cornerRadius = 12.dp, strokeWidth = 1.4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_opencode_logo_1797985748696),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "OpenCode",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CyberEmeraldContainer,
                                modifier = Modifier.shimmerSweep(
                                    enabled = activeSkillCount > 0,
                                    color = CyberEmerald,
                                    durationMs = 2_800,
                                    maxAlpha = 0.28f
                                )
                            ) {
                                Text(
                                    text = "$activeSkillCount ON",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = CyberEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isSpeaking) "Speaking live…" else stringResource(R.string.studio_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSpeaking) StudioGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Animated Voice Narration Pill
                    VoiceTogglePill(
                        enabled = voiceEnabled,
                        isSpeaking = isSpeaking,
                        onClick = onToggleVoice
                    )

                    // 120Hz High-Motion / Battery Saver Toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = motionBg,
                        border = BorderStroke(1.dp, motionFg.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale(motionSource)
                            .clip(RoundedCornerShape(14.dp))
                            .shimmerSweep(
                                enabled = highMotionEnabled,
                                color = CyberEmerald,
                                durationMs = 2_600,
                                maxAlpha = 0.24f
                            )
                            .testTag("motion_mode_toggle")
                            .clickable(
                                interactionSource = motionSource,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleHighMotion()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (highMotionEnabled) Icons.Outlined.Bolt else Icons.Outlined.Eco,
                                contentDescription = stringResource(R.string.cd_motion_toggle),
                                tint = motionFg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (highMotionEnabled) stringResource(R.string.motion_high)
                                else stringResource(R.string.motion_saver),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = motionFg
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            gearTarget += 90f
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianCard)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = gearRotation }
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 1.dp)
                    .background(ObsidianBorder)
            )
        }
    }
}
