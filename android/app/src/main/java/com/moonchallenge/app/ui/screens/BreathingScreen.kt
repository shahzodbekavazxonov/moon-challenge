package com.moonchallenge.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.ui.theme.MoonColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private enum class BreatheProgram(
    val id: Int,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
) {
    CALM(0, 4, 4, 4),
    SLEEP(1, 4, 7, 8),
    STRESS(2, 3, 2, 6);

    fun title(lang: String): String = when (this) {
        CALM -> if (lang.startsWith("ru")) "Спокойствие" else if (lang.startsWith("en")) "Calm down" else "Tinchlanish"
        SLEEP -> if (lang.startsWith("ru")) "Подготовка ко сну" else if (lang.startsWith("en")) "Sleep prep" else "Uyquga tayyorgarlik"
        STRESS -> if (lang.startsWith("ru")) "Снять стресс" else if (lang.startsWith("en")) "Stress relief" else "Stressni kamaytirish"
    }

    fun subtitle(lang: String): String = when (this) {
        CALM -> if (lang.startsWith("ru")) "Перед важной встречей" else if (lang.startsWith("en")) "Before an important talk" else "Muhim suhbat yoki chiqishdan oldin"
        SLEEP -> if (lang.startsWith("ru")) "Перед сном" else if (lang.startsWith("en")) "Before going to bed" else "Uxlashdan oldin"
        STRESS -> if (lang.startsWith("ru")) "Когда тревожно на душе" else if (lang.startsWith("en")) "When feeling overwhelmed" else "Ichingiz siqilganda"
    }

    fun methodLabel(lang: String): String = when (this) {
        CALM -> if (lang.startsWith("ru")) "Квадратный метод" else if (lang.startsWith("en")) "Box method" else "Kvadrat usuli"
        SLEEP -> if (lang.startsWith("ru")) "Метод 4-7-8" else if (lang.startsWith("en")) "4-7-8 method" else "4-7-8 usuli"
        STRESS -> if (lang.startsWith("ru")) "Двухступенчатое дыхание" else if (lang.startsWith("en")) "Two-step breath" else "Ikki bosqichli nafas"
    }
}

@Composable
fun BreathingScreen(onBack: () -> Unit) {
    val lang = LocaleManager.currentLanguage().tag
    var activeProgram by remember { mutableStateOf<BreatheProgram?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (activeProgram != null) activeProgram = null else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = MoonColors.TextPrimary)
                }
                Text(
                    text = activeProgram?.title(lang) ?: stringResource(R.string.breathe_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
            }
            if (activeProgram != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = MoonColors.TextSecondary
                )
            }
        }

        if (activeProgram == null) {
            // 3 Golden Illustrated Programs List (exact match to d_19!)
            Spacer(modifier = Modifier.height(20.dp))
            BreatheProgram.entries.forEach { prog ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeProgram = prog }
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoldenBreatheArt(programId = prog.id, modifier = Modifier.size(110.dp))
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prog.title(lang),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoonColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = prog.subtitle(lang),
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            color = MoonColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = prog.methodLabel(lang),
                            fontSize = 13.sp,
                            color = MoonColors.TextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MoonColors.TextSecondary
                    )
                }
                HorizontalDivider(color = MoonColors.SubtleDivider)
            }
        } else {
            BreatheSessionView(program = activeProgram!!, lang = lang)
        }
    }
}

