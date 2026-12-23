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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AgentPhase
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.StudioGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-layered reactive sonar pulse, counter-rotating telemetry arcs, orbital nodes,
 * and harmonic equalizer core reflecting live OpenCode agent/shell phase.
 */
@Composable
fun AgentPulseOrb(
    phase: AgentPhase,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val highMotion = LocalHighMotion.current
    val baseColor by animateColorAsState(
        targetValue = when (phase) {
            AgentPhase.IDLE -> CyberEmerald
            AgentPhase.THINKING -> StudioGold
            AgentPhase.STREAMING -> CyanStream
            AgentPhase.EXECUTING -> CyberEmerald
            AgentPhase.ERROR -> CoralError
        },
        label = "orb_color"
    )

    val isActive = phase == AgentPhase.THINKING ||
        phase == AgentPhase.STREAMING ||
        phase == AgentPhase.EXECUTING

    val infiniteTransition = rememberInfiniteTransition(label = "agent_pulse")

    val breath = if (highMotion) {
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isActive) 850 else 2600,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_breath"
        )
        animated
    } else {
        if (isActive) 0.7f else 0.35f
    }

    val spin = if (highMotion) {
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        phase == AgentPhase.STREAMING -> 1400
                        isActive -> 2000
                        else -> 9500
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_spin"
        )
        animated
    } else {
        42f
    }

    val sonar = if (highMotion && isActive) {
        val s by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_sonar"
        )
        s
    } else {
        0f
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Agent status indicator: ${phase.label}" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f

            // Expanding sonar ripple ring when thinking/streaming/executing
            if (isActive && highMotion) {
                val rippleR = maxRadius * (0.42f + sonar * 0.58f)
                drawCircle(
                    color = baseColor.copy(alpha = (1f - sonar) * 0.55f),
                    radius = rippleR,
                    center = center,
                    style = Stroke(width = 2f)
                )
            }

            // Ambient radial halo
            val haloRadius = maxRadius * (0.72f + breath * (if (isActive) 0.28f else 0.14f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        baseColor.copy(alpha = if (isActive) 0.45f else 0.24f),
                        baseColor.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )

            // Precision tick ring around perimeter
            val tickOuter = maxRadius * 0.88f
            val tickInner = maxRadius * 0.80f
            val ticks = 12
            for (i in 0 until ticks) {
                val deg = (i * (360f / ticks) - spin * 0.35f) * PI / 180.0
                val p1 = Offset(
                    center.x + (cos(deg) * tickInner).toFloat(),
                    center.y + (sin(deg) * tickInner).toFloat()
                )
                val p2 = Offset(
                    center.x + (cos(deg) * tickOuter).toFloat(),
                    center.y + (sin(deg) * tickOuter).toFloat()
                )
                drawLine(
                    color = if (i % 3 == 0) StudioGold.copy(alpha = 0.7f) else baseColor.copy(alpha = 0.35f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 3 == 0) 2.2f else 1.4f,
                    cap = StrokeCap.Round
                )
            }

            // Outer rotating primary telemetry arc
            val ringRadius = maxRadius * (0.60f + breath * (if (isActive) 0.08f else 0.03f))
            val arcDiameter = ringRadius * 2f
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            drawCircle(
                color = baseColor.copy(alpha = if (isActive) 0.35f else 0.22f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 1.4f)
            )
            drawArc(
                color = baseColor,
                startAngle = spin,
                sweepAngle = if (isActive) 120f else 82f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = if (isActive) 3.6f else 2.2f, cap = StrokeCap.Round)
            )
            drawArc(
                color = StudioGold.copy(alpha = if (isActive) 0.9f else 0.55f),
                startAngle = -spin * 1.4f + 160f,
                sweepAngle = if (isActive) 65f else 42f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = if (isActive) 2.6f else 1.8f, cap = StrokeCap.Round)
            )

            // Orbiting micro satellite dot
            val satRad = spin * PI / 180.0
            val satPos = Offset(
                center.x + (cos(satRad) * ringRadius).toFloat(),
                center.y + (sin(satRad) * ringRadius).toFloat()
            )
            drawCircle(color = Color.White, radius = if (isActive) 3.2f else 2.2f, center = satPos)

            // Inner glowing core + dynamic equalizer bars
            val coreRadius = maxRadius * (0.31f + breath * 0.05f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), baseColor),
                    center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.25f),
                    radius = coreRadius * 1.25f
                ),
                radius = coreRadius,
                center = center
            )

            val barCount = 5
            val barSpacing = coreRadius * 0.42f
            val startX = center.x - barSpacing * (barCount - 1) / 2f
            for (i in 0 until barCount) {
                val phaseOffset = (spin * (if (isActive) 2f else 1f) * PI / 180.0) + i * 0.85
                val amp = ((sin(phaseOffset).toFloat() + 1f) / 2f)
                val h = coreRadius * if (isActive) (0.38f + amp * 0.72f) else (0.28f + amp * 0.34f)
                val x = startX + i * barSpacing
                drawLine(
                    color = Color(0xFF03140E),
                    start = Offset(x, center.y - h / 2f),
                    end = Offset(x, center.y + h / 2f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
