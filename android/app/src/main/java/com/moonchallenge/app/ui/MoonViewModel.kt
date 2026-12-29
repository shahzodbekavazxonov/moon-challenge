package com.moonchallenge.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moonchallenge.app.BuildConfig
import com.moonchallenge.app.core.i18n.LocaleManager
import com.moonchallenge.app.core.model.ChallengeItem
import com.moonchallenge.app.core.model.GoalItem
import com.moonchallenge.app.core.model.TaskItem
import com.moonchallenge.app.core.network.MoonApiClient
import com.moonchallenge.app.core.network.RealtimeSyncClient
import com.moonchallenge.app.core.storage.SessionStore
import com.moonchallenge.app.ui.theme.AppThemeId
import com.moonchallenge.app.ui.theme.MoonColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.util.TimeZone
import java.util.UUID

data class MoonUiState(
    val isLoading: Boolean = false,
    val displayName: String = "Foydalanuvchi",
    val tasks: List<TaskItem> = emptyList(),
    val challenges: List<ChallengeItem> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val activeFocusTaskTitle: String? = null,
    val activeTheme: AppThemeId = AppThemeId.EMERALD,
    val telegramLinked: Boolean = false,
    val telegramLinkCode: String? = null,
    val communityChatUrl: String = "https://t.me/+uRO6QmM_k3hhYTZi",
    val downloadLandingUrl: String = "https://moon-challenge-api.uzbking2118.workers.dev",
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val latestApkUrl: String = "https://moon-challenge-api.uzbking2118.workers.dev/MoonChallenge-release.apk",
    val error: String? = null,
)

private fun JsonElement?.cleanString(): String? {
    if (this == null || this is JsonNull) return null
    val raw = runCatching { this.jsonPrimitive.contentOrNull }.getOrNull() ?: return null
    return raw.takeUnless { it == "null" || it.isBlank() }
}

private fun JsonElement?.cleanInt(default: Int = 0): Int {
    if (this == null || this is JsonNull) return default
    return runCatching { this.jsonPrimitive.intOrNull }.getOrNull() ?: default
}

private fun JsonElement?.cleanDouble(default: Double = 0.0): Double {
    if (this == null || this is JsonNull) return default
    return runCatching { this.jsonPrimitive.doubleOrNull }.getOrNull() ?: default
}

