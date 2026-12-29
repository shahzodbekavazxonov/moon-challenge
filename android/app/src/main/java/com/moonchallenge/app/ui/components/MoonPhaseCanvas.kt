package com.moonchallenge.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.moonchallenge.app.R
import com.moonchallenge.app.ui.theme.MoonColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Photorealistic 3D HD Moon renderer:
 * - Edge-to-edge lunar disc crop (1.28x scale eliminates moon_hd.jpg black margin!)
 * - Realistic earthshine phase terminator (craters remain subtly visible on the night hemisphere)
 * - True 3D inclined Saturn-style glowing orbital rings (back arc behind Moon, front arc in front!)
 * - Continuous 60fps GPU rotation & orbiting starlight satellites
 */
@Composable
fun MoonPhaseCanvas(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "moonPhase"
    )

    val infinite = rememberInfiniteTransition(label = "moonAmbient")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloPulse"
    )
    val moonSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "moonSpin"
    )
    val satOrbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "satOrbit"
    )

    val cMain = MoonColors.GoldHighlight
    val cSec = MoonColors.BronzeGold
    val cLight = MoonColors.GoldLight
    val isLight = MoonColors.IsLight
    // Realistic lunar earthshine: keeps HD craters faintly visible even on day 1/30!
    val shadowColor = if (isLight) Color(0x7A1E293B) else Color(0x96040812)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Layer 1 (BACK): Atmospheric glow + Back half of 3D inclined orbital rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.36f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cMain.copy(alpha = if (isLight) 0.24f else 0.38f),
                        cSec.copy(alpha = if (isLight) 0.10f else 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.48f
                ),
                radius = radius * 1.48f,
                center = center
            )

            // Back half (180°..360°) of inclined 3D orbital rings passing BEHIND the Moon
            val rx1 = size.minDimension * 0.49f
            val ry1 = size.minDimension * 0.155f
            val rx2 = size.minDimension * 0.44f
            val ry2 = size.minDimension * 0.125f
            rotate(degrees = -20f, pivot = center) {
                drawArc(
                    color = cMain.copy(alpha = 0.32f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx1, center.y - ry1),
                    size = Size(rx1 * 2f, ry1 * 2f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = cLight.copy(alpha = 0.22f),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx2, center.y - ry2),
                    size = Size(rx2 * 2f, ry2 * 2f),
                    style = Stroke(width = 1.3f, cap = StrokeCap.Round)
                )
            }
        }

        // Layer 2 (MIDDLE): Edge-to-edge Photorealistic HD Moon (1.28f scale removes black border!)
        Box(
            modifier = Modifier
                .fillMaxSize(0.70f)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.moon_hd),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = moonSpin
                        scaleX = 1.28f
                        scaleY = 1.28f
                    }
            )

            // Dynamic waxing phase shadow + soft celestial rim light
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                val moonClip = Path().apply {
                    addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
                }

                clipPath(moonClip) {
                    // Cool celestial tint wash so the Moon harmonizes with Sapphire / Aurora / Emerald
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, cMain.copy(alpha = 0.14f)),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    if (animatedProgress < 0.99f) {
                        val shadowScale = cos(animatedProgress * Math.PI).toFloat()
                        val shadowPath = Path().apply {
                            addArc(
                                oval = Rect(
                                    center.x - radius,
                                    center.y - radius,
                                    center.x + radius,
                                    center.y + radius
                                ),
                                startAngleDegrees = 90f,
                                sweepAngleDegrees = 180f
                            )
                            val curveWidth = radius * shadowScale
                            cubicTo(
                                center.x + curveWidth * 0.95f, center.y - radius * 0.55f,
                                center.x + curveWidth * 0.95f, center.y + radius * 0.55f,
                                center.x, center.y + radius
                            )
                            close()
                        }
                        drawPath(path = shadowPath, color = shadowColor)
                    }
                }

                // Crisp luminous atmospheric rim around lunar edge
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(cMain.copy(alpha = 0.45f), cLight.copy(alpha = 0.75f))
                    ),
                    radius = radius - 1f,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // Layer 3 (FRONT): Front half (0°..180°) of 3D inclined orbital rings + orbiting starlight dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val rx1 = size.minDimension * 0.49f
            val ry1 = size.minDimension * 0.155f
            val rx2 = size.minDimension * 0.44f
            val ry2 = size.minDimension * 0.125f

            rotate(degrees = -20f, pivot = center) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            cMain.copy(alpha = 0.25f),
                            cLight.copy(alpha = 0.92f),
                            cMain.copy(alpha = 0.85f),
                            cSec.copy(alpha = 0.30f)
                        ),
                        startX = center.x - rx1,
                        endX = center.x + rx1
                    ),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx1, center.y - ry1),
                    size = Size(rx1 * 2f, ry1 * 2f),
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = cMain.copy(alpha = 0.45f),
                    startAngle = 8f,
                    sweepAngle = 164f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx2, center.y - ry2),
                    size = Size(rx2 * 2f, ry2 * 2f),
                    style = Stroke(width = 1.5f, cap = StrokeCap.Round)
                )

                // Orbiting starlight satellites when on the front side (0..180) or tips
                listOf(satOrbit, (satOrbit + 195f) % 360f).forEach { deg ->
                    val inFront = deg in 0f..185f || deg >= 350f
                    if (inFront) {
                        val rad = Math.toRadians(deg.toDouble())
                        val sx = center.x + (rx1 * cos(rad)).toFloat()
                        val sy = center.y + (ry1 * sin(rad)).toFloat()
                        drawCircle(color = cMain.copy(alpha = 0.45f), radius = 10f, center = Offset(sx, sy))
                        drawCircle(color = Color.White, radius = 3.8f, center = Offset(sx, sy))
                    }
                }
            }
        }
    }
}
