package com.moonchallenge.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moonchallenge.app.core.share.ShareCardGenerator
import com.moonchallenge.app.core.storage.SessionStore
import com.moonchallenge.app.ui.MoonViewModel
import com.moonchallenge.app.ui.components.AddTaskBottomSheet
import com.moonchallenge.app.ui.components.MoonCosmicBackground
import com.moonchallenge.app.ui.components.bounceClick
import com.moonchallenge.app.ui.screens.BreathingScreen
import com.moonchallenge.app.ui.screens.ChallengeScreen
import com.moonchallenge.app.ui.screens.FocusScreen
import com.moonchallenge.app.ui.screens.GoalsScreen
import com.moonchallenge.app.ui.screens.ProfileScreen
import com.moonchallenge.app.ui.screens.TodayScreen
import com.moonchallenge.app.ui.theme.AppThemeId
import com.moonchallenge.app.ui.theme.MoonChallengeTheme
import com.moonchallenge.app.ui.theme.MoonColors

private enum class MainTab(val labelRes: Int, val icon: ImageVector) {
    TODAY(R.string.nav_today, Icons.Outlined.DateRange),
    FOCUS(R.string.nav_focus, Icons.Outlined.Timer),
    GOALS(R.string.nav_goals, Icons.Outlined.TrackChanges),
    CHALLENGE(R.string.nav_challenge, Icons.Outlined.Nightlight),
    PROFILE(R.string.nav_profile, Icons.Outlined.Person),
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        MoonColors.applyTheme(AppThemeId.fromId(SessionStore(this).appThemeId))
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoonChallengeTheme {
                MoonChallengeRoot()
            }
        }
    }
}

