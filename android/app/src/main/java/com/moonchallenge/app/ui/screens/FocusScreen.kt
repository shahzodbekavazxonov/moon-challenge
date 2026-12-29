package com.moonchallenge.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.focus.FocusAppBlocker
import com.moonchallenge.app.core.focus.FocusBlockerService
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.core.model.BlockedAppRule
import com.moonchallenge.app.core.storage.SessionStore
import com.moonchallenge.app.ui.components.CrossedGeometricLogo
import com.moonchallenge.app.ui.components.DarkCapsuleInput
import com.moonchallenge.app.ui.components.LiveGyroscopeRings
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.theme.MoonColors
import kotlinx.coroutines.delay
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.cos
import kotlin.math.sin

private enum class FocusMode(val titleRes: Int) {
    FOCUS(R.string.focus_mode_focus),
    STOPWATCH(R.string.focus_mode_stopwatch),
    BREAK(R.string.focus_mode_break),
}

private val defaultBlockedApps = listOf(
    BlockedAppRule("com.instagram.android", "Instagram", true),
    BlockedAppRule("com.google.android.youtube", "YouTube", true),
    BlockedAppRule("com.zhiliaoapp.musically", "TikTok", false),
)

/**
 * Zero-Gravity Reactor Core Focus Screen:
 * - Top Inline Segmented Glass Mode Switcher (Fokus / Sekundomer / Tanaffus)
 * - Multi-ring 60fps Counter-Rotating Gyroscope Reactor Core
 * - Floating Mission Capsule + Asymmetric Wide Ignition Bar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    availableTaskTitles: List<String>,
    selectedTaskTitle: String?,
    onSelectTaskTitle: (String) -> Unit,
    onCompletedMinutes: (Int) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { SessionStore(context) }
    val lang = LocaleManager.currentLanguage().tag
    val json = remember {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }

    var mode by remember { mutableStateOf(FocusMode.FOCUS) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var showBlockerSheet by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var totalMinutes by remember { mutableIntStateOf(session.focusTotalMinutes.coerceIn(5, 120)) }

    fun remainingFromStore(): Int {
        val end = session.focusEndTimeMs
        if (end <= 0L) return totalMinutes * 60
        return ((end - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    }

    fun loadBlockedApps(): List<BlockedAppRule> {
        val raw = session.blockedAppsJson ?: return defaultBlockedApps
        return runCatching { json.decodeFromString<List<BlockedAppRule>>(raw) }
            .getOrDefault(defaultBlockedApps)
    }

    fun saveBlockedApps(list: List<BlockedAppRule>) {
        session.blockedAppsJson = runCatching { json.encodeToString(list) }.getOrNull()
    }

    var running by remember { mutableStateOf(session.focusEndTimeMs > System.currentTimeMillis()) }
    var secondsValue by remember {
        mutableIntStateOf(if (mode == FocusMode.STOPWATCH) 0 else remainingFromStore())
    }
    var hasUsageAccess by remember { mutableStateOf(FocusAppBlocker.hasUsageAccess(context)) }
    var hasOverlay by remember { mutableStateOf(FocusAppBlocker.hasOverlayPermission(context)) }
    var blockedApps by remember { mutableStateOf(loadBlockedApps()) }

    LaunchedEffect(Unit) {
        if (session.focusEndTimeMs > System.currentTimeMillis()) {
            FocusBlockerService.start(context)
        }
        while (true) {
            hasUsageAccess = FocusAppBlocker.hasUsageAccess(context)
            hasOverlay = FocusAppBlocker.hasOverlayPermission(context)
            delay(2000L)
        }
    }

    LaunchedEffect(running, mode) {
        while (running) {
            if (mode == FocusMode.STOPWATCH) {
                delay(1000L)
                secondsValue += 1
                if (secondsValue > 0 && secondsValue % 60 == 0) {
                    onCompletedMinutes(1)
                }
            } else {
                val left = remainingFromStore()
                secondsValue = left
                if (left <= 0) {
                    running = false
                    session.focusEndTimeMs = 0L
                    FocusBlockerService.stop(context)
                    if (mode == FocusMode.FOCUS) {
                        onCompletedMinutes(totalMinutes)
                    }
                    break
                }
                delay(1000L)
            }
        }
    }

    val mm = secondsValue / 60
    val ss = secondsValue % 60
    val dialFraction = when {
        mode == FocusMode.STOPWATCH -> ((secondsValue % 3600) / 3600f).coerceIn(0.04f, 1f)
        running -> (secondsValue.toFloat() / (totalMinutes * 60f).coerceAtLeast(1f)).coerceIn(0.04f, 1f)
        else -> (totalMinutes / 120f).coerceIn(0.08f, 1f)
    }

    val activeTaskLabel = selectedTaskTitle
        ?: availableTaskTitles.firstOrNull()
        ?: when {
            lang.startsWith("ru") -> "Глубокий фокус"
            lang.startsWith("en") -> "Deep focus"
            else -> "Chuqur fokus"
        }

    val activeBlockedCount = blockedApps.count { it.enabledDuringFocus }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // 1) Top Segmented Mode Switcher + App Shield Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(MoonColors.CardSurface)
                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FocusMode.entries.forEach { opt ->
                    val isSel = opt == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSel) Brush.horizontalGradient(
                                    listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                                ) else Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.Transparent)
                                )
                            )
                            .bounceClick {
                                mode = opt
                                running = false
                                session.focusEndTimeMs = 0L
                                FocusBlockerService.stop(context)
                                totalMinutes = when (opt) {
                                    FocusMode.FOCUS -> 25
                                    FocusMode.BREAK -> 5
                                    FocusMode.STOPWATCH -> 0
                                }
                                secondsValue = totalMinutes * 60
                            }
                    ) {
                        Text(
                            text = stringResource(opt.titleRes),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) MoonColors.OnAccent else MoonColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MoonColors.CardSurface)
                    .border(
                        1.dp,
                        if (hasUsageAccess && hasOverlay) MoonColors.GoldHighlight.copy(alpha = 0.45f) else MoonColors.BronzeBorder,
                        RoundedCornerShape(16.dp)
                    )
                    .bounceClick { showBlockerSheet = true }
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MoonColors.GoldHighlight,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "$activeBlockedCount",
                    color = MoonColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2) Zero-Gravity Gyroscope Reactor Core (60fps GPU counter-rotating rings!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(310.dp)
                .pointerInput(running, mode) {
                    if (!running && mode != FocusMode.STOPWATCH) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            val delta = (dragAmount / 18f).toInt()
                            if (delta != 0) {
                                totalMinutes = (totalMinutes + delta * 5).coerceIn(5, 120)
                                session.focusTotalMinutes = totalMinutes
                                secondsValue = totalMinutes * 60
                            }
                        }
                    }
                }
        ) {
            LiveGyroscopeRings(
                modifier = Modifier.fillMaxSize(),
                speedMultiplier = if (running) 2.4f else 0.8f
            )

            val trackBg = MoonColors.CardElevated
            val cMain = MoonColors.GoldHighlight
            val cSec = MoonColors.BronzeGold
            val cLight = MoonColors.GoldLight
            val cHeadDot = if (MoonColors.IsLight) Color.White else MoonColors.TextPrimary

            Canvas(modifier = Modifier.size(258.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val gaugeRadius = size.minDimension * 0.40f
                val outerBracketR = size.minDimension * 0.47f
                val innerTickR = size.minDimension * 0.33f
                val startAngle = -90f
                val sweepTotal = 360f

                // Outer segmented cyber-tech brackets + 4 cardinal crosshairs (Cosmic Sapphire reactor look!)
                listOf(-72f, 18f, 108f, 198f).forEach { segStart ->
                    drawArc(
                        color = cMain.copy(alpha = 0.42f),
                        startAngle = segStart,
                        sweepAngle = 54f,
                        useCenter = false,
                        topLeft = Offset(cx - outerBracketR, cy - outerBracketR),
                        size = Size(outerBracketR * 2f, outerBracketR * 2f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                }
                listOf(0.0, 90.0, 180.0, 270.0).forEach { deg ->
                    val rad = Math.toRadians(deg)
                    drawLine(
                        color = cLight,
                        start = Offset(cx + (outerBracketR * 0.94f * cos(rad)).toFloat(), cy + (outerBracketR * 0.94f * sin(rad)).toFloat()),
                        end = Offset(cx + (outerBracketR * 1.05f * cos(rad)).toFloat(), cy + (outerBracketR * 1.05f * sin(rad)).toFloat()),
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Inner 60 precision chronometer ticks
                for (i in 0 until 60) {
                    val rad = Math.toRadians(i * 6.0)
                    val isMajor = i % 5 == 0
                    val r1 = innerTickR * (if (isMajor) 0.91f else 0.95f)
                    drawLine(
                        color = if (isMajor) cMain.copy(alpha = 0.55f) else cMain.copy(alpha = 0.22f),
                        start = Offset(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat()),
                        end = Offset(cx + (innerTickR * cos(rad)).toFloat(), cy + (innerTickR * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 2.2f else 1.2f
                    )
                }

                // Subtle 360° track
                drawCircle(
                    color = trackBg,
                    radius = gaugeRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 16f)
                )

                // Soft outer neon plasma glow behind active ring
                val activeSweep = (sweepTotal * dialFraction).coerceAtLeast(8f)
                drawArc(
                    color = cMain.copy(alpha = 0.24f),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(cx - gaugeRadius, cy - gaugeRadius),
                    size = Size(gaugeRadius * 2f, gaugeRadius * 2f),
                    style = Stroke(width = 30f, cap = StrokeCap.Round)
                )

                // Active Theme Plasma Ring
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(cSec, cMain, cLight, cSec),
                        center = Offset(cx, cy)
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(cx - gaugeRadius, cy - gaugeRadius),
                    size = Size(gaugeRadius * 2f, gaugeRadius * 2f),
                    style = Stroke(width = 15f, cap = StrokeCap.Round)
                )

                // Glowing satellite orb at progress head
                val endRad = Math.toRadians((startAngle + activeSweep).toDouble())
                val headPos = Offset(
                    cx + (gaugeRadius * cos(endRad)).toFloat(),
                    cy + (gaugeRadius * sin(endRad)).toFloat()
                )
                drawCircle(color = cMain.copy(alpha = 0.42f), radius = 16f, center = headPos)
                drawCircle(color = cHeadDot, radius = 6.5f, center = headPos)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CrossedGeometricLogo(
                    color = MoonColors.GoldHighlight,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "%02d:%02d".format(mm, ss),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                Text(
                    text = if (running) {
                        when {
                            lang.startsWith("ru") -> "АКТИВНО"
                            lang.startsWith("en") -> "LOCKED IN"
                            else -> "JARAYONDA"
                        }
                    } else {
                        "⇄ " + when {
                            lang.startsWith("ru") -> "свайп для времени"
                            lang.startsWith("en") -> "drag to tune"
                            else -> "vaqtni surib sozlang"
                        }
                    },
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = if (running) MoonColors.GoldHighlight else MoonColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3) Floating Mission Target Strip ("Nima ustida")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(20.dp))
                .bounceClick { showTaskSheet = true }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.focus_working_on).uppercase(),
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                    color = MoonColors.GoldHighlight,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = activeTaskLabel,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MoonColors.GoldHighlight
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4) Frosted Capsule Control Dock (-5m | ▶ Boshlash | +5m) matching Cosmic Sapphire showcase
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(62.dp)
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(MoonColors.CardElevated)
                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                    .bounceClick {
                        if (!running && totalMinutes > 5) {
                            totalMinutes -= 5
                            session.focusTotalMinutes = totalMinutes
                            secondsValue = totalMinutes * 60
                        }
                    }
            ) {
                Text("−5m", color = MoonColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (running) Brush.horizontalGradient(
                            listOf(MoonColors.CardElevated, MoonColors.CardElevated)
                        ) else Brush.horizontalGradient(
                            listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                        )
                    )
                    .border(
                        1.dp,
                        if (running) MoonColors.GoldHighlight else MoonColors.GoldLight.copy(alpha = 0.45f),
                        CircleShape
                    )
                    .bounceClick {
                        if (running) {
                            running = false
                            session.focusEndTimeMs = 0L
                            FocusBlockerService.stop(context)
                        } else {
                            if (mode != FocusMode.STOPWATCH) {
                                saveBlockedApps(blockedApps)
                                session.focusEndTimeMs =
                                    System.currentTimeMillis() + totalMinutes * 60_000L
                                secondsValue = totalMinutes * 60
                                if (hasUsageAccess) {
                                    FocusBlockerService.start(context)
                                }
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.focus_service_title),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            running = true
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (running) MoonColors.GoldHighlight else MoonColors.OnAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(if (running) R.string.breathe_stop else R.string.breathe_start),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (running) MoonColors.GoldHighlight else MoonColors.OnAccent
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(62.dp)
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(MoonColors.CardElevated)
                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                    .bounceClick {
                        if (!running && totalMinutes < 120) {
                            totalMinutes += 5
                            session.focusTotalMinutes = totalMinutes
                            secondsValue = totalMinutes * 60
                        }
                    }
            ) {
                Text("+5m", color = MoonColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5) Prominent Full-Width App Blocker Card directly on Focus Screen!
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MoonColors.GoldHighlight,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.focus_blocker_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MoonColors.GoldHighlight.copy(alpha = 0.16f))
                        .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.45f), CircleShape)
                        .bounceClick { showAppPicker = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MoonColors.GoldHighlight, modifier = Modifier.size(15.dp))
                    Text(
                        text = stringResource(R.string.focus_add_app),
                        color = MoonColors.GoldHighlight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!hasUsageAccess || !hasOverlay) {
                if (!hasUsageAccess) {
                    PermissionTile(
                        label = stringResource(R.string.focus_perm_usage),
                        granted = false,
                        onClick = { FocusAppBlocker.openUsageAccessSettings(context) }
                    )
                }
                if (!hasOverlay) {
                    PermissionTile(
                        label = stringResource(R.string.focus_perm_overlay),
                        granted = false,
                        onClick = { FocusAppBlocker.openOverlaySettings(context) }
                    )
                }
            }

            blockedApps.take(5).forEach { rule ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoonColors.InputSurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rule.appLabel, color = MoonColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = rule.enabledDuringFocus,
                        onCheckedChange = { checked ->
                            val updated = blockedApps.map {
                                if (it.packageName == rule.packageName) it.copy(enabledDuringFocus = checked)
                                else it
                            }
                            blockedApps = updated
                            saveBlockedApps(updated)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MoonColors.OnAccent,
                            checkedTrackColor = MoonColors.GoldHighlight
                        )
                    )
                }
            }

            if (blockedApps.size > 5) {
                Text(
                    text = "+${blockedApps.size - 5} ...",
                    color = MoonColors.GoldHighlight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { showBlockerSheet = true }
                        .padding(top = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(112.dp))
    }

    // "Nima ustida" Task Selector Sheet
    if (showTaskSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTaskSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MoonColors.CardSurface,
            contentColor = MoonColors.TextPrimary
        ) {
            val choices = availableTaskTitles.ifEmpty {
                listOf("Kitob o‘qish", "Sport zal", "Ingliz tili", "Dasturlash")
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.focus_working_on),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                choices.forEach { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (item == activeTaskLabel) MoonColors.CardElevated
                                else Color.Transparent
                            )
                            .clickable {
                                onSelectTaskTitle(item)
                                showTaskSheet = false
                            }
                            .padding(16.dp)
                    ) {
                        Text(item, color = MoonColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // App Blocker Bottom Sheet
    if (showBlockerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBlockerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MoonColors.CardSurface,
            contentColor = MoonColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.focus_blocker_title),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    OutlinedButton(
                        onClick = { showAppPicker = true },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MoonColors.GoldHighlight, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.focus_add_app), color = MoonColors.GoldHighlight, fontSize = 13.sp)
                    }
                }

                PermissionTile(
                    label = stringResource(R.string.focus_perm_usage),
                    granted = hasUsageAccess,
                    onClick = { FocusAppBlocker.openUsageAccessSettings(context) }
                )
                PermissionTile(
                    label = stringResource(R.string.focus_perm_overlay),
                    granted = hasOverlay,
                    onClick = { FocusAppBlocker.openOverlaySettings(context) }
                )

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(blockedApps, key = { it.packageName }) { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MoonColors.CardElevated)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(rule.appLabel, color = MoonColors.TextPrimary, fontSize = 16.sp)
                            Switch(
                                checked = rule.enabledDuringFocus,
                                onCheckedChange = { checked ->
                                    val updated = blockedApps.map {
                                        if (it.packageName == rule.packageName) it.copy(enabledDuringFocus = checked)
                                        else it
                                    }
                                    blockedApps = updated
                                    saveBlockedApps(updated)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MoonColors.OnAccent,
                                    checkedTrackColor = MoonColors.GoldHighlight
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showAppPicker) {
        val pm = context.packageManager
        val installed = remember {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, 0)
                .map { ri -> ri.activityInfo.packageName to ri.loadLabel(pm).toString() }
                .filter { (pkg, _) -> pkg != context.packageName }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }
        var search by remember { mutableStateOf("") }
        var selectedPkgs by remember {
            mutableStateOf(blockedApps.filter { it.enabledDuringFocus }.map { it.packageName }.toSet())
        }
        val filtered = installed.filter { search.isBlank() || it.second.contains(search, true) }

        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            containerColor = MoonColors.CardSurface,
            title = { Text(stringResource(R.string.focus_add_app), color = MoonColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkCapsuleInput(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = stringResource(R.string.focus_search_app)
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(filtered, key = { it.first }) { (pkg, label) ->
                            val checked = selectedPkgs.contains(pkg)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPkgs = if (checked) selectedPkgs - pkg else selectedPkgs + pkg
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { on ->
                                        selectedPkgs = if (on) selectedPkgs + pkg else selectedPkgs - pkg
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = MoonColors.GoldHighlight)
                                )
                                Text(label, color = MoonColors.TextPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val labelMap = installed.toMap()
                    val updated = selectedPkgs.mapNotNull { pkg ->
                        val label = labelMap[pkg]
                            ?: blockedApps.firstOrNull { it.packageName == pkg }?.appLabel
                            ?: return@mapNotNull null
                        BlockedAppRule(pkg, label, true)
                    }.sortedBy { it.appLabel.lowercase() }
                    blockedApps = updated
                    saveBlockedApps(updated)
                    showAppPicker = false
                }) {
                    Text(stringResource(R.string.action_save), color = MoonColors.GoldHighlight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = MoonColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PermissionTile(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoonColors.CardElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = MoonColors.TextPrimary, fontSize = 14.sp)
        Text(
            text = stringResource(if (granted) R.string.focus_perm_granted else R.string.focus_perm_enable),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (granted) Color(0xFF81C784) else MoonColors.GoldHighlight
        )
    }
}
