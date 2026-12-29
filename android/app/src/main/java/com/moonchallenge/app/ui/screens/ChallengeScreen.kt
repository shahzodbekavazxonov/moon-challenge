package com.moonchallenge.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.core.model.ChallengeItem
import com.moonchallenge.app.ui.components.DarkCapsuleInput
import com.moonchallenge.app.ui.components.EmeraldSparkBurst
import com.moonchallenge.app.ui.components.GoldGlyph
import com.moonchallenge.app.ui.components.LiveGyroscopeRings
import com.moonchallenge.app.ui.components.MoonCalendarSheet
import com.moonchallenge.app.ui.components.MoonPhaseCanvas
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.theme.MoonColors
import java.time.LocalDate

/**
 * 3D Lunar Observatory:
 * - Real HD Moon suspended inside 60fps counter-rotating orbital gyroscope rings
 * - Overlapping Frosted Glass Telemetry HUD Deck
 * - Working Month Calendar History Sheet
 * - Constellation Checkmark Grid + Horizontal Quick-Start Mission Cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeScreen(
    challenges: List<ChallengeItem>,
    onCreateChallenge: (title: String, days: Int, slug: String) -> Unit,
    onRenameChallenge: (id: String, newTitle: String) -> Unit,
    onCheckInToday: (ChallengeItem) -> Boolean,
    onOpenCommunityChat: () -> Unit,
    onShare: (ChallengeItem) -> Unit,
) {
    val context = LocalContext.current
    val lang = LocaleManager.currentLanguage().tag
    var selectedIndex by remember { mutableIntStateOf(0) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var editingChallenge by remember { mutableStateOf<ChallengeItem?>(null) }
    var burstKey by remember { mutableIntStateOf(0) }

    val safeIndex = selectedIndex.coerceIn(0, (challenges.size - 1).coerceAtLeast(0))
    val active = challenges.getOrNull(safeIndex)

    // Compute recent completed ISO dates for Calendar heatmap
    val markedDates = remember(active) {
        if (active == null || active.completedDays <= 0) emptySet()
        else {
            val today = LocalDate.now()
            (0 until active.completedDays).map { today.minusDays(it.toLong()).toString() }.toSet()
        }
    }

    val starterChallenges = remember(lang) {
        when {
            lang.startsWith("ru") -> listOf(
                Triple("10 000 шагов", 30, "running"),
                Triple("30 дней книг", 30, "reading"),
                Triple("30 дней без сахара", 30, "food"),
                Triple("Подъём в 06:00", 30, "wake_early"),
                Triple("Английский", 30, "english"),
            )
            lang.startsWith("en") -> listOf(
                Triple("10,000 steps", 30, "running"),
                Triple("30 days reading", 30, "reading"),
                Triple("Sugar-free 30", 30, "food"),
                Triple("Wake at 06:00", 30, "wake_early"),
                Triple("Daily English", 30, "english"),
            )
            else -> listOf(
                Triple("10 000 qadam", 30, "running"),
                Triple("30 kun kitob", 30, "reading"),
                Triple("30 kun shakarsiz", 30, "food"),
                Triple("Erta turish 06:00", 30, "wake_early"),
                Triple("Ingliz tili", 30, "english"),
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1) Top Observatory Bar (with working Calendar + Share + Add!)
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.challenge_title),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoonColors.CardSurface)
                            .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                            .bounceClick { onOpenCommunityChat() }
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = MoonColors.GoldHighlight, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoonColors.CardSurface)
                            .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                            .bounceClick { showCalendarSheet = true }
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MoonColors.GoldHighlight, modifier = Modifier.size(20.dp))
                    }
                    if (active != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MoonColors.CardSurface)
                                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                                .bounceClick { onShare(active) }
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, tint = MoonColors.TextPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoonColors.GoldHighlight)
                            .bounceClick { showCreateSheet = true }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MoonColors.OnAccent, modifier = Modifier.size(23.dp))
                    }
                }
            }
        }

        // 2) Per-Challenge Mission Switcher Pills
        if (challenges.size > 1) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(challenges) { idx, item ->
                        val isSel = idx == safeIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) MoonColors.GoldHighlight else MoonColors.CardSurface)
                                .border(1.dp, if (isSel) MoonColors.GoldHighlight else MoonColors.BronzeBorder, RoundedCornerShape(14.dp))
                                .bounceClick { selectedIndex = idx }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = item.title,
                                color = if (isSel) MoonColors.OnAccent else MoonColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${item.completedDays}/${item.durationDays}",
                                color = if (isSel) MoonColors.OnAccent.copy(alpha = 0.78f) else MoonColors.GoldHighlight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3) Centerpiece 3D Lunar Observatory Stage + Separate Clean Glass HUD Card (ZERO overlap!)
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 60fps Rotating Orbital Rings + Real 3D Ringed HD Moon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(258.dp)
                ) {
                    LiveGyroscopeRings(
                        modifier = Modifier.fillMaxSize(),
                        speedMultiplier = 0.85f
                    )
                    MoonPhaseCanvas(
                        progress = active?.progressFraction ?: 1f,
                        modifier = Modifier.size(236.dp)
                    )
                    EmeraldSparkBurst(
                        triggerKey = burstKey,
                        modifier = Modifier.size(250.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clean Frosted Glass Telemetry HUD Card positioned cleanly BELOW the Moon circle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(MoonColors.HeroCardStart.copy(alpha = 0.96f), MoonColors.CardSurface)
                            )
                        )
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(26.dp))
                        .padding(20.dp)
                ) {
                    if (active == null) {
                        Text(
                            text = "30 / 30",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoonColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                lang.startsWith("ru") -> "Отмечайте раз в день — луна будет заполняться."
                                lang.startsWith("en") -> "Check in daily and watch your lunar orbit complete."
                                else -> "Har kuni bir marta belgilaysiz — oy to‘lib boradi."
                            },
                            fontSize = 14.sp,
                            color = MoonColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        // Top 3-pill telemetry stats row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable { editingChallenge = active }
                                ) {
                                    Text(
                                        text = active.title,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MoonColors.TextPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = MoonColors.TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.challenge_days_left, active.daysLeft.toString()),
                                    fontSize = 13.sp,
                                    color = MoonColors.GoldHighlight
                                )
                            }

                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${active.completedDays}",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MoonColors.GoldHighlight
                                )
                                Text(
                                    text = "/${active.durationDays}",
                                    fontSize = 18.sp,
                                    color = MoonColors.TextSecondary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action buttons (Luminous Pill CTA matching Cosmic Sapphire showcase!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        MoonColors.GoldLight.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                                    .bounceClick {
                                        val nowDone = onCheckInToday(active)
                                        if (nowDone) burstKey += 1
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                if (nowDone) R.string.challenge_checked_today_toast
                                                else R.string.challenge_unchecked_today_toast
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            ) {
                                Text(
                                    text = if (active.doneToday) "✓ ${stringResource(R.string.action_done_today)}"
                                    else stringResource(R.string.action_done_today),
                                    color = MoonColors.OnAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(50.dp)
                                    .clip(CircleShape)
                                    .background(MoonColors.CardElevated)
                                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                                    .bounceClick { onShare(active) }
                            ) {
                                Text(
                                    text = stringResource(R.string.action_share),
                                    color = MoonColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 6x5 Constellation Checkmark Matrix (filled vibrant accent tiles for completed days!)
                        val totalDots = active.durationDays.coerceAtMost(30)
                        val cols = 6
                        val rows = (totalDots + cols - 1) / cols
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until cols) {
                                        val dayNum = r * cols + c + 1
                                        if (dayNum <= totalDots) {
                                            val isDone = dayNum <= active.completedDays
                                            val isTodaySlot = (!active.doneToday && dayNum == active.completedDays + 1) ||
                                                (active.doneToday && dayNum == active.completedDays)
                                            val isNext = !active.doneToday && dayNum == active.completedDays + 1
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        when {
                                                            isDone -> Brush.linearGradient(
                                                                listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                                                            )
                                                            isNext -> Brush.linearGradient(
                                                                listOf(
                                                                    MoonColors.GoldHighlight.copy(alpha = 0.28f),
                                                                    MoonColors.BronzeGold.copy(alpha = 0.18f)
                                                                )
                                                            )
                                                            else -> Brush.linearGradient(
                                                                listOf(MoonColors.InputSurface, MoonColors.InputSurface)
                                                            )
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        when {
                                                            isDone -> MoonColors.GoldLight.copy(alpha = 0.45f)
                                                            isNext -> MoonColors.GoldHighlight
                                                            else -> MoonColors.BronzeBorder
                                                        },
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .bounceClick {
                                                        if (isTodaySlot) {
                                                            val nowDone = onCheckInToday(active)
                                                            if (nowDone) burstKey += 1
                                                            Toast.makeText(
                                                                context,
                                                                context.getString(
                                                                    if (nowDone) R.string.challenge_checked_today_toast
                                                                    else R.string.challenge_unchecked_today_toast
                                                                ),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        } else if (!isDone) {
                                                            Toast.makeText(
                                                                context,
                                                                context.getString(R.string.challenge_future_day_toast),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                            ) {
                                                if (isDone) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MoonColors.OnAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = "$dayNum",
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isNext) MoonColors.GoldHighlight else MoonColors.TextSecondary
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4) Horizontal Quick-Launch Challenge Cards Carousel
        item {
            val existingTitles = challenges.map { it.title.lowercase() }.toSet()
            val available = starterChallenges.filterNot { existingTitles.contains(it.first.lowercase()) }
            if (available.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(available) { _, (cTitle, days, slug) ->
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(164.dp)
                                .height(124.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MoonColors.CardSurface)
                                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(22.dp))
                                .bounceClick {
                                    onCreateChallenge(cTitle, days, slug)
                                    selectedIndex = 0
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GoldGlyph(slug = slug, size = 34.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MoonColors.GoldHighlight.copy(alpha = 0.14f))
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MoonColors.GoldHighlight, modifier = Modifier.size(16.dp))
                                }
                            }
                            Column {
                                Text(cTitle, color = MoonColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                                Text(
                                    stringResource(R.string.challenge_duration_days, days.toString()),
                                    color = MoonColors.GoldHighlight,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(112.dp)) }
    }

    // Real Interactive Month Calendar History for Challenge!
    if (showCalendarSheet) {
        MoonCalendarSheet(
            initialDate = LocalDate.now(),
            markedDatesIso = markedDates,
            onSelectDate = {},
            onDismiss = { showCalendarSheet = false }
        )
    }

    if (showCreateSheet) {
        var title by remember { mutableStateOf("") }
        var days by remember { mutableIntStateOf(30) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MoonColors.CardSurface,
            contentColor = MoonColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.challenge_new),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                DarkCapsuleInput(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "30 kun kitob o‘qish"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 14, 21, 30, 60, 90).forEach { d ->
                        val sel = days == d
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) MoonColors.GoldHighlight else Color.Transparent)
                                .border(1.dp, if (sel) MoonColors.GoldHighlight else MoonColors.BronzeBorder, RoundedCornerShape(12.dp))
                                .bounceClick { days = d }
                        ) {
                            Text(
                                text = "$d",
                                color = if (sel) MoonColors.OnAccent else MoonColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateChallenge(title, days, "reading")
                            selectedIndex = 0
                            showCreateSheet = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonColors.GoldHighlight,
                        contentColor = MoonColors.OnAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(stringResource(R.string.action_start_challenge), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    editingChallenge?.let { item ->
        var draft by remember { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { editingChallenge = null },
            containerColor = MoonColors.CardSurface,
            title = { Text(stringResource(R.string.challenge_title), color = MoonColors.TextPrimary) },
            text = {
                DarkCapsuleInput(value = draft, onValueChange = { draft = it }, placeholder = item.title)
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameChallenge(item.id, draft)
                    editingChallenge = null
                }) {
                    Text(stringResource(R.string.action_save), color = MoonColors.GoldHighlight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChallenge = null }) {
                    Text(stringResource(R.string.action_cancel), color = MoonColors.TextSecondary)
                }
            }
        )
    }
}