@Composable
private fun BreatheSessionView(program: BreatheProgram, lang: String) {
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableIntStateOf(0) } // 0=inhale, 1=hold, 2=exhale
    var counter by remember { mutableIntStateOf(program.inhaleSec) }

    val phaseDuration = when (phase) {
        0 -> program.inhaleSec
        1 -> program.holdSec
        else -> program.exhaleSec
    }

    LaunchedEffect(running, phase, counter) {
        if (!running) return@LaunchedEffect
        delay(1000L)
        if (counter > 1) {
            counter -= 1
        } else {
            phase = (phase + 1) % 3
            counter = when (phase) {
                0 -> program.inhaleSec
                1 -> program.holdSec
                else -> program.exhaleSec
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top Golden Botanical Illustration
        GoldenBreatheArt(programId = program.id, modifier = Modifier.size(210.dp))

        if (!running) {
            // Intro screen: "Qulay yotib oling" + 4s / 7s / 8s columns (exact match to d_20!)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (lang.startsWith("ru")) "Устройтесь поудобнее"
                    else if (lang.startsWith("en")) "Get comfortable"
                    else "Qulay joylashib oling",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SecColumn("${program.inhaleSec}", if (lang.startsWith("ru")) "вдох носом" else if (lang.startsWith("en")) "inhale" else "burundan oling")
                    SecColumn("${program.holdSec}", if (lang.startsWith("ru")) "задержка" else if (lang.startsWith("en")) "hold" else "ushlab turing")
                    SecColumn("${program.exhaleSec}", if (lang.startsWith("ru")) "выдох ртом" else if (lang.startsWith("en")) "exhale" else "og‘izdan chiqaring")
                }
            }
        } else {
            // Active Golden Analog Clock + Big Countdown Number (exact match to f_08!)
            val sweepFraction = 1f - ((counter - 1).toFloat() / phaseDuration.coerceAtLeast(1))
            val cMain = MoonColors.GoldHighlight
            val cSec = MoonColors.BronzeGold
            val cLight = MoonColors.GoldLight
            val cFill = MoonColors.ProgressFill
            val cHand = MoonColors.TextPrimary
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Canvas(modifier = Modifier.size(165.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f - 8f

                    // Progress sector fill
                    drawArc(
                        color = cFill,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = true,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f)
                    )

                    // Theme bezel
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(cLight, cSec, cMain)
                        ),
                        radius = r,
                        center = c,
                        style = Stroke(width = 7f)
                    )

                    // Cardinal tick marks
                    listOf(0f, 120f, 240f).forEach { deg ->
                        val rad = Math.toRadians((deg - 90.0))
                        drawLine(
                            color = cLight,
                            start = Offset(c.x + (r * 0.78f * cos(rad)).toFloat(), c.y + (r * 0.78f * sin(rad)).toFloat()),
                            end = Offset(c.x + (r * 0.90f * cos(rad)).toFloat(), c.y + (r * 0.90f * sin(rad)).toFloat()),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Clock hand
                    val handRad = Math.toRadians((360.0 * sweepFraction - 90.0))
                    drawLine(
                        color = cHand,
                        start = c,
                        end = Offset(c.x + (r * 0.72f * cos(handRad)).toFloat(), c.y + (r * 0.72f * sin(handRad)).toFloat()),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = cMain, radius = 10f, center = c)
                }

                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "$counter",
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(
                            when (phase) {
                                0 -> R.string.breathe_inhale
                                1 -> R.string.breathe_hold
                                else -> R.string.breathe_exhale
                            }
                        ),
                        fontSize = 16.sp,
                        color = MoonColors.TextSecondary,
                        modifier = Modifier.width(150.dp)
                    )
                }
            }
        }

        Button(
            onClick = {
                running = !running
                if (running) {
                    phase = 0
                    counter = program.inhaleSec
                }
            },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) MoonColors.CardElevated else MoonColors.GoldHighlight,
                contentColor = if (running) MoonColors.TextPrimary else MoonColors.OnAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = stringResource(if (running) R.string.breathe_stop else R.string.breathe_start),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SecColumn(num: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(num, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = MoonColors.TextPrimary)
            Text(" s", fontSize = 20.sp, color = MoonColors.TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(label, fontSize = 13.sp, color = MoonColors.TextSecondary, textAlign = TextAlign.Center)
    }
}

/**
 * Procedural Golden Botanical Illustrations matching d_19 (Lotus, Botanical Lungs, Dandelion).
 */
@Composable
private fun GoldenBreatheArt(programId: Int, modifier: Modifier = Modifier) {
    val cMain = MoonColors.GoldHighlight
    val cSec = MoonColors.BronzeGold
    val cLight = MoonColors.GoldLight
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f

        // Theme bio-luminescent aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cMain.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.25f
            ),
            radius = r * 1.25f,
            center = Offset(cx, cy)
        )

        val goldBrush = Brush.linearGradient(
            colors = listOf(cLight, cMain, cSec)
        )

        when (programId) {
            0 -> {
                // Golden Lotus Petals
                for (angle in listOf(-54f, -36f, -18f, 0f, 18f, 36f, 54f)) {
                    rotate(degrees = angle, pivot = Offset(cx, cy + r * 0.45f)) {
                        drawOval(
                            brush = goldBrush,
                            topLeft = Offset(cx - r * 0.16f, cy - r * 0.45f),
                            size = Size(r * 0.32f, r * 0.90f),
                            alpha = 0.86f
                        )
                    }
                }
            }
            1 -> {
                // Golden Botanical Lungs / Tree Branches
                drawLine(
                    brush = goldBrush,
                    start = Offset(cx, cy - r * 0.85f),
                    end = Offset(cx, cy - r * 0.18f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                listOf(-1f, 1f).forEach { side ->
                    val bx = cx + side * r * 0.45f
                    drawLine(
                        brush = goldBrush,
                        start = Offset(cx, cy - r * 0.2f),
                        end = Offset(bx, cy + r * 0.65f),
                        strokeWidth = 3.5f
                    )
                    for (i in 0..7) {
                        val t = i / 7f
                        val lx = cx + side * r * (0.18f + t * 0.48f)
                        val ly = cy - r * 0.25f + t * r * 0.95f
                        drawCircle(brush = goldBrush, radius = r * 0.065f, center = Offset(lx, ly))
                        drawCircle(brush = goldBrush, radius = r * 0.05f, center = Offset(lx - side * r * 0.16f, ly + r * 0.08f))
                    }
                }
            }
            else -> {
                // Golden Dandelion Sphere
                drawLine(
                    brush = goldBrush,
                    start = Offset(cx, cy),
                    end = Offset(cx + r * 0.08f, cy + r * 0.92f),
                    strokeWidth = 3.5f
                )
                for (i in 0 until 28) {
                    val rad = Math.toRadians((i * (360.0 / 28.0)))
                    val len = r * (if (i % 2 == 0) 0.72f else 0.56f)
                    val ex = cx + (len * cos(rad)).toFloat()
                    val ey = cy + (len * sin(rad)).toFloat()
                    drawLine(
                        color = cMain.copy(alpha = 0.65f),
                        start = Offset(cx, cy),
                        end = Offset(ex, ey),
                        strokeWidth = 1.6f
                    )
                    drawCircle(color = cLight, radius = 3.2f, center = Offset(ex, ey))
                }
                drawCircle(brush = goldBrush, radius = r * 0.13f, center = Offset(cx, cy))
            }
        }
    }
}
