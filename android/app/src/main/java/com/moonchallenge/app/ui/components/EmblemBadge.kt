package com.moonchallenge.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moonchallenge.app.ui.theme.MoonColors
import kotlin.math.cos
import kotlin.math.sin

data class GoldIconDef(
    val slug: String,
    val uzLabel: String,
    val ruLabel: String,
    val enLabel: String,
    val keywords: String,
    val vector: ImageVector,
) {
    fun label(langTag: String): String = when {
        langTag.startsWith("ru") -> ruLabel
        langTag.startsWith("en") -> enLabel
        else -> uzLabel
    }
}

val GOLD_ICON_CATALOG: List<GoldIconDef> = listOf(
    GoldIconDef("target", "Maqsad", "Цель", "Goal", "maqsad goal target", Icons.Rounded.TrackChanges),
    GoldIconDef("reading", "Kitob", "Книга", "Book", "kitob o'qish book read", Icons.AutoMirrored.Rounded.MenuBook),
    GoldIconDef("running", "Yugurish", "Бег", "Running", "yugurish qadam run walk", Icons.AutoMirrored.Rounded.DirectionsRun),
    GoldIconDef("english", "Til", "Язык", "Language", "ingliz til ielts language", Icons.Rounded.Language),
    GoldIconDef("phone", "Qo‘ng‘iroq", "Звонок", "Call", "qo'ng'iroq onam telefon call", Icons.Rounded.Call),
    GoldIconDef("sport", "Sport zal", "Спортзал", "Workout", "sport zal gym fitness", Icons.Rounded.FitnessCenter),
    GoldIconDef("mountain", "Tog‘ / Sayr", "Прогулка", "Walk / Hike", "tog' sayr yurish hike", Icons.Rounded.Landscape),
    GoldIconDef("water", "Suv", "Вода", "Water", "suv ichish water", Icons.Rounded.WaterDrop),
    GoldIconDef("sleep", "Uyqu", "Сон", "Sleep", "uyqu uxlash sleep", Icons.Rounded.Bed),
    GoldIconDef("wake_early", "Erta turish", "Подъём", "Wake early", "erta turish quyosh morning", Icons.Rounded.WbSunny),
    GoldIconDef("alarm", "Budilnik", "Будильник", "Alarm", "budilnik soat alarm", Icons.Rounded.AccessAlarm),
    GoldIconDef("prayer", "Namoz", "Намаз", "Prayer", "namoz ibodat masjid duo", Icons.Rounded.Mosque),
    GoldIconDef("study", "Ta’lim", "Учёба", "Study", "dars o'qish universitet study", Icons.Rounded.School),
    GoldIconDef("audio", "Audio dars", "Аудио", "Podcast", "audio podkast tinglash", Icons.Rounded.Headphones),
    GoldIconDef("weight", "Vazn", "Вес", "Weight", "vazn ozish kg weight", Icons.Rounded.MonitorWeight),
    GoldIconDef("food", "Sog‘lom ovqat", "Питание", "Healthy food", "ovqat parhez shakar diet", Icons.Rounded.Restaurant),
    GoldIconDef("veggie", "Sabzavot", "Овощи", "Nutrition", "sabzavot vitamin eco", Icons.Rounded.Eco),
    GoldIconDef("swim", "Suzish", "Плавание", "Swimming", "suzish basseyn swim", Icons.Rounded.Pool),
    GoldIconDef("tennis", "Tennis", "Теннис", "Tennis", "tennis raketka", Icons.Rounded.SportsTennis),
    GoldIconDef("boxing", "Boks", "Бокс", "Boxing", "boks mma jang", Icons.Rounded.SportsMma),
    GoldIconDef("wrestling", "Kurash", "Борьба", "Martial arts", "kurash dzyudo", Icons.Rounded.SportsKabaddi),
    GoldIconDef("chess", "Shaxmat", "Шахматы", "Chess", "shaxmat aql o'yin chess", Icons.Rounded.Extension),
    GoldIconDef("health", "Salomatlik", "Здоровье", "Health", "yurak salomatlik health", Icons.Rounded.Favorite),
    GoldIconDef("no_games", "O‘yinsiz", "Без игр", "No gaming", "o'yin cheklov game detox", Icons.Rounded.SportsEsports),
    GoldIconDef("finance", "Moliya", "Финансы", "Finance", "pul moliya tejash money", Icons.Rounded.Savings),
    GoldIconDef("coding", "Dasturlash", "Код", "Coding", "kod dasturlash it code", Icons.Rounded.Code),
    GoldIconDef("discipline", "Intizom", "Дисциплина", "Discipline", "oy intizom chellenj moon", Icons.Rounded.NightlightRound),
    GoldIconDef("camp", "Lager", "Лагерь", "Outdoor", "lager tabiat camp", Icons.Rounded.Checkroom),
)

