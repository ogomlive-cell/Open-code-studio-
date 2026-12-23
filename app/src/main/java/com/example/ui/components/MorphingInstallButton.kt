package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InstallState
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.tactilePressScale

/**
 * Morphing Install CTA transitioning Download -> Animated Progress -> Checkmark Installed with subtle pulse.
 */
@Composable
fun MorphingInstallButton(
    state: InstallState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelIdle: String = "Install",
    testTag: String = "install_button"
) {
    val haptics = LocalHapticFeedback.current
    val highMotion = LocalHighMotion.current
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = when (state) {
            InstallState.IDLE -> CyberEmerald
            InstallState.DOWNLOADING -> CyberEmeraldContainer
            InstallState.INSTALLED -> CyberEmeraldContainer
            InstallState.FAILED -> Color(0xFF341017)
        },
        label = "install_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when (state) {
            InstallState.IDLE -> OnCyberEmerald
            InstallState.DOWNLOADING -> CyberEmerald
            InstallState.INSTALLED -> CyberEmerald
            InstallState.FAILED -> CoralError
        },
        label = "install_fg"
    )

    val borderColor by animateColorAsState(
        targetValue = when (state) {
            InstallState.IDLE -> CyberEmerald
            InstallState.DOWNLOADING -> CyberEmerald.copy(alpha = 0.6f)
            InstallState.INSTALLED -> CyberEmerald.copy(alpha = 0.5f)
            InstallState.FAILED -> CoralError.copy(alpha = 0.65f)
        },
        label = "install_border"
    )

    val installedPulse = if (highMotion && state == InstallState.INSTALLED) {
        val transition = rememberInfiniteTransition(label = "installed_pulse")
        val p by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.035f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "installed_scale"
        )
        p
    } else {
        1f
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = installedPulse
                scaleY = installedPulse
            }
            .tactilePressScale(interactionSource, enabled = state != InstallState.DOWNLOADING, targetScale = 0.92f)
            .shimmerSweep(
                enabled = state == InstallState.IDLE || state == InstallState.DOWNLOADING,
                color = Color.White,
                durationMs = if (state == InstallState.DOWNLOADING) 1_100 else 2_300,
                maxAlpha = 0.28f
            )
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = state != InstallState.DOWNLOADING,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.88f))
                },
                label = "morph_install_content"
            ) { current ->
                when (current) {
                    InstallState.IDLE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Install skill",
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = labelIdle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = contentColor
                            )
                        }
                    }

                    InstallState.DOWNLOADING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = contentColor
                            )
                            Text(
                                text = "Fetching",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor
                            )
                        }
                    }

                    InstallState.INSTALLED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Installed",
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = contentColor
                            )
                        }
                    }

                    InstallState.FAILED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Retry install",
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
