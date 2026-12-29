package com.moonchallenge.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonchallenge.app.R
import com.moonchallenge.app.core.alarm.SmartAlarmScheduler
import com.moonchallenge.app.core.i18n.AppLanguage
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.ui.components.CrossedGeometricLogo
import com.moonchallenge.app.ui.components.DarkCapsuleInput
import com.moonchallenge.app.ui.components.GoldGlyph
import com.moonchallenge.app.ui.components.LiveGyroscopeRings
import com.moonchallenge.app.ui.components.MoonCalendarSheet
import com.moonchallenge.app.ui.components.SimpleTimePickerDialog
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.theme.AppThemeId
import com.moonchallenge.app.ui.theme.MoonColors
import java.time.LocalDate
import java.time.LocalTime

private data class PrayerTimeEntry(val uz: String, val ru: String, val en: String, val time: String)

private val TASHKENT_PRAYERS = listOf(
    PrayerTimeEntry("Bomdod", "Фаджр", "Fajr", "06:22"),
    PrayerTimeEntry("Peshin", "Зухр", "Dhuhr", "12:34"),
    PrayerTimeEntry("Asr", "Аср", "Asr", "15:28"),
    PrayerTimeEntry("Shom", "Магриб", "Maghrib", "17:12"),
    PrayerTimeEntry("Xufton", "Иша", "Isha", "18:36"),
)

private fun nextPrayerIndex(): Int {
    val nowStr = "%02d:%02d".format(LocalTime.now().hour, LocalTime.now().minute)
    val idx = TASHKENT_PRAYERS.indexOfFirst { it.time >= nowStr }
    return if (idx >= 0) idx else 0
}

