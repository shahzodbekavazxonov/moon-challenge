package com.moonchallenge.app.core.storage

import android.content.Context

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("moon_session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("jwt_token", null)
        set(value) {
            prefs.edit().putString("jwt_token", value).commit()
        }

    var displayName: String?
        get() = prefs.getString("display_name", null)
        set(value) {
            prefs.edit().putString("display_name", value).commit()
        }

    var cachedTasksJson: String?
        get() = prefs.getString("cached_tasks", null)
        set(value) {
            prefs.edit().putString("cached_tasks", value).commit()
        }

    var cachedChallengesJson: String?
        get() = prefs.getString("cached_challenges", null)
        set(value) {
            prefs.edit().putString("cached_challenges", value).commit()
        }

    var cachedGoalsJson: String?
        get() = prefs.getString("cached_goals", null)
        set(value) {
            prefs.edit().putString("cached_goals", value).commit()
        }

    var focusEndTimeMs: Long
        get() = prefs.getLong("focus_end_time_ms", 0L)
        set(value) {
            prefs.edit().putLong("focus_end_time_ms", value).commit()
        }

    var focusTotalMinutes: Int
        get() = prefs.getInt("focus_total_minutes", 25)
        set(value) {
            prefs.edit().putInt("focus_total_minutes", value).commit()
        }

    var todayFocusMinutes: Int
        get() = prefs.getInt("today_focus_minutes", 0)
        set(value) {
            prefs.edit().putInt("today_focus_minutes", value).commit()
        }

    var activeFocusTaskTitle: String?
        get() = prefs.getString("active_focus_task", null)
        set(value) {
            prefs.edit().putString("active_focus_task", value).commit()
        }

    var blockedAppsJson: String?
        get() = prefs.getString("blocked_apps_json", null)
        set(value) {
            prefs.edit().putString("blocked_apps_json", value).commit()
        }

    var appThemeId: String
        get() = prefs.getString("app_theme_id", "emerald") ?: "emerald"
        set(value) {
            prefs.edit().putString("app_theme_id", value).commit()
        }

    fun clear() {
        prefs.edit().clear().commit()
    }
}
