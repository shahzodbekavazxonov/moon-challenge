package com.moonchallenge.app.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moonchallenge.app.ui.screens.AlarmActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val challengeId = intent.getStringExtra(SmartAlarmScheduler.EXTRA_CHALLENGE_ID)
        val hour = intent.getIntExtra(SmartAlarmScheduler.EXTRA_HOUR, 6)
        val minute = intent.getIntExtra(SmartAlarmScheduler.EXTRA_MINUTE, 0)

        // Schedule next day automatically
        if (challengeId != null) {
            SmartAlarmScheduler.scheduleDaily(context, hour, minute, challengeId)
        }

        val launch = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SmartAlarmScheduler.EXTRA_CHALLENGE_ID, challengeId)
        }
        context.startActivity(launch)
    }
}