fun findGoldIcon(slug: String): GoldIconDef =
    GOLD_ICON_CATALOG.firstOrNull { it.slug == slug } ?: GOLD_ICON_CATALOG.first()

/**
 * Unified Emerald-Platinum metallic glyphinside frosted titanium glass squircle.
 */
@Composable
fun GoldGlyph(
    slug: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val def = findGoldIcon(slug)
    val boxShape = RoundedCornerShape(size * 0.30f)
    val cLight = MoonColors.GoldLight
    val cMain = MoonColors.GoldHighlight
    val cSec = MoonColors.BronzeGold
    val isLight = MoonColors.IsLight
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(boxShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(MoonColors.IconBoxStart, MoonColors.IconBoxEnd)
                )
            )
            .border(1.dp, cMain.copy(alpha = 0.28f), boxShape)
    ) {
        Icon(
            imageVector = def.vector,
            contentDescription = def.uzLabel,
            tint = Color.White,
            modifier = Modifier
                .size(size * 0.58f)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val brush = Brush.linearGradient(
                        colors = if (isLight) {
                            listOf(cMain, cSec, MoonColors.BronzeDark)
                        } else {
                            listOf(cLight, cMain, cSec, cLight)
                        },
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height)
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
                    }
                }
        )
    }
}

@Composable
fun EmblemBadge(
    slug: String,
    size: Dp = 46.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.32f)
    val base = modifier
        .size(size)
        .clip(shape)
        .background(if (selected) MoonColors.GoldHighlight.copy(alpha = 0.18f) else Color.Transparent)
        .then(
            if (selected) Modifier.border(2.dp, MoonColors.GoldHighlight, shape)
            else Modifier
        )
        .then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        )

    Box(contentAlignment = Alignment.Center, modifier = base) {
        GoldGlyph(slug = slug, size = size * 0.80f)
    }
}

/**
 * Original Precision Emerald-Titanium Telemetry Orbit Rings (replaces brown wood target disc!).
 */
