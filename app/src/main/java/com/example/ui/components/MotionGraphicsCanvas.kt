package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AgentPhase
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.StudioGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CyberParticle(
    val xFraction: Float,
    val baseY: Float,
    val speed: Float,
    val radius: Float,
    val isGold: Boolean,
    val phase: Float
)

/**
 * Full-screen kinetic obsidian backdrop featuring:
 * - Counter-drifting micro-grid layers
 * - Breathing hexagonal radar ring watermark
 * - Dual aurora energy orbs shifting into Cyan/Emerald Overdrive in Autopilot mode
 * - Diagonal luminous scan beam + shooting data streaks
 * - Constellation-linked floating particle nodes
 */
@Composable
fun CyberAmbientBackdrop(
    phase: AgentPhase,
    isAutopilotActive: Boolean = false,
    isSpeaking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val highMotion = LocalHighMotion.current
    val particles = remember {
        listOf(
            CyberParticle(0.08f, 0.22f, 0.80f, 3.0f, false, 0.0f),
            CyberParticle(0.22f, 0.78f, 1.10f, 2.3f, true, 1.3f),
            CyberParticle(0.39f, 0.45f, 0.65f, 2.5f, false, 2.4f),
            CyberParticle(0.54f, 0.85f, 1.25f, 3.2f, false, 3.7f),
            CyberParticle(0.71f, 0.30f, 0.90f, 2.4f, true, 4.5f),
            CyberParticle(0.84f, 0.64f, 1.00f, 3.6f, false, 5.1f),
            CyberParticle(0.92f, 0.16f, 0.70f, 2.1f, true, 0.9f),
            CyberParticle(0.29f, 0.12f, 0.95f, 2.2f, false, 2.9f),
            CyberParticle(0.63f, 0.56f, 0.75f, 2.6f, true, 4.1f),
            CyberParticle(0.15f, 0.52f, 1.15f, 2.0f, false, 5.6f)
        )
    }

    val accentColor by animateColorAsState(
        targetValue = when {
            isAutopilotActive && isSpeaking -> CyanStream
            isAutopilotActive -> Color(0xFF00F0C2)
            phase == AgentPhase.IDLE -> CyberEmerald
            phase == AgentPhase.THINKING -> StudioGold
            phase == AgentPhase.STREAMING -> CyanStream
            phase == AgentPhase.EXECUTING -> CyberEmerald
            phase == AgentPhase.ERROR -> CoralError
            else -> CyberEmerald
        },
        label = "backdrop_accent"
    )

    val driftProgress: Float
    val scanProgress: Float
    val streakProgress: Float
    if (highMotion) {
        val transition = rememberInfiniteTransition(label = "cyber_backdrop")
        val drift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isAutopilotActive) 8_000 else 12_000,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_drift"
        )
        val scan by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isAutopilotActive) 3_600 else 6_200,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "scan_beam"
        )
        val streak by transition.animateFloat(
            initialValue = -0.2f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "data_streak"
        )
        driftProgress = drift
        scanProgress = scan
        streakProgress = streak
    } else {
        driftProgress = 0.25f
        scanProgress = -1f
        streakProgress = -1f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angle = driftProgress * 2f * PI.toFloat()
        val overdriveBoost = if (isAutopilotActive) 1.45f else 1.0f

        // Drifting top-right primary aurora glow
        val orb1 = Offset(
            x = w * (0.82f + 0.10f * cos(angle)),
            y = h * (0.14f + 0.08f * sin(angle))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = (0.14f * overdriveBoost).coerceAtMost(0.28f)), Color.Transparent),
                center = orb1,
                radius = size.minDimension * 0.96f
            ),
            center = orb1,
            radius = size.minDimension * 0.96f
        )

        // Drifting bottom-left secondary gold aurora glow
        val orb2 = Offset(
            x = w * (0.16f + 0.08f * sin(angle)),
            y = h * (0.80f + 0.08f * cos(angle * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StudioGold.copy(alpha = 0.09f), Color.Transparent),
                center = orb2,
                radius = size.minDimension * 0.82f
            ),
            center = orb2,
            radius = size.minDimension * 0.82f
        )

        // Subtle stationary hexagonal radar ring watermark with breathing glow
        val hexCenter = Offset(w * 0.5f, h * 0.44f)
        val hexRadius = size.minDimension * (if (isSpeaking) 0.43f else 0.39f)
        val hexPath = Path()
        for (i in 0..5) {
            val theta = (i * 60f - 30f) * PI / 180.0
            val p = Offset(
                hexCenter.x + (cos(theta) * hexRadius).toFloat(),
                hexCenter.y + (sin(theta) * hexRadius).toFloat()
            )
            if (i == 0) hexPath.moveTo(p.x, p.y) else hexPath.lineTo(p.x, p.y)
        }
        hexPath.close()
        drawPath(
            path = hexPath,
            color = accentColor.copy(alpha = if (isAutopilotActive) 0.10f else 0.04f),
            style = Stroke(width = 1.5f)
        )

        // Counter-drifting subtle micro-grid
        val gridStep = 44.dp.toPx()
        val offsetShift = if (highMotion) (driftProgress * gridStep) else 0f
        var gx = -gridStep + (offsetShift % gridStep)
        while (gx < w + gridStep) {
            drawLine(
                color = accentColor.copy(alpha = if (isAutopilotActive) 0.055f else 0.032f),
                start = Offset(gx, 0f),
                end = Offset(gx, h),
                strokeWidth = 1f
            )
            gx += gridStep
        }
        var gy = -gridStep + (offsetShift % gridStep)
        while (gy < h + gridStep) {
            drawLine(
                color = accentColor.copy(alpha = if (isAutopilotActive) 0.055f else 0.032f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1f
            )
            gy += gridStep
        }

        // Luminous horizontal shooting data streaks
        if (highMotion && streakProgress > -0.15f && streakProgress < 1.3f) {
            val streakY1 = h * 0.27f
            val sx1 = w * streakProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, accentColor.copy(alpha = 0.28f), Color.Transparent),
                    startX = sx1 - 120.dp.toPx(),
                    endX = sx1 + 20.dp.toPx()
                ),
                start = Offset(sx1 - 120.dp.toPx(), streakY1),
                end = Offset(sx1 + 20.dp.toPx(), streakY1),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            val streakY2 = h * 0.69f
            val sx2 = w * (1f - streakProgress)
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, StudioGold.copy(alpha = 0.22f), Color.Transparent),
                    startX = sx2 - 20.dp.toPx(),
                    endX = sx2 + 110.dp.toPx()
                ),
                start = Offset(sx2 - 20.dp.toPx(), streakY2),
                end = Offset(sx2 + 110.dp.toPx(), streakY2),
                strokeWidth = 1.8f,
                cap = StrokeCap.Round
            )
        }

        // Diagonal luminous scan beam in 120Hz mode
        if (highMotion && scanProgress > -0.3f && scanProgress < 1.3f) {
            val beamY = h * scanProgress
            val beamHeight = h * 0.22f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = if (isAutopilotActive) 0.085f else 0.048f),
                        Color.Transparent
                    ),
                    startY = beamY - beamHeight / 2f,
                    endY = beamY + beamHeight / 2f
                ),
                topLeft = Offset(0f, beamY - beamHeight / 2f),
                size = Size(w, beamHeight)
            )
        }

        // Rising floating telemetry micro-nodes + constellation tether lines
        val positions = particles.map { p ->
            val yNorm = ((p.baseY - driftProgress * p.speed) % 1f + 1f) % 1f
            val xWobble = sin((angle + p.phase).toDouble()).toFloat() * 16.dp.toPx()
            val pos = Offset(w * p.xFraction + xWobble, h * yNorm)
            val color = if (p.isGold) StudioGold else accentColor
            val alpha = (0.30f + 0.30f * ((sin((angle * 2f + p.phase).toDouble()).toFloat() + 1f) / 2f)) *
                (if (isAutopilotActive) 1.2f else 1f)
            Triple(pos, color.copy(alpha = alpha.coerceAtMost(0.85f)), p.radius.dp.toPx())
        }

        val maxDist = 195.dp.toPx()
        for (i in positions.indices) {
            for (j in i + 1 until positions.size) {
                val a = positions[i].first
                val b = positions[j].first
                val dist = (a - b).getDistance()
                if (dist < maxDist) {
                    val lineAlpha = (1f - dist / maxDist) * (if (isAutopilotActive) 0.16f else 0.095f)
                    drawLine(
                        color = accentColor.copy(alpha = lineAlpha),
                        start = a,
                        end = b,
                        strokeWidth = 1f
                    )
                }
            }
        }

        positions.forEach { (pos, color, radius) ->
            drawCircle(color = color.copy(alpha = color.alpha * 0.38f), radius = radius * 3.0f, center = pos)
            drawCircle(color = color, radius = radius, center = pos)
        }
    }
}

