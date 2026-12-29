package com.moonchallenge.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.moonchallenge.app.ui.theme.MoonColors

/**
 * Dynamic Orbital Space Backdrop: renders nebula glow, sweeping orbital trajectory curves,
 * and crisp starlight field (faithfully matching the Cosmic Sapphire & dark/light showcases).
 */
private val STAR_COORDS = listOf(
    Triple(0.12f, 0.09f, 2.2f),
    Triple(0.86f, 0.07f, 2.8f),
    Triple(0.68f, 0.14f, 1.7f),
    Triple(0.24f, 0.21f, 1.5f),
    Triple(0.92f, 0.27f, 2.4f),
    Triple(0.07f, 0.36f, 2.0f),
    Triple(0.81f, 0.44f, 1.8f),
    Triple(0.16f, 0.54f, 2.5f),
    Triple(0.91f, 0.62f, 1.9f),
    Triple(0.09f, 0.74f, 2.1f),
    Triple(0.76f, 0.81f, 2.6f),
    Triple(0.34f, 0.88f, 1.6f),
)

@Composable
fun MoonCosmicBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val aurora1 = MoonColors.AuroraPrimary
    val aurora2 = MoonColors.AuroraSecondary
    val accent = MoonColors.GoldHighlight
    val lightDot = MoonColors.GoldLight
    val isLight = MoonColors.IsLight

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MoonColors.CosmicTop,
                        MoonColors.Obsidian,
                        MoonColors.BackgroundDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right & center-left atmospheric nebula light
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        aurora1,
                        aurora1.copy(alpha = aurora1.alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.92f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.12f),
                radius = size.width * 0.92f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        aurora2,
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.68f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.68f),
                radius = size.width * 0.75f
            )

            // Sweeping diagonal celestial orbital trajectory arcs
            rotate(degrees = -28f, pivot = Offset(size.width * 0.5f, size.height * 0.34f)) {
                drawOval(
                    color = accent.copy(alpha = if (isLight) 0.08f else 0.11f),
                    topLeft = Offset(-size.width * 0.35f, size.height * 0.16f),
                    size = Size(size.width * 1.7f, size.height * 0.34f),
                    style = Stroke(width = 1.4f)
                )
                drawOval(
                    color = accent.copy(alpha = if (isLight) 0.05f else 0.07f),
                    topLeft = Offset(-size.width * 0.22f, size.height * 0.21f),
                    size = Size(size.width * 1.44f, size.height * 0.24f),
                    style = Stroke(width = 1.0f)
                )
            }

            // Starlight particles on dark space themes
            if (!isLight) {
                STAR_COORDS.forEachIndexed { idx, (fx, fy, r) ->
                    val pos = Offset(size.width * fx, size.height * fy)
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = r * 2.4f,
                        center = pos
                    )
                    drawCircle(
                        color = if (idx % 2 == 0) Color.White.copy(alpha = 0.75f)
                        else lightDot.copy(alpha = 0.80f),
                        radius = r,
                        center = pos
                    )
                }
            }
        }
        content()
    }
}
