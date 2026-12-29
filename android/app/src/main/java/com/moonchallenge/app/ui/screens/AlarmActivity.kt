package com.moonchallenge.app.ui.screens

import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.moonchallenge.app.R
import com.moonchallenge.app.core.alarm.SmartAlarmScheduler
import com.moonchallenge.app.core.network.MoonApiClient
import com.moonchallenge.app.core.storage.SessionStore
import com.moonchallenge.app.ui.theme.MoonChallengeTheme
import com.moonchallenge.app.ui.theme.MoonColors
import kotlinx.coroutines.launch
import kotlin.random.Random

class AlarmActivity : AppCompatActivity() {
    private var ringtone: Ringtone? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(this, uri)?.also { it.play() }

        val challengeId = intent.getStringExtra(SmartAlarmScheduler.EXTRA_CHALLENGE_ID)

        setContent {
            MoonChallengeTheme {
                AlarmDismissScreen(
                    onSolved = {
                        ringtone?.stop()
                        if (challengeId != null) {
                            val token = SessionStore(this).token
                            if (token != null) {
                                lifecycleScope.launch {
                                    MoonApiClient().post(
                                        "/v1/challenges/$challengeId/check-in",
                                        """{"source":"android"}""",
                                        token
                                    )
                                    finish()
                                }
                                return@AlarmDismissScreen
                            }
                        }
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        ringtone?.stop()
        super.onDestroy()
    }
}

@Composable
private fun AlarmDismissScreen(onSolved: () -> Unit) {
    val a = remember { Random.nextInt(11, 49) }
    val b = remember { Random.nextInt(11, 49) }
    var answer by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoonColors.Obsidian)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.alarm_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MoonColors.GoldHighlight
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.alarm_math_prompt, a.toString(), b.toString()),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedTextField(
            value = answer,
            onValueChange = {
                answer = it.filter(Char::isDigit)
                showError = false
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(0.6f)
        )
        if (showError) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.alarm_wrong_answer),
                color = Color(0xFFE57373),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = {
                if (answer.toIntOrNull() == a + b) onSolved()
                else showError = true
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = MoonColors.Obsidian
            ),
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(50.dp)
        ) {
            Text(text = stringResource(R.string.alarm_dismiss_done))
        }
    }
}