class MoonViewModel(application: Application) : AndroidViewModel(application) {
    private val session = SessionStore(application)
    private val api = MoonApiClient()
    private val realtime = RealtimeSyncClient()
    private val challengeSyncMutex = Mutex()

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<MoonUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { refreshReleaseAndCommunity() }
        viewModelScope.launch { ensureSessionAndSync() }
        viewModelScope.launch {
            realtime.events.collect {
                refreshAll()
            }
        }
    }

    private suspend fun refreshReleaseAndCommunity() {
        api.getPublic("/v1/app-release").onSuccess { res ->
            runCatching {
                val o = api.json.parseToJsonElement(res).jsonObject
                _state.value = _state.value.copy(
                    communityChatUrl = o["communityUrl"].cleanString() ?: _state.value.communityChatUrl,
                    downloadLandingUrl = o["landingUrl"].cleanString() ?: _state.value.downloadLandingUrl,
                    latestVersionCode = o["versionCode"].cleanInt(BuildConfig.VERSION_CODE),
                    latestVersionName = o["versionName"].cleanString() ?: BuildConfig.VERSION_NAME,
                    latestApkUrl = o["downloadUrl"].cleanString() ?: _state.value.latestApkUrl,
                )
            }
        }
    }

    private fun loadInitialState(): MoonUiState {
        val cachedTasks = session.cachedTasksJson?.let {
            runCatching { api.json.decodeFromString<List<TaskItem>>(it) }.getOrNull()
        }.orEmpty()
        val cachedChallenges = session.cachedChallengesJson?.let {
            runCatching { api.json.decodeFromString<List<ChallengeItem>>(it) }.getOrNull()
        }.orEmpty()
        val cachedGoals = session.cachedGoalsJson?.let {
            runCatching { api.json.decodeFromString<List<GoalItem>>(it) }.getOrNull()
        }.orEmpty()
        val savedTheme = AppThemeId.fromId(session.appThemeId)
        MoonColors.applyTheme(savedTheme)
        return MoonUiState(
            isLoading = false,
            displayName = session.displayName ?: "Foydalanuvchi",
            tasks = cachedTasks,
            challenges = cachedChallenges,
            goals = cachedGoals,
            todayFocusMinutes = session.todayFocusMinutes,
            activeFocusTaskTitle = session.activeFocusTaskTitle,
            activeTheme = savedTheme,
        )
    }

    fun selectTheme(theme: AppThemeId) {
        session.appThemeId = theme.id
        MoonColors.applyTheme(theme)
        _state.value = _state.value.copy(activeTheme = theme)
    }

    private fun persistAll(
        tasks: List<TaskItem> = _state.value.tasks,
        challenges: List<ChallengeItem> = _state.value.challenges,
        goals: List<GoalItem> = _state.value.goals,
    ) {
        session.cachedTasksJson = runCatching { api.json.encodeToString(tasks) }.getOrNull()
        session.cachedChallengesJson = runCatching { api.json.encodeToString(challenges) }.getOrNull()
        session.cachedGoalsJson = runCatching { api.json.encodeToString(goals) }.getOrNull()
    }

    private suspend fun ensureSessionAndSync() {
        val existing = session.token
        if (!existing.isNullOrBlank()) {
            realtime.connect(existing)
            refreshAll()
            return
        }

        val locale = LocaleManager.currentLanguage().tag
        val body = buildJsonObject {
            put("displayName", session.displayName ?: "Foydalanuvchi")
            put("locale", locale)
            put("timezone", TimeZone.getDefault().id)
        }.toString()

        api.post("/v1/auth/guest", body)
            .onSuccess { res ->
                val obj = api.json.parseToJsonElement(res).jsonObject
                val token = obj["token"].cleanString() ?: return@onSuccess
                session.token = token
                realtime.connect(token)
                refreshAll()
            }
            .onFailure { err ->
                _state.value = _state.value.copy(isLoading = false, error = err.message)
            }
    }

    fun refreshAll() {
        val token = session.token ?: return
        viewModelScope.launch {
            api.get("/v1/me", token).onSuccess { res ->
                val obj = api.json.parseToJsonElement(res).jsonObject
                val linked = obj["telegramLinked"]?.jsonPrimitive?.contentOrNull?.toBoolean() ?: false
                val name = obj["displayName"].cleanString() ?: _state.value.displayName
                session.displayName = name
                _state.value = _state.value.copy(telegramLinked = linked, displayName = name)
            }

            api.get("/v1/challenges", token).onSuccess { res ->
                val items = api.json.parseToJsonElement(res).jsonObject["items"]?.jsonArray.orEmpty()
                val existingById = _state.value.challenges.associateBy { it.id }
                val mapped = items.mapNotNull { elem ->
                    runCatching {
                        val o = elem.jsonObject
                        val id = o["id"].cleanString() ?: return@runCatching null
                        val prev = existingById[id]
                        val total = o["shields_total"].cleanInt(2)
                        val used = o["shields_used"].cleanInt(0)
                        val completed = o["completed_days"].cleanInt(0)
                        ChallengeItem(
                            id = id,
                            title = o["title"].cleanString().orEmpty(),
                            durationDays = o["duration_days"].cleanInt(30),
                            completedDays = completed,
                            scheduledTime = o["scheduled_time"].cleanString() ?: prev?.scheduledTime,
                            emblemSlug = prev?.emblemSlug ?: o["emblem_slug"].cleanString() ?: "reading",
                            shieldsRemaining = (total - used).coerceAtLeast(0),
                            doneToday = o["done_today"].cleanInt(0) == 1,
                            isGroup = o["is_group"].cleanInt(0) == 1,
                            inviteCode = o["invite_code"].cleanString(),
                            checkedDayNumbers = prev?.checkedDayNumbers?.takeIf { it.size >= completed }
                                ?: (1..completed).toList()
                        )
                    }.getOrNull()
                }
                if (mapped.isNotEmpty() || _state.value.challenges.isEmpty()) {
                    _state.value = _state.value.copy(challenges = mapped)
                    persistAll(challenges = mapped)
                }
            }

            api.get("/v1/goals", token).onSuccess { res ->
                val items = api.json.parseToJsonElement(res).jsonObject["items"]?.jsonArray.orEmpty()
                val existingById = _state.value.goals.associateBy { it.id }
                val mapped = items.mapNotNull { elem ->
                    runCatching {
                        val o = elem.jsonObject
                        val id = o["id"].cleanString() ?: return@runCatching null
                        val prev = existingById[id]
                        GoalItem(
                            id = id,
                            title = o["title"].cleanString().orEmpty(),
                            currentValue = o["current_value"].cleanDouble(0.0),
                            targetValue = o["target_value"].cleanDouble(1000.0),
                            unit = o["unit"].cleanString() ?: "bet",
                            emblemSlug = prev?.emblemSlug ?: o["emblem_slug"].cleanString() ?: "reading",
                            durationDays = prev?.durationDays ?: 365,
                            startDateIso = prev?.startDateIso ?: LocalDate.now().toString(),
                            targetDateIso = o["target_date"].cleanString()
                                ?: prev?.targetDateIso
                                ?: LocalDate.now().plusDays(365).toString()
                        )
                    }.getOrNull()
                }
                if (mapped.isNotEmpty() || _state.value.goals.isEmpty()) {
                    _state.value = _state.value.copy(goals = mapped)
                    persistAll(goals = mapped)
                }
            }

            api.get("/v1/tasks", token).onSuccess { res ->
                val items = api.json.parseToJsonElement(res).jsonObject["items"]?.jsonArray.orEmpty()
                val remoteTasks = items.mapNotNull { elem ->
                    runCatching {
                        val o = elem.jsonObject
                        val id = o["id"].cleanString() ?: return@runCatching null
                        val rep = o["repeatDays"]?.jsonArray?.mapNotNull { it.cleanInt(0).takeIf { d -> d in 1..7 } }
                            ?.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) } ?: listOf(1, 2, 3, 4, 5, 6, 7)
                        val comp = o["completedDates"]?.jsonArray?.mapNotNull { it.cleanString() }?.distinct() ?: emptyList()
                        TaskItem(
                            id = id,
                            title = o["title"].cleanString().orEmpty(),
                            iconSlug = o["iconSlug"].cleanString() ?: "target",
                            scheduledTime = o["scheduledTime"].cleanString(),
                            repeatDays = rep,
                            completedDates = comp,
                        )
                    }.getOrNull()
                }
                if (remoteTasks.isNotEmpty()) {
                    _state.value = _state.value.copy(tasks = remoteTasks)
                    persistAll(tasks = remoteTasks)
                } else if (_state.value.tasks.isNotEmpty()) {
                    // Push existing local phone tasks to Cloud D1 so they never get lost!
                    _state.value.tasks.forEach { localTask -> pushTaskToCloud(localTask, token) }
                }
            }
        }
    }

    private suspend fun pushTaskToCloud(task: TaskItem, token: String) {
        val body = buildJsonObject {
            put("id", task.id)
            put("title", task.title)
            put("iconSlug", task.iconSlug)
            if (task.scheduledTime != null) put("scheduledTime", task.scheduledTime)
            put("repeatDays", JsonArray(task.repeatDays.map { JsonPrimitive(it) }))
            put("completedDates", JsonArray(task.completedDates.map { JsonPrimitive(it) }))
        }.toString()
        api.post("/v1/tasks", body, token)
    }

    // ---- Daily Tasks (`Bugun`) ----
    fun addTask(
        title: String,
        iconSlug: String,
        scheduledTime: String?,
        repeatDays: List<Int>,
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val newTask = TaskItem(
            id = UUID.randomUUID().toString(),
            title = clean,
            iconSlug = iconSlug,
            scheduledTime = scheduledTime,
            repeatDays = repeatDays.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        )
        val next = listOf(newTask) + _state.value.tasks
        _state.value = _state.value.copy(tasks = next)
        persistAll(tasks = next)

        val token = session.token ?: return
        viewModelScope.launch { pushTaskToCloud(newTask, token) }
    }

    fun toggleTaskDone(taskId: String, dateIso: String = LocalDate.now().toString()) {
        var updatedTask: TaskItem? = null
        val next = _state.value.tasks.map { task ->
            if (task.id == taskId) {
                val updatedDates = if (task.completedDates.contains(dateIso)) {
                    task.completedDates - dateIso
                } else {
                    task.completedDates + dateIso
                }
                task.copy(completedDates = updatedDates).also { updatedTask = it }
            } else task
        }
        _state.value = _state.value.copy(tasks = next)
        persistAll(tasks = next)

        val token = session.token ?: return
        val target = updatedTask ?: return
        viewModelScope.launch { pushTaskToCloud(target, token) }
    }

    fun deleteTask(taskId: String) {
        val next = _state.value.tasks.filterNot { it.id == taskId }
        _state.value = _state.value.copy(tasks = next)
        persistAll(tasks = next)

        val token = session.token ?: return
        viewModelScope.launch { api.delete("/v1/tasks/$taskId", token) }
    }

    fun setFocusTarget(taskTitle: String) {
        session.activeFocusTaskTitle = taskTitle
        _state.value = _state.value.copy(activeFocusTaskTitle = taskTitle)
    }

    fun recordFocusMinutes(minutes: Int) {
        if (minutes <= 0) return
        val updated = _state.value.todayFocusMinutes + minutes
        session.todayFocusMinutes = updated
        _state.value = _state.value.copy(todayFocusMinutes = updated)

        val token = session.token ?: return
        viewModelScope.launch {
            val body = buildJsonObject { put("durationSeconds", minutes * 60) }.toString()
            api.post("/v1/focus/sessions", body, token)
        }
    }

    // ---- 30-Day Moon Challenges (`Chellenj`) ----
    fun checkIn(challengeId: String): Boolean {
        val current = _state.value.challenges.firstOrNull { it.id == challengeId } ?: return false
        val willBeDone = !current.doneToday

        val optimistic = _state.value.challenges.map { item ->
            if (item.id == challengeId) {
                val nextCount = if (willBeDone) {
                    (item.completedDays + 1).coerceAtMost(item.durationDays)
                } else {
                    (item.completedDays - 1).coerceAtLeast(0)
                }
                item.copy(
                    doneToday = willBeDone,
                    completedDays = nextCount,
                    checkedDayNumbers = (1..nextCount).toList()
                )
            } else item
        }
        _state.value = _state.value.copy(challenges = optimistic)
        persistAll(challenges = optimistic)

        val token = session.token ?: return willBeDone
        viewModelScope.launch {
            challengeSyncMutex.withLock {
                // Ensure challenge exists on server if created offline/recently
                val body = buildJsonObject {
                    put("source", "android")
                    put("toggle", true)
                }.toString()
                val res = api.post("/v1/challenges/$challengeId/check-in", body, token)
                if (res.isFailure) {
                    // Challenge might not be pushed yet — create it first, then check in!
                    val createBody = buildJsonObject {
                        put("id", current.id)
                        put("title", current.title)
                        put("durationDays", current.durationDays)
                    }.toString()
                    api.post("/v1/challenges", createBody, token)
                    if (willBeDone) {
                        api.post("/v1/challenges/$challengeId/check-in", body, token)
                    }
                } else {
                    res.getOrNull()?.let { jsonStr ->
                        runCatching {
                            val o = api.json.parseToJsonElement(jsonStr).jsonObject
                            val srvCount = o["completedDays"].cleanInt(-1)
                            val srvDone = o["doneToday"]?.jsonPrimitive?.booleanOrNull
                            if (srvCount >= 0 && srvDone != null) {
                                val synced = _state.value.challenges.map { ch ->
                                    if (ch.id == challengeId) {
                                        ch.copy(
                                            completedDays = srvCount,
                                            doneToday = srvDone,
                                            checkedDayNumbers = (1..srvCount).toList()
                                        )
                                    } else ch
                                }
                                _state.value = _state.value.copy(challenges = synced)
                                persistAll(challenges = synced)
                            }
                        }
                    }
                }
            }
        }
        return willBeDone
    }

    fun createChallenge(title: String, durationDays: Int = 30, emblemSlug: String = "reading") {
        val clean = title.trim()
        if (clean.isEmpty()) return

        val tempId = UUID.randomUUID().toString()
        val localItem = ChallengeItem(
            id = tempId,
            title = clean,
            durationDays = durationDays,
            completedDays = 0,
            emblemSlug = emblemSlug,
            shieldsRemaining = 2,
            doneToday = false
        )
        val optimistic = listOf(localItem) + _state.value.challenges
        _state.value = _state.value.copy(challenges = optimistic)
        persistAll(challenges = optimistic)

        val token = session.token ?: return
        viewModelScope.launch {
            challengeSyncMutex.withLock {
                val body = buildJsonObject {
                    put("id", tempId)
                    put("title", clean)
                    put("durationDays", durationDays)
                }.toString()
                api.post("/v1/challenges", body, token)
            }
        }
    }

    fun renameChallenge(challengeId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val next = _state.value.challenges.map {
            if (it.id == challengeId) it.copy(title = clean) else it
        }
        _state.value = _state.value.copy(challenges = next)
        persistAll(challenges = next)

        val token = session.token ?: return
        viewModelScope.launch {
            val body = buildJsonObject { put("title", clean) }.toString()
            api.patch("/v1/challenges/$challengeId", body, token)
        }
    }

    // ---- Big Goals (`Maqsad`) ----
    fun createGoal(
        title: String,
        targetValue: Double,
        unit: String,
        emblemSlug: String = "reading",
        durationDays: Int = 365,
    ) {
        val cleanTitle = title.trim()
        val cleanUnit = unit.trim().ifEmpty { "bet" }
        if (cleanTitle.isEmpty() || targetValue <= 0.0) return

        val start = LocalDate.now()
        val targetDate = start.plusDays(durationDays.toLong())
        val tempId = UUID.randomUUID().toString()

        val localGoal = GoalItem(
            id = tempId,
            title = cleanTitle,
            currentValue = 0.0,
            targetValue = targetValue,
            unit = cleanUnit,
            emblemSlug = emblemSlug,
            durationDays = durationDays,
            startDateIso = start.toString(),
            targetDateIso = targetDate.toString()
        )
        val optimistic = listOf(localGoal) + _state.value.goals
        _state.value = _state.value.copy(goals = optimistic)
        persistAll(goals = optimistic)

        val token = session.token ?: return
        viewModelScope.launch {
            val body = buildJsonObject {
                put("id", tempId)
                put("title", cleanTitle)
                put("targetValue", targetValue)
                put("unit", cleanUnit)
                put("targetDate", targetDate.toString())
            }.toString()
            api.post("/v1/goals", body, token)
                .onSuccess { refreshAll() }
        }
    }

    fun addGoalProgress(goal: GoalItem, amount: Double) {
        val nextValue = (goal.currentValue + amount).coerceIn(0.0, goal.targetValue)
        val optimistic = _state.value.goals.map {
            if (it.id == goal.id) it.copy(currentValue = nextValue) else it
        }
        _state.value = _state.value.copy(goals = optimistic)
        persistAll(goals = optimistic)

        val token = session.token ?: return
        viewModelScope.launch {
            val body = buildJsonObject { put("currentValue", nextValue) }.toString()
            api.patch("/v1/goals/${goal.id}", body, token)
                .onSuccess { refreshAll() }
        }
    }

    fun updateDisplayName(newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        session.displayName = clean
        _state.value = _state.value.copy(displayName = clean)

        val token = session.token ?: return
        viewModelScope.launch {
            val body = buildJsonObject { put("displayName", clean) }.toString()
            api.patch("/v1/me", body, token)
        }
    }

    fun requestTelegramLinkCode() {
        val token = session.token ?: return
        viewModelScope.launch {
            api.post("/v1/auth/link-telegram", "{}", token)
                .onSuccess { res ->
                    val code = api.json.parseToJsonElement(res).jsonObject["code"].cleanString()
                    _state.value = _state.value.copy(telegramLinkCode = code)
                }
        }
    }

    fun dismissTelegramLinkCode() {
        _state.value = _state.value.copy(telegramLinkCode = null)
    }

    fun deleteAccount() {
        val token = session.token
        session.clear()
        realtime.disconnect()
        _state.value = MoonUiState()
        viewModelScope.launch {
            if (token != null) {
                runCatching { api.post("/v1/me", "{}", token) }
            }
            ensureSessionAndSync()
        }
    }

    override fun onCleared() {
        realtime.disconnect()
        super.onCleared()
    }
}
