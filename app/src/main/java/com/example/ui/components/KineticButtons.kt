package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.tactilePressScale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Diagonal luminous shimmer sweep gliding smoothly across buttons, chips, and spotlight surfaces.
 */
fun Modifier.shimmerSweep(
    enabled: Boolean = true,
    color: Color = Color.White,
    durationMs: Int = 2_400,
    maxAlpha: Float = 0.22f
): Modifier = composed {
    val highMotion = LocalHighMotion.current
    if (!highMotion || !enabled) return@composed this

    val transition = rememberInfiniteTransition(label = "shimmer_sweep")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val bandW = w * 0.42f
        val startX = progress * w - bandW / 2f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    color.copy(alpha = maxAlpha),
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + bandW, h)
            ),
            size = Size(w, h)
        )
    }
}

/**
 * Subtle breathing float/pulse scale for hero CTAs and live status elements.
 */
fun Modifier.ambientBreathingScale(
    active: Boolean = true,
    peakScale: Float = 1.035f,
    durationMs: Int = 1_500
): Modifier = composed {
    val highMotion = LocalHighMotion.current
    if (!highMotion || !active) return@composed this
    val transition = rememberInfiniteTransition(label = "ambient_breath")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = peakScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Signature hyper-animated Autopilot Automation button placed directly beneath the console input box.
 * Clicking activates Autopilot immediately (no confirmation questions), speaks "Activating autopilot.",
 * narrates every file & command executed, and auto-disables when complete.
 */
@Composable
fun AutopilotActionButton(
    isAutopilotActive: Boolean,
    isRunningTask: Boolean,
    isSpeaking: Boolean,
    spokenCaption: String?,
    onToggleAutopilot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highMotion = LocalHighMotion.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val bgBrush = when {
        isAutopilotActive && isRunningTask -> Brush.horizontalGradient(
            listOf(Color(0xFF00C4FF), CyberEmerald, StudioGold)
        )
        isAutopilotActive -> Brush.horizontalGradient(
            listOf(CyberEmerald, Color(0xFF00D4B4))
        )
        else -> Brush.horizontalGradient(
            listOf(Color(0xFF10242D), Color(0xFF13221F))
        )
    }

    val fgColor by animateColorAsState(
        targetValue = if (isAutopilotActive) OnCyberEmerald else CyberEmerald,
        label = "autopilot_fg"
    )

    val iconSpin = if (highMotion && isAutopilotActive) {
        val transition = rememberInfiniteTransition(label = "autopilot_spin")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isRunningTask) 1_100 else 3_200,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "autopilot_icon_deg"
        )
        deg
    } else 0f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .tactilePressScale(interactionSource, targetScale = 0.96f)
                .clip(RoundedCornerShape(18.dp))
                .background(bgBrush)
                .animatedCyberBorder(
                    active = true,
                    cornerRadius = 18.dp,
                    strokeWidth = if (isAutopilotActive) 2.dp else 1.2.dp
                )
                .shimmerSweep(
                    enabled = true,
                    color = if (isAutopilotActive) Color.White else CyberEmerald,
                    durationMs = if (isRunningTask) 1_400 else 2_800,
                    maxAlpha = if (isAutopilotActive) 0.30f else 0.14f
                )
                .testTag("autopilot_automation_button")
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleAutopilot()
                    }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAutopilotActive) ObsidianVoid.copy(alpha = 0.22f)
                                else CyberEmeraldContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isAutopilotActive && isRunningTask -> Icons.Rounded.AutoMode
                                isAutopilotActive -> Icons.Rounded.GraphicEq
                                else -> Icons.Rounded.RocketLaunch
                            },
                            contentDescription = "Automation autopilot",
                            tint = if (isAutopilotActive) ObsidianVoid else CyberEmerald,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    rotationZ = if (isAutopilotActive && isRunningTask) iconSpin else 0f
                                }
                        )
                    }

                    AnimatedContent(
                        targetState = Triple(isAutopilotActive, isRunningTask, isSpeaking),
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
                        },
                        label = "autopilot_text_morph"
                    ) { (active, running, speaking) ->
                        Column {
                            Text(
                                text = when {
                                    active && running -> "AUTOPILOT RUNNING • NARRATING"
                                    active && speaking -> "AUTOPILOT ARMED • SPEAKING"
                                    active -> "AUTOPILOT ACTIVE"
                                    else -> "AUTOMATION • AUTOPILOT"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    active && running -> "Executing & speaking every file/action…"
                                    active -> "Ready — sends & narrates zero-question runs"
                                    else -> "Tap to activate voice-guided autopilot"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ObsidianVoid.copy(alpha = 0.80f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isAutopilotActive) ObsidianVoid.copy(alpha = 0.86f) else CyberEmeraldContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isAutopilotActive) {
                            Icon(
                                imageVector = Icons.Rounded.StopCircle,
                                contentDescription = "Stop autopilot",
                                tint = CyberEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ON",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberEmerald
                            )
                        } else {
                            MiniVoiceBars(active = isSpeaking, color = CyberEmerald, barCount = 3)
                            Text(
                                text = "RUN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberEmerald
                            )
                        }
                    }
                }
            }
        }

        // Live animated spoken-caption ticker whenever OpenCode is speaking
        androidx.compose.animation.AnimatedVisibility(
            visible = !spokenCaption.isNullOrBlank(),
            enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(220))
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard.copy(alpha = 0.94f),
                modifier = Modifier
                    .fillMaxWidth()
                    .animatedCyberBorder(active = true, cornerRadius = 12.dp, strokeWidth = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVoiceBars(
                        active = isSpeaking,
                        color = if (isAutopilotActive) CyanStream else StudioGold,
                        barCount = 5
                    )
                    Text(
                        text = spokenCaption.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAutopilotActive) CyanStream else StudioGold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Compact animated equalizer bars for live TTS feedback inside chips, buttons, and top bar.
 */
@Composable
fun MiniVoiceBars(
    active: Boolean,
    color: Color,
    barCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val highMotion = LocalHighMotion.current
    val phase = if (highMotion && active) {
        val transition = rememberInfiniteTransition(label = "mini_voice_bars")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "voice_bar_phase"
        )
        p
    } else 0.8f

    Canvas(
        modifier = modifier.size(width = (barCount * 4 + 2).dp, height = 14.dp)
    ) {
        val step = size.width / barCount
        val midY = size.height / 2f
        for (i in 0 until barCount) {
            val amp = if (active) {
                ((sin(phase + i * 1.15f) + 1f) / 2f)
            } else 0.25f
            val h = size.height * (0.28f + amp * 0.68f)
            val x = i * step + step / 2f
            drawLine(
                color = color,
                start = Offset(x, midY - h / 2f),
                end = Offset(x, midY + h / 2f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Animated Voice Narration toggle pill for the Top Bar.
 */
@Composable
fun VoiceTogglePill(
    enabled: Boolean,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (enabled) StudioGoldContainer else ObsidianCard,
        label = "voice_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (enabled) StudioGold else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "voice_fg"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .heightIn(min = 48.dp)
            .tactilePressScale(interactionSource, targetScale = 0.93f)
            .clip(RoundedCornerShape(14.dp))
            .animatedCyberBorder(
                active = isSpeaking || enabled,
                cornerRadius = 14.dp,
                strokeWidth = if (isSpeaking) 1.5.dp else 1.dp
            )
            .shimmerSweep(
                enabled = isSpeaking,
                color = StudioGold,
                durationMs = 1_500,
                maxAlpha = 0.28f
            )
            .testTag("voice_narration_toggle")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedContent(
                targetState = Pair(enabled, isSpeaking),
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f)) togetherWith
                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.7f))
                },
                label = "voice_icon_morph"
            ) { (on, talking) ->
                when {
                    talking -> MiniVoiceBars(active = true, color = StudioGold, barCount = 3)
                    on -> Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Voice narration on",
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Voice narration off",
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
