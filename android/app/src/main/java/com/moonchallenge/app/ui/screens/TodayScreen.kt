package com.moonchallenge.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.core.model.TaskItem
import com.moonchallenge.app.ui.components.ConcentricTargetDisc
import com.moonchallenge.app.ui.components.DarkCapsuleInput
import com.moonchallenge.app.ui.components.EmeraldSparkBurst
import com.moonchallenge.app.ui.components.GoldGlyph
import com.moonchallenge.app.ui.components.LiveGyroscopeRings
import com.moonchallenge.app.ui.components.MoonCalendarSheet
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.theme.MoonColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Chronos Mission Deck — Unusual spatial layout featuring:
 * 1) Floating Glass Command Pill Bar + inline animated Search drawer
 * 2) Magnetic 7-Day Orbit Capsules with live daily completion rings + interactive Month Calendar
 * 3) Split Orbital Mission Pod with 60fps counter-rotating gyroscope & spark celebration burst
 * 4) Vertical Laser Timeline Rail connecting daily missions
 */
@Composable
fun TodayScreen(
    displayName: String,
    tasks: List<TaskItem>,
    onToggleTaskDone: (taskId: String, dateIso: String) -> Unit,
    onQuickAddTask: (title: String, slug: String, time: String) -> Unit,
    onOpenAddTask: () -> Unit,
    onOpenFocusForTask: (String) -> Unit,
    onOpenProfile: () -> Unit,
) {
    val lang = LocaleManager.currentLanguage().tag
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var burstTrigger by remember { mutableIntStateOf(0) }

    val selectedDateIso = selectedDate.toString()
    val dayOfWeekNum = selectedDate.dayOfWeek.value

    // Build 7-day window centered around selectedDate (or starting today)
    val stripDates = remember(selectedDate) {
        val start = if (selectedDate.isBefore(today)) selectedDate else today
        (0..6).map { start.plusDays(it.toLong()) }
    }

    val allMarkedDates = remember(tasks) {
        tasks.flatMap { it.completedDates }.toSet()
    }

    val tasksForDay = remember(tasks, selectedDateIso, searchQuery) {
        tasks.filter { it.repeatDays.contains(dayOfWeekNum) }
            .filter { searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true) }
            .sortedBy { it.scheduledTime ?: "99:99" }
    }

    val doneCount = tasksForDay.count { it.isDoneOn(selectedDateIso) }
    val dayProgress by animateFloatAsState(
        targetValue = if (tasksForDay.isEmpty()) 0f else doneCount.toFloat() / tasksForDay.size,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "dayProg"
    )
    val nextUpTask = tasksForDay.firstOrNull { !it.isDoneOn(selectedDateIso) }

    val starterSuggestions = remember(lang) {
        when {
            lang.startsWith("ru") -> listOf(
                Triple("Позвонить маме", "phone", "20:00"),
                Triple("Вечерняя прогулка", "mountain", "19:30"),
                Triple("Спортзал", "sport", "18:00"),
                Triple("Английский язык", "english", "09:00"),
                Triple("10 стр. книги", "reading", "21:30"),
            )
            lang.startsWith("en") -> listOf(
                Triple("Call mom", "phone", "20:00"),
                Triple("Evening walk", "mountain", "19:30"),
                Triple("Gym workout", "sport", "18:00"),
                Triple("English lesson", "english", "09:00"),
                Triple("Read 10 pages", "reading", "21:30"),
            )
            else -> listOf(
                Triple("Onamga qo‘ng‘iroq", "phone", "20:00"),
                Triple("Sayr qilish", "mountain", "19:30"),
                Triple("Sport zal", "sport", "18:00"),
                Triple("Ingliz tili", "english", "09:00"),
                Triple("10 bet kitob", "reading", "21:30"),
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Floating Glass Command Header
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MoonColors.CardSurface.copy(alpha = 0.92f))
                    .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.bounceClick { onOpenProfile() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(MoonColors.IconBoxStart, MoonColors.IconBoxEnd)
                                )
                            )
                            .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = displayName.trim().take(1).uppercase().ifEmpty { "M" },
                            color = MoonColors.GoldHighlight,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = displayName,
                            color = MoonColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "$doneCount / ${tasksForDay.size} " + when {
                                lang.startsWith("ru") -> "выполнено"
                                lang.startsWith("en") -> "done"
                                else -> "bajarildi"
                            },
                            color = MoonColors.GoldHighlight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Real Working Calendar Button!
                    HeaderIconPill(
                        icon = Icons.Rounded.CalendarMonth,
                        highlighted = selectedDate != today,
                        onClick = { showCalendarSheet = true }
                    )
                    HeaderIconPill(
                        icon = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        highlighted = showSearchBar,
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        }
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoonColors.GoldHighlight)
                            .bounceClick { onOpenAddTask() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MoonColors.OnAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Smooth expandable inline search bar
            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(modifier = Modifier.padding(top = 10.dp)) {
                    DarkCapsuleInput(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = when {
                            lang.startsWith("ru") -> "Поиск задач..."
                            lang.startsWith("en") -> "Search tasks..."
                            else -> "Vazifa qidirish..."
                        }
                    )
                }
            }
        }

        // 2) Magnetic 7-Day Orbit Capsule Strip (each date has its own mini completion ring!)
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stripDates, key = { it.toString() }) { date ->
                    val isSel = date == selectedDate
                    val dateIso = date.toString()
                    val dayTasks = tasks.filter { it.repeatDays.contains(date.dayOfWeek.value) }
                    val ratio = if (dayTasks.isEmpty()) 0f
                    else dayTasks.count { it.isDoneOn(dateIso) }.toFloat() / dayTasks.size

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(58.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSel) Brush.verticalGradient(
                                    listOf(MoonColors.HeroCardStart, MoonColors.HeroCardEnd)
                                ) else Brush.verticalGradient(
                                    listOf(MoonColors.CardSurface, MoonColors.CardSurface)
                                )
                            )
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) MoonColors.GoldHighlight else MoonColors.BronzeBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .bounceClick { selectedDate = date }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = shortWeekday(date.dayOfWeek.value, lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSel) MoonColors.GoldHighlight else MoonColors.TextMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp)
                        ) {
                            val ringAccent = MoonColors.GoldHighlight
                            val ringTrack = MoonColors.TextMuted.copy(alpha = 0.22f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = ringTrack,
                                    style = Stroke(width = 2.5f)
                                )
                                if (ratio > 0f) {
                                    drawArc(
                                        color = ringAccent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * ratio,
                                        useCenter = false,
                                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "${date.dayOfMonth}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3) Split Orbital Mission Pod (Unusual horizontal cockpit card with 60fps Gyroscope!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MoonColors.HeroCardStart, MoonColors.HeroCardMid, MoonColors.HeroCardEnd)
                        )
                    )
                    .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.34f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                EmeraldSparkBurst(
                    triggerKey = burstTrigger,
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.Center)
                )

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left: 60fps GPU-rotating Main Orbital Core Disc (spins immediately on app entry!)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(134.dp)
                        ) {
                            ConcentricTargetDisc(
                                showHand = true,
                                modifier = Modifier.size(120.dp)
                            )
                            LiveGyroscopeRings(
                                modifier = Modifier.fillMaxSize(),
                                speedMultiplier = if (nextUpTask != null) 1.35f else 0.85f
                            )
                            // Progress ring around center icon
                            val cRing = MoonColors.GoldHighlight
                            Canvas(modifier = Modifier.size(66.dp)) {
                                drawArc(
                                    color = cRing.copy(alpha = 0.20f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 4f)
                                )
                                drawArc(
                                    color = cRing,
                                    startAngle = -90f,
                                    sweepAngle = 360f * dayProgress,
                                    useCenter = false,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, size.height),
                                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                                )
                            }
                            GoldGlyph(
                                slug = nextUpTask?.iconSlug ?: "discipline",
                                size = 40.dp
                            )
                        }

                        // Right: Mission Telemetry & Title
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MoonColors.GoldHighlight.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (nextUpTask != null) {
                                        val tStr = nextUpTask.scheduledTime
                                        if (tStr != null) "$tStr • ${remainingTimeLabel(tStr, lang)}"
                                        else stringResource(R.string.today_all_day)
                                    } else {
                                        "${(dayProgress * 100).toInt()}% • " +
                                            if (selectedDate == today) stringResource(R.string.today_title)
                                            else selectedDateIso
                                    },
                                    color = MoonColors.GoldHighlight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = when {
                                    nextUpTask != null -> nextUpTask.title
                                    tasksForDay.isEmpty() -> stringResource(R.string.today_empty_title)
                                    else -> stringResource(R.string.today_all_done)
                                },
                                fontSize = 23.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (nextUpTask != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                                        )
                                    )
                                    .border(1.dp, MoonColors.GoldLight.copy(alpha = 0.45f), CircleShape)
                                    .bounceClick {
                                        burstTrigger += 1
                                        onToggleTaskDone(nextUpTask.id, selectedDateIso)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MoonColors.OnAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.action_mark_done),
                                        color = MoonColors.OnAccent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(MoonColors.CardElevated)
                                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                                    .bounceClick { onOpenFocusForTask(nextUpTask.title) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = MoonColors.GoldHighlight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.action_focus),
                                        color = MoonColors.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4) Vertical Laser Timeline Rail for Daily Tasks
        if (tasksForDay.isNotEmpty()) {
            items(tasksForDay, key = { it.id }) { task ->
                val done = task.isDoneOn(selectedDateIso)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Time & Glowing Laser Node Rail
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(50.dp)
                    ) {
                        Text(
                            text = task.scheduledTime ?: "••:••",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (done) MoonColors.GoldHighlight else MoonColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) MoonColors.GoldHighlight else MoonColors.CardElevated
                                )
                                .border(
                                    2.dp,
                                    if (done) MoonColors.GoldLight else MoonColors.BronzeBorder,
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    if (done) MoonColors.GoldHighlight.copy(alpha = 0.45f) else MoonColors.SubtleDivider
                                )
                        )
                    }

                    // Right Floating Glass Task Card
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (done) MoonColors.DoneTaskSurface else MoonColors.CardSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (done) MoonColors.GoldHighlight.copy(alpha = 0.30f) else MoonColors.BronzeBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .bounceClick {
                                if (!done) burstTrigger += 1
                                onToggleTaskDone(task.id, selectedDateIso)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoldGlyph(slug = task.iconSlug, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (done) MoonColors.TextSecondary else MoonColors.TextPrimary
                            )
                            Text(
                                text = task.scheduledTime ?: stringResource(R.string.today_all_day),
                                fontSize = 12.sp,
                                color = MoonColors.TextMuted
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (done) MoonColors.GoldHighlight else Color.Transparent)
                                .border(
                                    1.5.dp,
                                    if (done) MoonColors.GoldHighlight else MoonColors.BronzeBorder,
                                    RoundedCornerShape(9.dp)
                                )
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MoonColors.OnAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5) Horizontal Swipeable Quick-Launch Templates Carousel ("Shulardan boshlashingiz mumkin")
        item {
            val existingTitles = tasks.map { it.title.lowercase() }.toSet()
            val availableStarters = starterSuggestions.filterNot {
                existingTitles.contains(it.first.lowercase())
            }

            if (availableStarters.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.today_suggestions),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MoonColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(availableStarters, key = { it.first }) { (sTitle, slug, time) ->
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(156.dp)
                                .height(126.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MoonColors.CardSurface)
                                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(22.dp))
                                .bounceClick { onQuickAddTask(sTitle, slug, time) }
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
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = MoonColors.GoldHighlight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = sTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MoonColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = time,
                                    fontSize = 12.sp,
                                    color = MoonColors.GoldHighlight
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(112.dp)) }
    }

    // Real Interactive Full-Month Calendar Sheet!
    if (showCalendarSheet) {
        MoonCalendarSheet(
            initialDate = selectedDate,
            markedDatesIso = allMarkedDates,
            onSelectDate = { picked -> selectedDate = picked },
            onDismiss = { showCalendarSheet = false }
        )
    }
}