/**
 * Clean static hairline border (no animated border highlight / rotation).
 */
@Composable
fun Modifier.animatedCyberBorder(
    active: Boolean = true,
    cornerRadius: Dp = 20.dp,
    strokeWidth: Dp = 1.dp
): Modifier {
    val borderColor = if (active) {
        ObsidianBorder.copy(alpha = 0.95f)
    } else {
        ObsidianBorder.copy(alpha = 0.55f)
    }
    return this.drawWithContent {
        drawContent()
        val r = cornerRadius.toPx()
        val sw = strokeWidth.toPx().coerceAtMost(1.2.dp.toPx())
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(sw / 2f, sw / 2f),
            size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = sw)
        )
    }
}

/**
 * Live harmonic equalizer / waveform telemetry strip reacting dynamically to AgentPhase & TTS speech.
 */
@Composable
fun SignalWaveformStrip(
    phase: AgentPhase,
    isSpeaking: Boolean = false,
    modifier: Modifier = Modifier,
    barCount: Int = 28
) {
    val highMotion = LocalHighMotion.current
    val isActive = isSpeaking ||
        phase == AgentPhase.THINKING ||
        phase == AgentPhase.STREAMING ||
        phase == AgentPhase.EXECUTING

    val barColor by animateColorAsState(
        targetValue = when {
            isSpeaking -> CyanStream
            phase == AgentPhase.IDLE -> CyberEmerald.copy(alpha = 0.58f)
            phase == AgentPhase.THINKING -> StudioGold
            phase == AgentPhase.STREAMING -> CyanStream
            phase == AgentPhase.EXECUTING -> CyberEmerald
            phase == AgentPhase.ERROR -> CoralError
            else -> CyberEmerald
        },
        label = "waveform_color"
    )

    val phaseShift = if (highMotion) {
        val t = rememberInfiniteTransition(label = "signal_wave")
        val p by t.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isSpeaking -> 580
                        phase == AgentPhase.STREAMING -> 750
                        isActive -> 1_100
                        else -> 3_400
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_shift"
        )
        p
    } else {
        0.6f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
    ) {
        val totalW = size.width
        val h = size.height
        val midY = h / 2f
        val step = totalW / barCount
        val barWidth = (step * 0.44f).coerceAtLeast(2.5f)

        val tracePath = Path()
        for (i in 0 until barCount) {
            val x = i * step + step / 2f
            val env = sin((i.toFloat() / (barCount - 1)) * PI).toFloat()
            val wave1 = sin(phaseShift + i * 0.52f)
            val wave2 = cos(phaseShift * 1.6f - i * 0.34f)
            val normalized = ((wave1 * 0.6f + wave2 * 0.4f) + 1f) / 2f
            val minAmp = if (isActive) 0.18f else 0.11f
            val maxAmp = if (isActive) 0.94f else 0.40f
            val barH = h * (minAmp + (maxAmp - minAmp) * normalized * (0.35f + 0.65f * env))

            drawLine(
                color = barColor.copy(alpha = (0.38f + 0.62f * env).coerceIn(0f, 1f)),
                start = Offset(x, midY - barH / 2f),
                end = Offset(x, midY + barH / 2f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )

            val traceY = midY + sin(phaseShift * 1.25f + i * 0.38f) * h * (if (isActive) 0.30f else 0.12f) * env
            if (i == 0) tracePath.moveTo(x, traceY) else tracePath.lineTo(x, traceY)
        }

        drawPath(
            path = tracePath,
            color = StudioGold.copy(alpha = if (isActive) 0.72f else 0.26f),
            style = Stroke(width = 1.7f, cap = StrokeCap.Round)
        )
    }
}
