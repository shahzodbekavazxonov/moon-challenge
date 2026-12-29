package com.moonchallenge.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.moonchallenge.app.ui.theme.MoonColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * 60/120fps GPU-only spring press-bounce modifier (reads scale inside graphicsLayer,
 * causing zero layout/composition overhead).
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.94f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounceScale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * 60fps GPU-rendered counter-rotating orbital gyroscope rings (zero recomposition per frame).
 */
@Composable
fun LiveGyroscopeRings(
    modifier: Modifier = Modifier,
    speedMultiplier: Float = 1f,
    accentColor: Color = MoonColors.GoldHighlight,
) {
    val lightAccent = MoonColors.GoldLight
    val infinite = rememberInfiniteTransition(label = "gyro")
    val cwAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (18000 / speedMultiplier).toInt().coerceAtLeast(3000), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cw"
    )
    val ccwAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (26000 / speedMultiplier).toInt().coerceAtLeast(4000), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ccw"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f

        // Breathing core aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                center = c,
                radius = maxR * pulse
            ),
            radius = maxR * pulse,
            center = c
        )

        // Outer clockwise dashed orbital ring
        withTransform({ rotate(degrees = cwAngle, pivot = c) }) {
            drawCircle(
                color = accentColor.copy(alpha = 0.35f),
                radius = maxR * 0.94f,
                center = c,
                style = Stroke(
                    width = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                )
            )
            // Glowing satellite orb on outer ring
            val satPos = Offset(c.x, c.y - maxR * 0.94f)
            drawCircle(color = accentColor.copy(alpha = 0.35f), radius = 11f, center = satPos)
            drawCircle(color = lightAccent, radius = 4.5f, center = satPos)
        }

        // Inner counter-clockwise sweeping arc ring
        withTransform({ rotate(degrees = ccwAngle, pivot = c) }) {
            val rIn = maxR * 0.78f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.65f),
                        lightAccent,
                        Color.Transparent
                    ),
                    center = c
                ),
                startAngle = 0f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(c.x - rIn, c.y - rIn),
                size = Size(rIn * 2f, rIn * 2f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * 60fps emerald spark burst overlay triggered when `triggerKey > 0` increments.
 */
@Composable
fun EmeraldSparkBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700)
            )
        }
    }

    if (progress.value < 0.99f) {
        val sparkMain = MoonColors.GoldHighlight
        val sparkLight = MoonColors.GoldLight
        Canvas(modifier = modifier) {
            val p = progress.value
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxDist = size.minDimension * 0.48f
            val alpha = (1f - p).coerceIn(0f, 1f)

            for (i in 0 until 14) {
                val angle = Math.toRadians(i * (360.0 / 14.0) + p * 25.0)
                val dist = maxDist * (0.25f + p * 0.75f)
                val pos = Offset(
                    c.x + (dist * cos(angle)).toFloat(),
                    c.y + (dist * sin(angle)).toFloat()
                )
                drawCircle(
                    color = sparkMain.copy(alpha = alpha),
                    radius = (1f - p * 0.6f) * 8f,
                    center = pos
                )
            }
            drawCircle(
                color = sparkLight.copy(alpha = alpha * 0.5f),
                radius = maxDist * p,
                center = c,
                style = Stroke(width = 3f)
            )
        }
    }
}
