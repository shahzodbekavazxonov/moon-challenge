package com.moonchallenge.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.ui.theme.MoonColors
import java.time.LocalDate
import java.time.YearMonth

/**
 * Interactive Full-Month Calendar Bottom Sheet with smooth animated month transitions,
 * activity heatmap dots, quick "Bugun" jump, and single-tap date selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoonCalendarSheet(
    initialDate: LocalDate,
    markedDatesIso: Set<String> = emptySet(),
    minDate: LocalDate? = null,
    titleOverride: String? = null,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = LocaleManager.currentLanguage().tag
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var pickedDate by remember { mutableStateOf(initialDate) }
    val today = remember { LocalDate.now() }

    val weekdayHeaders = remember(lang) {
        when {
            lang.startsWith("ru") -> listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
            lang.startsWith("en") -> listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
            else -> listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Title + "Bugun" quick jump chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleOverride ?: when {
                        lang.startsWith("ru") -> "Календарь"
                        lang.startsWith("en") -> "Calendar"
                        else -> "Taqvim"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoonColors.GoldHighlight.copy(alpha = 0.14f))
                        .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .bounceClick {
                            val target = if (minDate != null && today.isBefore(minDate)) minDate else today
                            visibleMonth = YearMonth.from(target)
                            pickedDate = target
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = when {
                            lang.startsWith("ru") -> "Сегодня"
                            lang.startsWith("en") -> "Today"
                            else -> "Bugun"
                        },
                        color = MoonColors.GoldHighlight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Month navigation header (< Dekabr 2026 >)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MoonColors.InputSurface)
                    .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MoonColors.TextPrimary)
                }
                Text(
                    text = monthYearTitle(visibleMonth, lang),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MoonColors.TextPrimary)
                }
            }

            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { wd ->
                    Text(
                        text = wd,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MoonColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Animated Month Grid
            AnimatedContent(
                targetState = visibleMonth,
                transitionSpec = {
                    if (targetState > initialState) {
                        (fadeIn() + slideInHorizontally { it / 4 }) togetherWith
                            (fadeOut() + slideOutHorizontally { -it / 4 })
                    } else {
                        (fadeIn() + slideInHorizontally { -it / 4 }) togetherWith
                            (fadeOut() + slideOutHorizontally { it / 4 })
                    }
                },
                label = "calendarMonth"
            ) { ym ->
                val firstDayOffset = ym.atDay(1).dayOfWeek.value - 1 // 0=Mon..6=Sun
                val daysInMonth = ym.lengthOfMonth()
                val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
                val rows = totalCells / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = ym.atDay(dayNum)
                                    val isDisabled = minDate != null && cellDate.isBefore(minDate)
                                    val isSelected = cellDate == pickedDate
                                    val isToday = cellDate == today
                                    val hasActivity = markedDatesIso.contains(cellDate.toString())

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(
                                                when {
                                                    isSelected -> MoonColors.GoldHighlight
                                                    isToday -> MoonColors.GoldHighlight.copy(alpha = 0.14f)
                                                    else -> MoonColors.CardElevated.copy(alpha = 0.55f)
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = when {
                                                    isSelected -> MoonColors.GoldHighlight
                                                    isToday -> MoonColors.GoldHighlight.copy(alpha = 0.45f)
                                                    else -> Color.Transparent
                                                },
                                                shape = RoundedCornerShape(13.dp)
                                            )
                                            .bounceClick(enabled = !isDisabled) {
                                                pickedDate = cellDate
                                            }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                fontSize = 15.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isDisabled -> MoonColors.TextMuted.copy(alpha = 0.4f)
                                                    isSelected -> MoonColors.OnAccent
                                                    isToday -> MoonColors.GoldHighlight
                                                    else -> MoonColors.TextPrimary
                                                }
                                            )
                                            if (hasActivity) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MoonColors.OnAccent
                                                            else MoonColors.GoldHighlight
                                                        )
                                                )
                                            }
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

            // Confirm selection button
            Button(
                onClick = {
                    onSelectDate(pickedDate)
                    onDismiss()
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoonColors.GoldHighlight,
                    contentColor = MoonColors.OnAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        lang.startsWith("ru") -> "Выбрать дату"
                        lang.startsWith("en") -> "Select date"
                        else -> "Sanani tanlash"
                    } + " (${pickedDate.dayOfMonth}.${"%02d".format(pickedDate.monthValue)})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private fun monthYearTitle(ym: YearMonth, langTag: String): String {
    val uz = listOf(
        "Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun",
        "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr"
    )
    val ru = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )
    val en = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val name = when {
        langTag.startsWith("ru") -> ru[ym.monthValue - 1]
        langTag.startsWith("en") -> en[ym.monthValue - 1]
        else -> uz[ym.monthValue - 1]
    }
    return "$name ${ym.year}"
}
