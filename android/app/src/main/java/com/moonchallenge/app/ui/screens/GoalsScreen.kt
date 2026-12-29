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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.core.model.GoalItem
import com.moonchallenge.app.ui.components.ConcentricTargetDisc
import com.moonchallenge.app.ui.components.DarkCapsuleInput
import com.moonchallenge.app.ui.components.EmblemBadge
import com.moonchallenge.app.ui.components.EmeraldSparkBurst
import com.moonchallenge.app.ui.components.GoldGlyph
import com.moonchallenge.app.ui.components.IconLibraryPickerContent
import com.moonchallenge.app.ui.components.MoonCalendarSheet
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.components.findGoldIcon
import com.moonchallenge.app.ui.theme.MoonColors
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

/**
 * Constellation Milestone Deck:
 * - Working interactive Month Calendar (highlights all goal target deadlines!)
 * - Working inline animated Search filter
 * - Total Momentum Summary Bento Banner
 * - Dual-Gauge Milestone Cards with Circular Progress Ring + 1-tap `+pace` boost button
 * - Interactive Calendar Deadline Picker inside "Maqsad qo‘shish" (`Muddat`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<GoalItem>,
    onCreateGoal: (title: String, target: Double, unit: String, slug: String, days: Int) -> Unit,
    onAddGoalProgress: (GoalItem, Double) -> Unit,
) {
    val lang = LocaleManager.currentLanguage().tag
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGoal by remember { mutableStateOf<GoalItem?>(null) }
    var selectedCalendarDate by remember { mutableStateOf(LocalDate.now()) }
    var burstKey by remember { mutableIntStateOf(0) }

    val filteredGoals = remember(goals, searchQuery) {
        if (searchQuery.isBlank()) goals
        else goals.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    val goalDeadlineDates = remember(goals) {
        goals.map { it.targetDateIso }.toSet()
    }

    val avgPercent = remember(goals) {
        if (goals.isEmpty()) 0 else goals.map { it.progressPercent }.average().toInt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Top Command Header (with WORKING Calendar + Search + Add!)
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_goals),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = formatUzDate(selectedCalendarDate, lang),
                        fontSize = 12.sp,
                        color = MoonColors.GoldHighlight,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (showSearchBar) MoonColors.GoldHighlight.copy(alpha = 0.16f) else MoonColors.CardSurface)
                            .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                            .bounceClick {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            }
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MoonColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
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

            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(modifier = Modifier.padding(top = 10.dp)) {
                    DarkCapsuleInput(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "..."
                    )
                }
            }
        }

        // 2) Momentum Telemetry Banner (when goals exist)
        if (goals.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(MoonColors.HeroCardStart, MoonColors.HeroCardEnd)
                            )
                        )
                        .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    EmeraldSparkBurst(
                        triggerKey = burstKey,
                        modifier = Modifier
                            .size(160.dp)
                            .align(Alignment.CenterEnd)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (lang.startsWith("ru")) "ОБЩИЙ ПРОГРЕСС"
                                else if (lang.startsWith("en")) "TOTAL MOMENTUM"
                                else "UMUMIY SUR’AT",
                                fontSize = 11.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonColors.GoldHighlight
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$avgPercent%",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonColors.TextPrimary
                            )
                            Text(
                                text = "${goals.size} " + if (lang.startsWith("ru")) "активных целей"
                                else if (lang.startsWith("en")) "active goals"
                                else "ta faol maqsad",
                                fontSize = 13.sp,
                                color = MoonColors.TextSecondary
                            )
                        }
                        ConcentricTargetDisc(modifier = Modifier.size(76.dp))
                    }
                }
            }
        }

        // 3) Empty State or Constellation Dual-Gauge Cards
        if (filteredGoals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(MoonColors.CardSurface)
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(26.dp))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GoldGlyph(slug = "reading", size = 72.dp)
                    Text(
                        text = stringResource(R.string.goals_empty_headline),
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.goals_empty_sub),
                        fontSize = 15.sp,
                        color = MoonColors.TextSecondary
                    )

                    val starterGoals = when {
                        lang.startsWith("ru") -> listOf(
                            Triple("Чтение книг", 1000.0, "стр" to "reading"),
                            Triple("Пробежать 100 км", 100.0, "км" to "running"),
                            Triple("120 уроков англ.", 120.0, "урок" to "english"),
                        )
                        lang.startsWith("en") -> listOf(
                            Triple("Read books", 1000.0, "pages" to "reading"),
                            Triple("Run 100 km", 100.0, "km" to "running"),
                            Triple("120 English lessons", 120.0, "lessons" to "english"),
                        )
                        else -> listOf(
                            Triple("Kitob o‘qish", 1000.0, "bet" to "reading"),
                            Triple("100 km yugurish", 100.0, "km" to "running"),
                            Triple("120 dars ingliz tili", 120.0, "dars" to "english"),
                        )
                    }

                    starterGoals.forEach { (gTitle, targetVal, unitAndSlug) ->
                        val (unit, slug) = unitAndSlug
                        val pace = ceil(targetVal / 365.0).toInt().coerceAtLeast(1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MoonColors.CardElevated)
                                .bounceClick { onCreateGoal(gTitle, targetVal, unit, slug, 365) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoldGlyph(slug = slug, size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(gTitle, color = MoonColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    stringResource(R.string.goals_daily_pace, pace.toString(), unit),
                                    color = MoonColors.GoldHighlight,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MoonColors.GoldHighlight)
                        }
                    }
                }
            }
        } else {
            items(filteredGoals, key = { it.id }) { goal ->
                val animFrac by animateFloatAsState(
                    targetValue = (goal.progressPercent / 100f).coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "goalRing"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MoonColors.CardSurface)
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(24.dp))
                        .bounceClick { selectedGoal = goal }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Left Circular Gauge Ring around Icon
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(56.dp)
                        ) {
                            val cRing = MoonColors.GoldHighlight
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(color = cRing.copy(alpha = 0.16f), style = Stroke(width = 4f))
                                drawArc(
                                    color = cRing,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animFrac,
                                    useCenter = false,
                                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                                )
                            }
                            GoldGlyph(slug = goal.emblemSlug, size = 36.dp)
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goal.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unit} • " +
                                    stringResource(R.string.goals_daily_pace, goal.dailyPace.toString(), goal.unit),
                                fontSize = 12.sp,
                                color = MoonColors.TextSecondary
                            )
                        }

                        // 1-Tap Quick Boost Pill (+pace)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MoonColors.GoldHighlight.copy(alpha = 0.14f))
                                .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                                .bounceClick {
                                    burstKey += 1
                                    onAddGoalProgress(goal, goal.dailyPace.toDouble())
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "+${goal.dailyPace}",
                                color = MoonColors.GoldHighlight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // Bottom laser progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MoonColors.InputSurface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animFrac.coerceAtLeast(0.03f))
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MoonColors.BronzeGold, MoonColors.GoldHighlight)
                                    )
                                )
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(112.dp)) }
    }

    // Real Interactive Calendar Sheet for Goals!
    if (showCalendarSheet) {
        MoonCalendarSheet(
            initialDate = selectedCalendarDate,
            markedDatesIso = goalDeadlineDates,
            onSelectDate = { picked -> selectedCalendarDate = picked },
            onDismiss = { showCalendarSheet = false }
        )
    }

    if (showCreateSheet) {
        AddGoalBottomSheet(
            langTag = lang,
            onDismiss = { showCreateSheet = false },
            onSave = { title, target, unit, slug, days ->
                onCreateGoal(title, target, unit, slug, days)
                showCreateSheet = false
            }
        )
    }

    selectedGoal?.let { liveGoal ->
        val currentGoal = goals.firstOrNull { it.id == liveGoal.id } ?: liveGoal
        GoalDetailBottomSheet(
            goal = currentGoal,
            langTag = lang,
            onDismiss = { selectedGoal = null },
            onAddProgress = { delta ->
                burstKey += 1
                onAddGoalProgress(currentGoal, delta)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGoalBottomSheet(
    langTag: String,
    onDismiss: () -> Unit,
    onSave: (title: String, target: Double, unit: String, slug: String, days: Int) -> Unit,
) {
    var title by remember {
        mutableStateOf(
            when {
                langTag.startsWith("ru") -> "Чтение книг"
                langTag.startsWith("en") -> "Read books"
                else -> "Kitob o‘qish"
            }
        )
    }
    var selectedIcon by remember { mutableStateOf("reading") }
    var totalStr by remember { mutableStateOf("1000") }
    var unitStr by remember {
        mutableStateOf(
            when {
                langTag.startsWith("ru") -> "стр"
                langTag.startsWith("en") -> "pages"
                else -> "bet"
            }
        )
    }
    var durationDays by remember { mutableIntStateOf(365) }
    var showAllIcons by remember { mutableStateOf(false) }
    var showDeadlineCalendar by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val targetVal = totalStr.toDoubleOrNull() ?: 1000.0
    val dailyPace = ceil(targetVal / durationDays.coerceAtLeast(1)).toInt().coerceAtLeast(1)
    val deadline = today.plusDays(durationDays.toLong())

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MoonColors.CardSurface,
        contentColor = MoonColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        if (showAllIcons) {
            IconLibraryPickerContent(
                langTag = langTag,
                onPick = {
                    selectedIcon = it
                    showAllIcons = false
                },
                onBack = { showAllIcons = false }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.goals_new),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )

                DarkCapsuleInput(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "1000 bet kitob"
                )

                Row {
                    Text(
                        text = if (langTag.startsWith("ru")) "Иконка: " else if (langTag.startsWith("en")) "Icon: " else "Ikonka: ",
                        color = MoonColors.TextSecondary,
                        fontSize = 15.sp
                    )
                    Text(
                        text = findGoldIcon(selectedIcon).label(langTag),
                        color = MoonColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("reading", "study", "audio", "finance").forEach { slug ->
                        EmblemBadge(
                            slug = slug,
                            size = 58.dp,
                            selected = selectedIcon == slug,
                            onClick = { selectedIcon = slug }
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(18.dp))
                            .clickable { showAllIcons = true }
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = MoonColors.TextPrimary, modifier = Modifier.size(20.dp))
                        Text(if (langTag.startsWith("ru")) "Все" else if (langTag.startsWith("en")) "All" else "Hammasi", fontSize = 10.sp, color = MoonColors.TextPrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.goals_total_label), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MoonColors.TextPrimary)
                        DarkCapsuleInput(
                            value = totalStr,
                            onValueChange = { totalStr = it.filter(Char::isDigit) },
                            placeholder = "1000"
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.goals_unit_label), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MoonColors.TextPrimary)
                        DarkCapsuleInput(
                            value = unitStr,
                            onValueChange = { unitStr = it },
                            placeholder = "bet"
                        )
                    }
                }

                val periods = listOf(
                    30 to R.string.goals_period_1m,
                    90 to R.string.goals_period_3m,
                    180 to R.string.goals_period_6m,
                    365 to R.string.goals_period_1y
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    periods.forEach { (days, labelRes) ->
                        val active = durationDays == days
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) MoonColors.GoldHighlight else Color.Transparent)
                                .border(1.dp, if (active) MoonColors.GoldHighlight else MoonColors.BronzeBorder, RoundedCornerShape(14.dp))
                                .bounceClick { durationDays = days }
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (active) MoonColors.OnAccent else MoonColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // CLICKABLE Muddat capsule — opens real MoonCalendarSheet!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MoonColors.InputSurface)
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(16.dp))
                        .bounceClick { showDeadlineCalendar = true }
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (langTag.startsWith("ru")) "Срок" else if (langTag.startsWith("en")) "Deadline" else "Muddat",
                        color = MoonColors.TextSecondary,
                        fontSize = 15.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatUzDate(deadline, langTag),
                            color = MoonColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MoonColors.GoldHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.goals_daily_pace, dailyPace.toString(), unitStr),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.GoldHighlight,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Button(
                    onClick = {
                        if (title.isNotBlank() && targetVal > 0.0) {
                            onSave(title, targetVal, unitStr, selectedIcon, durationDays)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonColors.GoldHighlight,
                        contentColor = MoonColors.OnAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(stringResource(R.string.action_save), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showDeadlineCalendar) {
        MoonCalendarSheet(
            initialDate = deadline,
            minDate = today.plusDays(1),
            onSelectDate = { picked ->
                val diff = ChronoUnit.DAYS.between(today, picked).toInt().coerceAtLeast(1)
                durationDays = diff
            },
            onDismiss = { showDeadlineCalendar = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDetailBottomSheet(
    goal: GoalItem,
    langTag: String,
    onDismiss: () -> Unit,
    onAddProgress: (Double) -> Unit,
) {
    var step by remember { mutableIntStateOf(goal.dailyPace.coerceAtLeast(1)) }

    val start = runCatching { LocalDate.parse(goal.startDateIso) }.getOrDefault(LocalDate.now())
    val deadline = runCatching { LocalDate.parse(goal.targetDateIso) }.getOrDefault(LocalDate.now().plusDays(365))
    val today = LocalDate.now()
    val elapsedDays = ChronoUnit.DAYS.between(start, today).coerceAtLeast(1)
    val remainingDays = ChronoUnit.DAYS.between(today, deadline).coerceAtLeast(0)
    val planPercent = ((elapsedDays.toDouble() / goal.durationDays.coerceAtLeast(1)) * 100)
        .toInt().coerceIn(0, 100)

    val dailyActualRate = (goal.currentValue / elapsedDays).takeIf { it > 0.05 } ?: goal.dailyPace.toDouble()
    val daysNeeded = ceil((goal.targetValue - goal.currentValue).coerceAtLeast(0.0) / dailyActualRate).toLong()
    val projectedEnd = today.plusDays(daysNeeded)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MoonColors.CardSurface,
        contentColor = MoonColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(goal.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MoonColors.TextPrimary)
                    Text(
                        "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unit}",
                        fontSize = 18.sp,
                        color = MoonColors.TextSecondary
                    )
                }
                GoldGlyph(slug = goal.emblemSlug, size = 48.dp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.goals_you_percent, goal.progressPercent.toString()),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(MoonColors.InputSurface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((goal.progressPercent / 100f).coerceIn(0.02f, 1f))
                                .clip(CircleShape)
                                .background(MoonColors.GoldHighlight)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ConcentricTargetDisc(modifier = Modifier.size(52.dp))
                }
                Text(
                    stringResource(R.string.goals_plan_percent, planPercent.toString()),
                    fontSize = 15.sp,
                    color = MoonColors.TextSecondary
                )
            }

            DetailStatRow(
                label = if (langTag.startsWith("ru")) "Чтобы успеть в срок" else if (langTag.startsWith("en")) "To stay on track" else "Rejaga yetish uchun",
                value = stringResource(R.string.goals_daily_pace, goal.dailyPace.toString(), goal.unit)
            )
            DetailStatRow(
                label = if (langTag.startsWith("ru")) "Срок" else if (langTag.startsWith("en")) "Deadline" else "Muddat",
                value = "${formatUzDate(deadline, langTag)}, $remainingDays " +
                    if (langTag.startsWith("ru")) "дн." else if (langTag.startsWith("en")) "days left" else "kun qoldi"
            )
            DetailStatRow(
                label = if (langTag.startsWith("ru")) "При текущем темпе" else if (langTag.startsWith("en")) "At this pace" else "Shu tezlikda",
                value = formatUzDate(projectedEnd, langTag)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MoonColors.InputSurface)
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "−",
                        fontSize = 22.sp,
                        color = MoonColors.TextSecondary,
                        modifier = Modifier.clickable { if (step > 1) step -= 1 }
                    )
                    Text(
                        text = "$step",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = "+",
                        fontSize = 22.sp,
                        color = MoonColors.TextPrimary,
                        modifier = Modifier.clickable { step += 1 }
                    )
                }

                Button(
                    onClick = { onAddProgress(step.toDouble()) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonColors.GoldHighlight,
                        contentColor = MoonColors.OnAccent
                    ),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(54.dp)
                ) {
                    Text(
                        text = "+$step ${goal.unit}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DetailStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, color = MoonColors.TextSecondary, fontSize = 16.sp, modifier = Modifier.weight(0.9f))
        Text(
            text = value,
            color = MoonColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1.1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

private fun formatUzDate(date: LocalDate, langTag: String): String {
    val uzMonths = listOf(
        "yanvar", "fevral", "mart", "aprel", "may", "iyun",
        "iyul", "avgust", "sentabr", "oktabr", "noyabr", "dekabr"
    )
    val ruMonths = listOf(
        "янв.", "февр.", "марта", "апр.", "мая", "июня",
        "июля", "авг.", "сент.", "окт.", "нояб.", "дек."
    )
    return when {
        langTag.startsWith("ru") -> "${date.dayOfMonth} ${ruMonths[date.monthValue - 1]} ${date.year}"
        langTag.startsWith("en") -> "${date.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)} ${date.dayOfMonth}, ${date.year}"
        else -> "${date.year}-yil ${date.dayOfMonth}-${uzMonths[date.monthValue - 1]}"
    }
}