@Composable
fun ConcentricTargetDisc(
    modifier: Modifier = Modifier,
    showHand: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "discSpin")
    val cwSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discCw"
    )
    val ccwSpin by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discCcw"
    )

    val cMain = MoonColors.GoldHighlight
    val cSec = MoonColors.BronzeGold
    val cLight = MoonColors.GoldLight
    val cMid = MoonColors.DiscCoreMid
    val cEnd = MoonColors.DiscCoreEnd
    val cMuted = MoonColors.TextSecondary

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f

        // Radial base glow matching active theme
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cSec.copy(alpha = 0.22f),
                    cMid,
                    cEnd
                ),
                center = center,
                radius = maxR
            ),
            radius = maxR,
            center = center
        )

        // Precision degree ticks around outer bezel (slow counter-rotation)
        withTransform({ rotate(degrees = ccwSpin * 0.5f, pivot = center) }) {
            val tickCount = 60
            for (i in 0 until tickCount) {
                val rad = Math.toRadians(i * 6.0)
                val isMajor = i % 5 == 0
                val rIn = maxR * (if (isMajor) 0.88f else 0.92f)
                val rOut = maxR * 0.96f
                drawLine(
                    color = if (isMajor) cMain.copy(alpha = 0.50f) else cMuted.copy(alpha = 0.24f),
                    start = Offset(center.x + (rIn * cos(rad)).toFloat(), center.y + (rIn * sin(rad)).toFloat()),
                    end = Offset(center.x + (rOut * cos(rad)).toFloat(), center.y + (rOut * sin(rad)).toFloat()),
                    strokeWidth = if (isMajor) 2.2f else 1.2f
                )
            }
        }

        // 3D Intersecting Atomic Elliptical Orbits (exact match to Cosmic Sapphire Bugun pod!)
        val rx = maxR * 0.78f
        val ry = maxR * 0.30f
        listOf(-60f, 0f, 60f).forEachIndexed { idx, baseTilt ->
            val dynamicTilt = baseTilt + (if (idx % 2 == 0) cwSpin * 0.4f else ccwSpin * 0.35f)
            withTransform({ rotate(degrees = dynamicTilt, pivot = center) }) {
                drawOval(
                    color = cMain.copy(alpha = 0.42f),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = maxR * 0.018f)
                )
                val eRad = Math.toRadians(((cwSpin * (1.2 + idx * 0.35)) % 360.0))
                val ex = center.x + (rx * cos(eRad)).toFloat()
                val ey = center.y + (ry * sin(eRad)).toFloat()
                drawCircle(color = cMain.copy(alpha = 0.45f), radius = maxR * 0.052f, center = Offset(ex, ey))
                drawCircle(color = Color.White, radius = maxR * 0.022f, center = Offset(ex, ey))
            }
        }

        // Theme-reactive counter-rotating outer orbital tracks
        val orbitBrush = Brush.sweepGradient(
            colors = listOf(
                cMain.copy(alpha = 0.08f),
                cMain.copy(alpha = 0.88f),
                cSec,
                cMain.copy(alpha = 0.08f)
            ),
            center = center
        )
        listOf(0.84f, 0.56f).forEachIndexed { idx, frac ->
            drawCircle(
                color = cMain.copy(alpha = 0.16f),
                radius = maxR * frac,
                center = center,
                style = Stroke(width = 1.4f)
            )
            val trackAngle = if (idx % 2 == 0) cwSpin else ccwSpin
            withTransform({ rotate(degrees = trackAngle, pivot = center) }) {
                drawArc(
                    brush = orbitBrush,
                    startAngle = -50f + idx * 95f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxR * frac, center.y - maxR * frac),
                    size = Size(maxR * frac * 2f, maxR * frac * 2f),
                    style = Stroke(width = maxR * 0.024f, cap = StrokeCap.Round)
                )
            }
        }

        // Glowing core node
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cLight, cSec, Color.Transparent),
                center = center,
                radius = maxR * 0.13f
            ),
            radius = maxR * 0.13f,
            center = center
        )
        drawCircle(color = cLight, radius = maxR * 0.045f, center = center)

        if (showHand) {
            withTransform({ rotate(degrees = cwSpin, pivot = center) }) {
                drawLine(
                    color = cMain,
                    start = center,
                    end = Offset(center.x, center.y - maxR * 0.78f),
                    strokeWidth = maxR * 0.020f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Original Moon Challenge Brand Emblem: Platinum Crescent Moon + Inclined Emerald Orbital Ring
 * (completely replaces crossed spears!).
 */
@Composable
fun CrossedGeometricLogo(
    color: Color = MoonColors.GoldHighlight,
    modifier: Modifier = Modifier,
) {
    val cutoutBg = MoonColors.CardSurface
    val crescentBody = if (MoonColors.IsLight) MoonColors.TextPrimary else Color(0xFFF1F5F3)
    val sparkLight = MoonColors.GoldLight
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.32f

        // Soft theme aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.45f
            ),
            radius = r * 1.45f,
            center = Offset(cx, cy)
        )

        // Crescent Moon
        drawCircle(
            color = crescentBody,
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = cutoutBg,
            radius = r * 0.82f,
            center = Offset(cx + r * 0.38f, cy - r * 0.22f)
        )

        // Inclined Orbital Ring around the crescent
        rotate(degrees = -24f, pivot = Offset(cx, cy)) {
            drawOval(
                color = color,
                topLeft = Offset(cx - r * 1.42f, cy - r * 0.44f),
                size = Size(r * 2.84f, r * 0.88f),
                style = Stroke(width = r * 0.11f)
            )
            // Satellite spark on orbit tip
            drawCircle(
                color = sparkLight,
                radius = r * 0.15f,
                center = Offset(cx + r * 1.42f, cy)
            )
        }
    }
}
