package com.moonchallenge.app.core.model

import kotlinx.serialization.Serializable

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val iconSlug: String = "target",
    val scheduledTime: String? = null,
    val repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // 1=Mon..7=Sun
    val completedDates: List<String> = emptyList(), // YYYY-MM-DD
) {
    fun isDoneOn(dateIso: String): Boolean = completedDates.contains(dateIso)
}

@Serializable
data class ChallengeItem(
    val id: String,
    val title: String,
    val durationDays: Int = 30,
    val completedDays: Int = 0,
    val scheduledTime: String? = null,
    val emblemSlug: String = "reading",
    val shieldsRemaining: Int = 2,
    val doneToday: Boolean = false,
    val isGroup: Boolean = false,
    val inviteCode: String? = null,
    val checkedDayNumbers: List<Int> = emptyList(),
) {
    val progressFraction: Float
        get() = if (durationDays <= 0) 0f else (completedDays.toFloat() / durationDays).coerceIn(0f, 1f)

    val daysLeft: Int
        get() = (durationDays - completedDays).coerceAtLeast(0)
}

@Serializable
data class GoalItem(
    val id: String,
    val title: String,
    val currentValue: Double = 0.0,
    val targetValue: Double = 1000.0,
    val unit: String = "bet",
    val emblemSlug: String = "reading",
    val durationDays: Int = 365,
    val startDateIso: String = "2026-12-28",
    val targetDateIso: String = "2027-12-28",
) {
    val progressPercent: Int
        get() = if (targetValue <= 0.0) 0 else ((currentValue / targetValue) * 100).toInt().coerceIn(0, 100)

    val dailyPace: Int
        get() = kotlin.math.ceil(targetValue / durationDays.coerceAtLeast(1)).toInt().coerceAtLeast(1)
}

@Serializable
data class FocusSessionRecord(
    val dateIso: String,
    val minutes: Int,
    val taskTitle: String,
)

@Serializable
data class BlockedAppRule(
    val packageName: String,
    val appLabel: String,
    val enabledDuringFocus: Boolean = true,
    val dailyLimitMinutes: Int? = null,
)

@Serializable
data class SyncEventDto(
    val type: String,
    val eventId: String,
    val timestamp: String,
)