@Composable
private fun HeaderIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) MoonColors.GoldHighlight.copy(alpha = 0.16f) else MoonColors.CardElevated)
            .border(
                1.dp,
                if (highlighted) MoonColors.GoldHighlight else MoonColors.BronzeBorder,
                RoundedCornerShape(12.dp)
            )
            .bounceClick(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) MoonColors.GoldHighlight else MoonColors.TextPrimary,
            modifier = Modifier.size(19.dp)
        )
    }
}

private fun shortWeekday(dow: Int, langTag: String): String {
    val uz = listOf("DU", "SE", "CH", "PA", "JU", "SH", "YA")
    val ru = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
    val en = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
    val idx = (dow - 1).coerceIn(0, 6)
    return when {
        langTag.startsWith("ru") -> ru[idx]
        langTag.startsWith("en") -> en[idx]
        else -> uz[idx]
    }
}

private fun remainingTimeLabel(timeStr: String, langTag: String): String {
    return runCatching {
        val parts = timeStr.split(":")
        val target = LocalTime.of(parts[0].toInt(), parts[1].toInt())
        val now = LocalTime.now()
        val mins = ChronoUnit.MINUTES.between(now, target)
        when {
            mins > 60 -> {
                val hrs = mins / 60
                when {
                    langTag.startsWith("ru") -> "через $hrs ч"
                    langTag.startsWith("en") -> "in $hrs h"
                    else -> "$hrs soat qoldi"
                }
            }
            mins > 0 -> when {
                langTag.startsWith("ru") -> "через $mins мин"
                langTag.startsWith("en") -> "in $mins min"
                else -> "$mins daq qoldi"
            }
            else -> when {
                langTag.startsWith("ru") -> "сейчас"
                langTag.startsWith("en") -> "now"
                else -> "Vaqtida"
            }
        }
    }.getOrDefault("Vaqtida")
}
