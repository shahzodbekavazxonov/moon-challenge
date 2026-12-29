package com.moonchallenge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.ui.theme.MoonColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTaskBottomSheet(
    onDismiss: () -> Unit,
    onSaveTask: (title: String, iconSlug: String, time: String?, repeatDays: List<Int>) -> Unit,
    onAddPrayerTimes: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lang = LocaleManager.currentLanguage().tag

    var title by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("target") }
    var scheduledTime by remember { mutableStateOf<String?>(null) }
    var selectedDays by remember { mutableStateOf(listOf(1, 2, 3, 4, 5, 6, 7)) }
    var showAllIcons by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val quickIcons = remember(selectedIcon) {
        val defaults = listOf("target", "reading", "running", "english")
        if (defaults.contains(selectedIcon)) defaults
        else listOf(selectedIcon) + defaults.take(3)
    }

    val weekdayLabels = when {
        lang.startsWith("ru") -> listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        lang.startsWith("en") -> listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
        else -> listOf("Du", "Se", "Cho", "Pa", "Ju", "Sha", "Ya")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MoonColors.CardSurface,
        contentColor = MoonColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        if (showAllIcons) {
            IconLibraryPickerContent(
                langTag = lang,
                onPick = { slug ->
                    selectedIcon = slug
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = when {
                        lang.startsWith("ru") -> "Добавить задачу"
                        lang.startsWith("en") -> "Add task"
                        else -> "Vazifa qo‘shish"
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )

                // Nomi field
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            lang.startsWith("ru") -> "Название"
                            lang.startsWith("en") -> "Name"
                            else -> "Nomi"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MoonColors.TextPrimary
                    )
                    DarkCapsuleInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = when {
                            lang.startsWith("ru") -> "Например: Позвонить маме"
                            lang.startsWith("en") -> "E.g., Call mom"
                            else -> "Masalan: Onamga qo‘ng‘iroq"
                        }
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val suggestions = when {
                            lang.startsWith("ru") -> listOf("Позвонить маме" to "phone", "10 стр. книги" to "reading", "Спортзал" to "sport")
                            lang.startsWith("en") -> listOf("Call mom" to "phone", "Read 10 pages" to "reading", "Gym workout" to "sport")
                            else -> listOf("Onamga qo‘ng‘iroq" to "phone", "10 bet kitob" to "reading", "Sport zal" to "sport")
                        }
                        suggestions.forEach { (label, slug) ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, MoonColors.BronzeBorder, CircleShape)
                                    .clickable {
                                        title = label
                                        selectedIcon = slug
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(label, color = MoonColors.TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Ikonka row
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row {
                        Text(
                            text = when {
                                lang.startsWith("ru") -> "Иконка: "
                                lang.startsWith("en") -> "Icon: "
                                else -> "Ikonka: "
                            },
                            color = MoonColors.TextSecondary,
                            fontSize = 15.sp
                        )
                        Text(
                            text = findGoldIcon(selectedIcon).label(lang),
                            color = MoonColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickIcons.forEach { slug ->
                            EmblemBadge(
                                slug = slug,
                                size = 60.dp,
                                selected = selectedIcon == slug,
                                onClick = { selectedIcon = slug }
                            )
                        }

                        // "Hammasi" tile
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(18.dp))
                                .clickable { showAllIcons = true }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = MoonColors.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = when {
                                    lang.startsWith("ru") -> "Все"
                                    lang.startsWith("en") -> "All"
                                    else -> "Hammasi"
                                },
                                fontSize = 10.sp,
                                color = MoonColors.TextPrimary
                            )
                        }
                    }
                }

                // Eslatma vaqti
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            lang.startsWith("ru") -> "Время напоминания"
                            lang.startsWith("en") -> "Reminder time"
                            else -> "Eslatma vaqti"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.mediumWeight(),
                        color = MoonColors.TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MoonColors.CardElevated)
                            .clickable { showTimePicker = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = scheduledTime ?: when {
                                lang.startsWith("ru") -> "Указать время"
                                lang.startsWith("en") -> "Set time"
                                else -> "Vaqt qo‘yish"
                            },
                            color = if (scheduledTime != null) MoonColors.TextPrimary else MoonColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }

                // Takrorlanadigan kunlar
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                lang.startsWith("ru") -> "Дни повторения"
                                lang.startsWith("en") -> "Repeat days"
                                else -> "Takrorlanadigan kunlar"
                            },
                            fontSize = 16.sp,
                            color = MoonColors.TextPrimary
                        )
                        Text(
                            text = if (selectedDays.size == 7) {
                                when {
                                    lang.startsWith("ru") -> "Каждый день"
                                    lang.startsWith("en") -> "Every day"
                                    else -> "Har kuni"
                                }
                            } else "${selectedDays.size}/7",
                            fontSize = 15.sp,
                            color = MoonColors.TextSecondary,
                            modifier = Modifier.clickable {
                                selectedDays = listOf(1, 2, 3, 4, 5, 6, 7)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekdayLabels.forEachIndexed { idx, label ->
                            val dayNum = idx + 1
                            val active = selectedDays.contains(dayNum)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) MoonColors.GoldHighlight else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (active) MoonColors.GoldHighlight else MoonColors.BronzeBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedDays = if (active && selectedDays.size > 1) {
                                            selectedDays - dayNum
                                        } else {
                                            (selectedDays + dayNum).distinct().sorted()
                                        }
                                    }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MoonColors.OnAccent else MoonColors.TextPrimary
                                )
                            }
                        }
                    }
                }

                // Saqlash button
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveTask(title, selectedIcon, scheduledTime, selectedDays)
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonColors.GoldHighlight,
                        contentColor = MoonColors.OnAccent,
                        disabledContainerColor = MoonColors.CardElevated,
                        disabledContentColor = MoonColors.TextMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = when {
                            lang.startsWith("ru") -> "Сохранить"
                            lang.startsWith("en") -> "Save"
                            else -> "Saqlash"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Namoz vaqtlari quick shortcut
                Text(
                    text = when {
                        lang.startsWith("ru") -> "Времена намаза"
                        lang.startsWith("en") -> "Prayer times"
                        else -> "Namoz vaqtlari"
                    },
                    color = MoonColors.TextSecondary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onAddPrayerTimes()
                            onDismiss()
                        }
                        .padding(vertical = 6.dp)
                )
            }
        }
    }

    if (showTimePicker) {
        SimpleTimePickerDialog(
            initial = scheduledTime ?: "09:00",
            onDismiss = { showTimePicker = false },
            onConfirm = { picked ->
                scheduledTime = picked
                showTimePicker = false
            }
        )
    }
}