@Composable
private fun MoonChallengeRoot(vm: MoonViewModel = viewModel()) {
    val uiState by vm.state.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val isLight = MoonColors.IsLight

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = isLight
        controller.isAppearanceLightNavigationBars = isLight
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var showBreathing by remember { mutableStateOf(false) }

    val focusableTitles = remember(uiState.tasks, uiState.challenges) {
        (uiState.tasks.map { it.title } + uiState.challenges.map { it.title }).distinct()
    }

    MoonCosmicBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (!showBreathing) {
                    SlidingLiquidBottomDock(
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
                if (showBreathing) {
                    BreathingScreen(onBack = { showBreathing = false })
                } else {
                    // 60fps silky scale + cross-fade screen choreography
                    AnimatedContent(
                        targetState = MainTab.entries[selectedTab],
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                                (fadeOut(tween(160)) + scaleOut(targetScale = 1.02f, animationSpec = tween(160)))
                        },
                        label = "tabChoreography"
                    ) { tab ->
                        when (tab) {
                            MainTab.TODAY -> TodayScreen(
                                displayName = uiState.displayName,
                                tasks = uiState.tasks,
                                onToggleTaskDone = { id, dateIso -> vm.toggleTaskDone(id, dateIso) },
                                onQuickAddTask = { title, slug, time ->
                                    vm.addTask(title, slug, time, listOf(1, 2, 3, 4, 5, 6, 7))
                                },
                                onOpenAddTask = { showAddTaskSheet = true },
                                onOpenFocusForTask = { taskTitle ->
                                    vm.setFocusTarget(taskTitle)
                                    selectedTab = MainTab.FOCUS.ordinal
                                },
                                onOpenProfile = { selectedTab = MainTab.PROFILE.ordinal }
                            )

                            MainTab.FOCUS -> FocusScreen(
                                availableTaskTitles = focusableTitles,
                                selectedTaskTitle = uiState.activeFocusTaskTitle,
                                onSelectTaskTitle = { vm.setFocusTarget(it) },
                                onCompletedMinutes = { mins -> vm.recordFocusMinutes(mins) }
                            )

                            MainTab.GOALS -> GoalsScreen(
                                goals = uiState.goals,
                                onCreateGoal = { title, target, unit, slug, days ->
                                    vm.createGoal(title, target, unit, slug, days)
                                },
                                onAddGoalProgress = { goal, delta ->
                                    vm.addGoalProgress(goal, delta)
                                }
                            )

                            MainTab.CHALLENGE -> ChallengeScreen(
                                challenges = uiState.challenges,
                                onCreateChallenge = { title, days, slug ->
                                    vm.createChallenge(title, days, slug)
                                },
                                onRenameChallenge = { id, newTitle ->
                                    vm.renameChallenge(id, newTitle)
                                },
                                onCheckInToday = { active -> vm.checkIn(active.id) },
                                onOpenCommunityChat = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(uiState.communityChatUrl))
                                    )
                                },
                                onShare = { active ->
                                    ShareCardGenerator.shareChallengeCard(
                                        context = context,
                                        challenge = active,
                                        userName = uiState.displayName
                                    )
                                }
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                displayName = uiState.displayName,
                                todayFocusMinutes = uiState.todayFocusMinutes,
                                completedChallengesCount = uiState.challenges.count { it.completedDays > 0 },
                                telegramLinked = uiState.telegramLinked,
                                firstChallengeId = uiState.challenges.firstOrNull()?.id,
                                activeTheme = uiState.activeTheme,
                                hasUpdate = uiState.latestVersionCode > BuildConfig.VERSION_CODE,
                                latestVersionName = uiState.latestVersionName,
                                onSelectTheme = { vm.selectTheme(it) },
                                onUpdateName = { vm.updateDisplayName(it) },
                                onLinkTelegram = { vm.requestTelegramLinkCode() },
                                onOpenCommunityChat = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(uiState.communityChatUrl))
                                    )
                                },
                                onShareDownloadLink = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Moon Challenge — kunlik odat, maqsad va fokus ilovasi!\n" +
                                                "📲 Yuklab olish: ${uiState.downloadLandingUrl}\n" +
                                                "🤖 Bot: https://t.me/moon_challengebot"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Moon Challenge"))
                                },
                                onDownloadUpdate = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(uiState.latestApkUrl))
                                    )
                                },
                                onOpenBreathing = { showBreathing = true },
                                onDeleteAccount = { vm.deleteAccount() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskSheet) {
        AddTaskBottomSheet(
            onDismiss = { showAddTaskSheet = false },
            onSaveTask = { title, slug, time, days ->
                vm.addTask(title, slug, time, days)
            },
            onAddPrayerTimes = {
                listOf(
                    "Bomdod" to "06:22",
                    "Peshin" to "12:34",
                    "Asr" to "15:28",
                    "Shom" to "17:12",
                    "Xufton" to "18:36"
                ).reversed().forEach { (pName, pTime) ->
                    vm.addTask(pName, "prayer", pTime, listOf(1, 2, 3, 4, 5, 6, 7))
                }
            }
        )
    }

    uiState.telegramLinkCode?.let { code ->
        AlertDialog(
            onDismissRequest = { vm.dismissTelegramLinkCode() },
            containerColor = MoonColors.CardSurface,
            title = { Text(stringResource(R.string.profile_link_telegram), color = MoonColors.TextPrimary) },
            text = { Text("@moon_challengebot", color = MoonColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val uri = Uri.parse("https://t.me/moon_challengebot?start=link_$code")
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    vm.dismissTelegramLinkCode()
                }) {
                    Text(
                        stringResource(R.string.action_open_telegram),
                        color = MoonColors.GoldHighlight,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissTelegramLinkCode() }) {
                    Text(stringResource(R.string.action_cancel), color = MoonColors.TextSecondary)
                }
            }
        )
    }
}

/**
 * 60fps Spring-Sliding Liquid Glass Bottom Dock with gliding active capsule & laser dot.
 */
@Composable
private fun SlidingLiquidBottomDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (MoonColors.IsLight) 16.dp else 24.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = if (MoonColors.IsLight) Color(0x330F172A) else Color.Black
                )
                .clip(RoundedCornerShape(26.dp))
                .background(MoonColors.DockSurface)
                .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                .padding(6.dp)
        ) {
            val tabCount = MainTab.entries.size
            val slotWidth = maxWidth / tabCount
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dockSlide"
            )

            // Gliding Liquid Theme Highlight Capsule (no top line colliding with icons!)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MoonColors.GoldHighlight.copy(alpha = 0.24f),
                                MoonColors.BronzeGold.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .border(1.dp, MoonColors.GoldHighlight.copy(alpha = 0.50f), RoundedCornerShape(20.dp))
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .bounceClick(scaleDown = 0.88f) { onSelect(index) }
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (isSelected) MoonColors.GoldHighlight else MoonColors.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MoonColors.TextPrimary else MoonColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