/**
 * Pilot Telemetry & Wellness Hub (Unusual Magazine Bento Architecture):
 * 1) Split Orbital Passport Card with 60fps Rotating Crest + 3-Pillar Live Telemetry Bar
 * 2) Full-Width Live 5-Prayer Horizon Dock (highlights upcoming prayer in real time!)
 * 3) Asymmetric Dual Action Pods (Breathing Lab + Moon Club Telegram Sync)
 * 4) Smart Wake-Up Alarm Dock + Full-Width Segmented Language Bar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    displayName: String,
    todayFocusMinutes: Int,
    completedChallengesCount: Int,
    telegramLinked: Boolean,
    firstChallengeId: String?,
    activeTheme: AppThemeId,
    hasUpdate: Boolean,
    latestVersionName: String,
    onSelectTheme: (AppThemeId) -> Unit,
    onUpdateName: (String) -> Unit,
    onLinkTelegram: () -> Unit,
    onOpenCommunityChat: () -> Unit,
    onShareDownloadLink: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onOpenBreathing: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val context = LocalContext.current
    val lang = LocaleManager.currentLanguage().tag
    var selectedLanguage by remember { mutableStateOf(LocaleManager.currentLanguage()) }
    var showEditName by remember { mutableStateOf(false) }
    var showPrayerSheet by remember { mutableStateOf(false) }
    var showAlarmPicker by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }

    val activePrayerIdx = remember { nextPrayerIndex() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        if (hasUpdate) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(MoonColors.GoldHighlight, MoonColors.BronzeGold)
                        )
                    )
                    .bounceClick { onDownloadUpdate() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MoonColors.OnAccent)
                Text(
                    text = stringResource(R.string.profile_update_available, latestVersionName),
                    color = MoonColors.OnAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        // 1) Split Orbital Passport Hero Card + 3-Column Live Telemetry Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(MoonColors.HeroCardStart, MoonColors.CardSurface, MoonColors.HeroCardEnd)
                    )
                )
                .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.36f), RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(78.dp)
                ) {
                    LiveGyroscopeRings(modifier = Modifier.fillMaxSize(), speedMultiplier = 0.8f)
                    CrossedGeometricLogo(
                        color = MoonColors.GoldHighlight,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.bounceClick { showEditName = true }
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoonColors.TextPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MoonColors.GoldHighlight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.profile_since),
                        fontSize = 13.sp,
                        color = MoonColors.TextSecondary
                    )
                }

                // Activity Calendar quick button right on Passport!
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MoonColors.CardElevated)
                        .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                        .bounceClick { showCalendarSheet = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MoonColors.GoldHighlight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Embedded 3-Pillar Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MoonColors.InputSurface)
                    .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(18.dp))
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TelemetryStatCell(
                    value = "${todayFocusMinutes}m",
                    label = stringResource(R.string.nav_focus)
                )
                Box(modifier = Modifier.width(1.dp).height(32.dp).background(MoonColors.BronzeBorder))
                TelemetryStatCell(
                    value = "$completedChallengesCount",
                    label = stringResource(R.string.nav_challenge)
                )
                Box(modifier = Modifier.width(1.dp).height(32.dp).background(MoonColors.BronzeBorder))
                TelemetryStatCell(
                    value = if (telegramLinked) "SYNC" else "OFF",
                    label = "Telegram"
                )
            }
        }

        // 1.5) Live 4-Theme Studio Selector Deck (instant 60fps theme switching!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MoonColors.GoldHighlight,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.profile_theme_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                }
                Text(
                    text = activeTheme.title(lang),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.GoldHighlight
                )
            }

            val themeRows = listOf(
                listOf(AppThemeId.EMERALD, AppThemeId.SAPPHIRE),
                listOf(AppThemeId.AURORA, AppThemeId.ARCTIC)
            )
            themeRows.forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowThemes.forEach { themeOption ->
                        val isSelected = themeOption == activeTheme
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) MoonColors.GoldHighlight.copy(alpha = 0.14f)
                                    else MoonColors.InputSurface
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MoonColors.GoldHighlight else MoonColors.BronzeBorder,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .bounceClick { onSelectTheme(themeOption) }
                                .padding(horizontal = 11.dp, vertical = 11.dp)
                        ) {
                            // Live Mini Orbital Swatch Orb
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(themeOption.previewBg)
                                    .border(
                                        1.dp,
                                        themeOption.previewAccent1.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                            ) {
                                Canvas(modifier = Modifier.size(24.dp)) {
                                    drawCircle(
                                        brush = Brush.linearGradient(
                                            listOf(themeOption.previewAccent1, themeOption.previewAccent2)
                                        ),
                                        style = Stroke(width = 5f)
                                    )
                                    drawCircle(
                                        color = themeOption.previewAccent1,
                                        radius = 4f
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = themeOption.title(lang).substringBefore(" "),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MoonColors.TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = themeOption.subtitle(lang),
                                    fontSize = 11.sp,
                                    color = if (isSelected) MoonColors.GoldHighlight else MoonColors.TextSecondary,
                                    maxLines = 1
                                )
                            }

                            if (isSelected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MoonColors.GoldHighlight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MoonColors.OnAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2) Full-Width Live 5-Prayer Horizon Card (unusual panoramic schedule!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(24.dp))
                .bounceClick { showPrayerSheet = true }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldGlyph(slug = "prayer", size = 32.dp)
                    Text(
                        text = stringResource(R.string.profile_prayer_title) + " • Toshkent",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                }
                Text(
                    text = TASHKENT_PRAYERS[activePrayerIdx].time,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.GoldHighlight
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TASHKENT_PRAYERS.forEachIndexed { idx, p ->
                    val isNext = idx == activePrayerIdx
                    val pName = when {
                        lang.startsWith("ru") -> p.ru
                        lang.startsWith("en") -> p.en
                        else -> p.uz
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isNext) MoonColors.GoldHighlight.copy(alpha = 0.16f) else MoonColors.InputSurface)
                            .border(
                                1.dp,
                                if (isNext) MoonColors.GoldHighlight else Color.Transparent,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = pName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNext) MoonColors.GoldHighlight else MoonColors.TextSecondary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = p.time,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoonColors.TextPrimary
                        )
                    }
                }
            }
        }

        // 3) Asymmetric Dual Action Pods: Breathing Lab & Moon Club Telegram
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1.1f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(MoonColors.HeroCardStart, MoonColors.CardSurface)
                        )
                    )
                    .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                    .bounceClick { onOpenBreathing() }
                    .padding(16.dp)
            ) {
                GoldGlyph(slug = "veggie", size = 40.dp)
                Column {
                    Text(
                        text = stringResource(R.string.breathe_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.profile_breathe_sub),
                        fontSize = 12.sp,
                        color = MoonColors.GoldHighlight
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(0.9f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MoonColors.CardSurface)
                    .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(24.dp))
                    .bounceClick { onLinkTelegram() }
                    .padding(16.dp)
            ) {
                CrossedGeometricLogo(
                    color = MoonColors.GoldHighlight,
                    modifier = Modifier.size(38.dp)
                )
                Column {
                    Text(
                        text = "Moon Club",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(
                            if (telegramLinked) R.string.profile_telegram_linked
                            else R.string.profile_link_telegram
                        ),
                        fontSize = 12.sp,
                        color = if (telegramLinked) MoonColors.GoldHighlight else MoonColors.TextSecondary,
                        maxLines = 2
                    )
                }
            }
        }

        // 3.5) Join Official Telegram Community Chat + Share Free App Download Link
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(MoonColors.HeroCardStart, MoonColors.CardSurface)
                    )
                )
                .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.40f), RoundedCornerShape(22.dp))
                .bounceClick { onOpenCommunityChat() }
                .padding(horizontal = 16.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MoonColors.GoldHighlight.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = MoonColors.GoldHighlight,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.profile_community_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.profile_community_sub),
                        fontSize = 12.sp,
                        color = MoonColors.GoldHighlight
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MoonColors.CardElevated)
                    .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(13.dp))
                    .bounceClick { onShareDownloadLink() }
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = null,
                    tint = MoonColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 4) Smart Anti-Snooze Wake-Up Alarm Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(22.dp))
                .bounceClick { showAlarmPicker = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldGlyph(slug = "alarm", size = 36.dp)
                Column {
                    Text(
                        text = stringResource(R.string.alarm_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoonColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.alarm_set_time),
                        fontSize = 12.sp,
                        color = MoonColors.TextSecondary
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoonColors.GoldHighlight.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("06:00", color = MoonColors.GoldHighlight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        // 5) Full-Width Segmented Glass Language Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MoonColors.CardSurface)
                .border(1.dp, MoonColors.BronzeBorder, RoundedCornerShape(20.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AppLanguage.entries.forEach { option ->
                val isSel = selectedLanguage == option
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (isSel) MoonColors.GoldHighlight else Color.Transparent)
                        .bounceClick {
                            selectedLanguage = option
                            LocaleManager.applyLanguage(option)
                        }
                ) {
                    Text(
                        text = option.nativeLabel,
                        fontSize = 13.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) MoonColors.OnAccent else MoonColors.TextSecondary
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.profile_delete_account),
            color = Color(0xFFB86B6B),
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable { onDeleteAccount() }
                .padding(vertical = 6.dp)
        )

        Spacer(modifier = Modifier.height(112.dp))
    }

    if (showCalendarSheet) {
        MoonCalendarSheet(
            initialDate = LocalDate.now(),
            onSelectDate = {},
            onDismiss = { showCalendarSheet = false }
        )
    }

    if (showEditName) {
        var draft by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = MoonColors.CardSurface,
            title = { Text(stringResource(R.string.profile_edit_name), color = MoonColors.TextPrimary) },
            text = {
                DarkCapsuleInput(value = draft, onValueChange = { draft = it }, placeholder = displayName)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft.isNotBlank()) onUpdateName(draft.trim())
                    showEditName = false
                }) {
                    Text(stringResource(R.string.action_save), color = MoonColors.GoldHighlight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text(stringResource(R.string.action_cancel), color = MoonColors.TextSecondary)
                }
            }
        )
    }

    if (showPrayerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrayerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MoonColors.CardSurface,
            contentColor = MoonColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.profile_prayer_title)} (Toshkent)",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MoonColors.TextPrimary
                )
                TASHKENT_PRAYERS.forEach { entry ->
                    val pName = when {
                        lang.startsWith("ru") -> entry.ru
                        lang.startsWith("en") -> entry.en
                        else -> entry.uz
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pName, fontSize = 18.sp, color = MoonColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Text(entry.time, fontSize = 18.sp, color = MoonColors.GoldHighlight, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = MoonColors.SubtleDivider)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showAlarmPicker) {
        SimpleTimePickerDialog(
            initial = "06:00",
            onDismiss = { showAlarmPicker = false },
            onConfirm = { picked ->
                val p = picked.split(":")
                SmartAlarmScheduler.scheduleDaily(
                    context = context,
                    hour = p[0].toInt(),
                    minute = p[1].toInt(),
                    challengeId = firstChallengeId ?: "wake_early"
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.alarm_scheduled_toast, picked),
                    Toast.LENGTH_SHORT
                ).show()
                showAlarmPicker = false
            }
        )
    }
}

@Composable
private fun TelemetryStatCell(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MoonColors.GoldHighlight)
        Text(text = label, fontSize = 11.sp, color = MoonColors.TextSecondary)
    }
}
