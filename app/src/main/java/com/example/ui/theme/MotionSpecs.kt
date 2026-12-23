package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Provides runtime control for the 120Hz High-Motion vs Battery Saver toggle.
 */
val LocalHighMotion = staticCompositionLocalOf { true }

/**
 * Centralized physics-based motion tokens for OpenCode Pocket Studio.
 */
object MotionSpecs {
    const val STAGGER_DELAY_MS = 50L
    const val PRESS_SCALE = 0.96f

    fun <T> studioSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun dpSpring() = spring<Dp>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun floatSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun intOffsetSpring() = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun saverTween(durationMs: Int = 140) = tween<Float>(
        durationMillis = durationMs,
        easing = FastOutSlowInEasing
    )
}

/**
 * Tactile 0.96f scale-down press micro-interaction bound to an existing InteractionSource.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    targetScale: Float = MotionSpecs.PRESS_SCALE
): Modifier = composed {
    val highMotion = LocalHighMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) targetScale else 1f,
        animationSpec = if (highMotion) {
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        } else {
            MotionSpecs.saverTween(90)
        },
        label = "tactile_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smooth vertical slide + fade-in staggered entry effect (50ms per visible card).
 */
fun Modifier.staggeredReveal(
    index: Int,
    key: Any? = index
): Modifier = composed {
    val highMotion = LocalHighMotion.current
    val progress = remember(key) { Animatable(if (highMotion) 0f else 1f) }
    LaunchedEffect(key, highMotion) {
        if (!highMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            delay((index.coerceAtMost(10)) * MotionSpecs.STAGGER_DELAY_MS)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 24.dp.toPx()
    }
}
