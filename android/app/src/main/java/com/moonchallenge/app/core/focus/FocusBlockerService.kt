package com.moonchallenge.app.core.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.moonchallenge.app.R
import com.moonchallenge.app.core.model.BlockedAppRule
import com.moonchallenge.app.core.storage.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Foreground Focus Blocker Service using UsageStatsManager + real WindowManager
 * full-screen overlay (works reliably on Android 10-15 even when background
 * activity launches are restricted).
 */
class FocusBlockerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var monitorJob: Job? = null
    private var overlayView: View? = null
    private var lastForegroundPkg: String? = null
    private val json = Json { ignoreUnknownKeys = true }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            hideOverlay()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        startMonitoring()
        return START_STICKY
    }

    private fun startMonitoring() {
        monitorJob?.cancel()
        val session = SessionStore(this)
        monitorJob = serviceScope.launch {
            while (true) {
                val endMs = session.focusEndTimeMs
                if (endMs <= System.currentTimeMillis()) {
                    session.focusEndTimeMs = 0L
                    hideOverlay()
                    stopSelf()
                    break
                }

                val blockedPackages = loadBlockedPackages(session)
                if (blockedPackages.isNotEmpty() && FocusAppBlocker.hasUsageAccess(this@FocusBlockerService)) {
                    val fg = FocusAppBlocker.detectCurrentForegroundPackage(
                        this@FocusBlockerService,
                        lastForegroundPkg
                    )
                    if (fg != lastForegroundPkg) {
                        Log.d("MoonFocus", "fg=$fg blocked=$blockedPackages")
                    }
                    lastForegroundPkg = fg

                    if (fg != null && fg != packageName && blockedPackages.contains(fg)) {
                        if (FocusAppBlocker.hasOverlayPermission(this@FocusBlockerService)) {
                            showOverlay(endMs)
                        } else {
                            FocusAppBlocker.returnToFocusScreen(this@FocusBlockerService)
                        }
                    } else {
                        hideOverlay()
                    }
                }
                delay(700L)
            }
        }
    }

    private fun showOverlay(endMs: Long) {
        mainHandler.post {
            if (overlayView != null) return@post
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#FA070B0A"))
                setPadding(72, 72, 72, 72)
            }

            val minsLeft = ((endMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)

            val title = TextView(this).apply {
                text = "MOON CHALLENGE"
                textSize = 14f
                setTextColor(Color.parseColor("#34D399"))
                letterSpacing = 0.2f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
            }

            val heading = TextView(this).apply {
                text = getString(R.string.focus_blocked_message)
                textSize = 24f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 32, 0, 16)
            }

            val timerText = TextView(this).apply {
                text = getString(R.string.focus_minutes_short, minsLeft.toString())
                textSize = 18f
                setTextColor(Color.parseColor("#A7F3D0"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 48)
            }

            val backBtn = Button(this).apply {
                text = getString(R.string.action_focus)
                setTextColor(Color.parseColor("#060908"))
                setBackgroundColor(Color.parseColor("#34D399"))
                setPadding(64, 24, 64, 24)
                setOnClickListener {
                    hideOverlay()
                    FocusAppBlocker.returnToFocusScreen(this@FocusBlockerService)
                }
            }

            container.addView(title)
            container.addView(heading)
            container.addView(timerText)
            container.addView(backBtn)

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            )

            runCatching {
                wm.addView(container, params)
                overlayView = container
            }
        }
    }

    private fun hideOverlay() {
        mainHandler.post {
            val view = overlayView ?: return@post
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            runCatching { wm.removeView(view) }
            overlayView = null
        }
    }

    private fun loadBlockedPackages(session: SessionStore): Set<String> {
        val raw = session.blockedAppsJson ?: return emptySet()
        return runCatching {
            json.decodeFromString<List<BlockedAppRule>>(raw)
                .filter { it.enabledDuringFocus }
                .map { it.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.focus_service_title),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.focus_service_title))
            .setContentText(getString(R.string.focus_service_desc))
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        hideOverlay()
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "moon_focus_blocker"
        private const val NOTIFICATION_ID = 4401
        private const val ACTION_STOP = "com.moonchallenge.app.action.STOP_FOCUS_BLOCKER"

        fun start(context: Context) {
            val intent = Intent(context, FocusBlockerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusBlockerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