private fun FontWeight.Companion.mediumWeight(): FontWeight = FontWeight.Medium

@Composable
fun IconLibraryPickerContent(
    langTag: String,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) GOLD_ICON_CATALOG
        else GOLD_ICON_CATALOG.filter {
            it.uzLabel.contains(query, true) ||
                it.ruLabel.contains(query, true) ||
                it.enLabel.contains(query, true) ||
                it.keywords.contains(query, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = when {
                langTag.startsWith("ru") -> "Выбрать иконку"
                langTag.startsWith("en") -> "Choose icon"
                else -> "Ikonka tanlash"
            },
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MoonColors.TextPrimary
        )

        DarkCapsuleInput(
            value = query,
            onValueChange = { query = it },
            placeholder = when {
                langTag.startsWith("ru") -> "плавание, книга, намаз"
                langTag.startsWith("en") -> "swim, book, prayer"
                else -> "suzish, kitob, namoz"
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
        ) {
            items(filtered, key = { it.slug }) { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPick(item.slug) }
                        .padding(vertical = 6.dp)
                ) {
                    GoldGlyph(slug = item.slug, size = 48.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.label(langTag),
                        fontSize = 12.sp,
                        color = MoonColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        Text(
            text = when {
                langTag.startsWith("ru") -> "Назад"
                langTag.startsWith("en") -> "Back"
                else -> "Orqaga"
            },
            fontSize = 17.sp,
            color = MoonColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 12.dp)
        )
    }
}

@Composable
fun DarkCapsuleInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .background(MoonColors.InputSurface)
            .border(1.dp, MoonColors.BronzeBorder, CircleShape)
            .padding(horizontal = 20.dp)
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, color = MoonColors.TextMuted, fontSize = 16.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(MoonColors.TextPrimary),
            textStyle = TextStyle(color = MoonColors.TextPrimary, fontSize = 16.sp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SimpleTimePickerDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val parts = initial.split(":")
    var hour by remember { mutableIntStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 9) }
    var minute by remember { mutableIntStateOf(parts.getOrNull(1)?.toIntOrNull() ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoonColors.CardElevated,
        title = { Text("%02d:%02d".format(hour, minute), color = MoonColors.TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("▲", color = MoonColors.TextPrimary, fontSize = 20.sp) }
                    Text("%02d".format(hour), color = MoonColors.GoldHighlight, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("▼", color = MoonColors.TextPrimary, fontSize = 20.sp) }
                }
                Text(":", color = MoonColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("▲", color = MoonColors.TextPrimary, fontSize = 20.sp) }
                    Text("%02d".format(minute), color = MoonColors.GoldHighlight, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("▼", color = MoonColors.TextPrimary, fontSize = 20.sp) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm("%02d:%02d".format(hour, minute)) }) {
                Text("OK", color = MoonColors.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("×", color = MoonColors.TextSecondary)
            }
        }
    )
}
