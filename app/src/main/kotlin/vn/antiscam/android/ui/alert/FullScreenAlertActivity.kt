package vn.antiscam.android.ui.alert

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.alert.AlertSpeechBuilder
import vn.antiscam.android.alert.FullScreenAlertPayload
import vn.antiscam.android.alert.VoiceAlertPlayer
import vn.antiscam.android.ui.theme.AntiScamTheme
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker

/**
 * Full-screen deep-red emergency warning screen for CRITICAL scam detections.
 * Speaks Vietnamese warnings automatically via VoiceAlertPlayer and requires holding
 * the dismiss control continuously for 3 seconds to prevent panicked accidental dismissal.
 */
class FullScreenAlertActivity : ComponentActivity() {

    private var voicePlayer: VoiceAlertPlayer? = null
    private var activePayload by mutableStateOf<FullScreenAlertPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableShowOverLockScreen()

        val payload = FullScreenAlertPayload.fromIntent(intent)
        activePayload = payload
        val app = application as AntiScamApplication
        val player = VoiceAlertPlayer(this)
        voicePlayer = player
        speakPayload(payload)

        setContent {
            AntiScamTheme {
                val settings by app.container.preferencesDataStore.settingsFlow
                    .collectAsState(initial = null)
                val emergencyPhone = settings?.emergencyPhoneNumber.orEmpty()
                val displayedPayload = activePayload ?: payload

                FullScreenAlertContent(
                    payload = displayedPayload,
                    emergencyPhone = emergencyPhone,
                    onStopSpeech = { voicePlayer?.stop() },
                    onCallFamily = {
                        voicePlayer?.stop()
                        PermissionChecker.openDialer(this, emergencyPhone)
                    },
                    onOpenUninstall = { pkgName ->
                        voicePlayer?.stop()
                        PermissionChecker.requestUninstallPackage(this, pkgName)
                    },
                    onDismissConfirmed = {
                        voicePlayer?.stop()
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val payload = FullScreenAlertPayload.fromIntent(intent)
        activePayload = payload
        speakPayload(payload)
    }

    private fun speakPayload(payload: FullScreenAlertPayload) {
        val speechText = AlertSpeechBuilder.buildSpeechText(
            score = payload.score,
            reasons = payload.reasons,
            potentialImpact = payload.potentialImpact,
            isPreinstallApk = payload.isPreinstallApk
        )
        voicePlayer?.speak(speechText)
    }

    override fun onDestroy() {
        voicePlayer?.release()
        voicePlayer = null
        super.onDestroy()
    }

    private fun enableShowOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun FullScreenAlertContent(
    payload: FullScreenAlertPayload,
    emergencyPhone: String,
    onStopSpeech: () -> Unit,
    onCallFamily: () -> Unit,
    onOpenUninstall: (String) -> Unit,
    onDismissConfirmed: () -> Unit
) {
    // Prevent single-tap back button from dismissing a CRITICAL warning
    BackHandler(enabled = true) {}

    var speechMuted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CriticalRed)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "🚨 DỪNG LẠI NGAY! 🚨",
            style = MaterialTheme.typography.displaySmall,
            color = CriticalOnRed,
            textAlign = TextAlign.Center
        )

        Text(
            text = "${payload.title} (${payload.score}/100)",
            style = MaterialTheme.typography.titleLarge,
            color = CriticalOnRed,
            textAlign = TextAlign.Center
        )

        if (!speechMuted) {
            OutlinedButton(
                onClick = {
                    speechMuted = true
                    onStopSpeech()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "🔇 Tắt giọng đọc cảnh báo",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CriticalOnRed
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF7F1D1D))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Lý do cảnh báo:",
                style = MaterialTheme.typography.titleMedium,
                color = CriticalOnRed
            )
            payload.reasons.take(3).forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CriticalOnRed
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = payload.potentialImpact,
                style = MaterialTheme.typography.bodyLarge,
                color = CriticalOnRed
            )
        }

        if (emergencyPhone.isNotBlank()) {
            Button(
                onClick = onCallFamily,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafeSurface,
                    contentColor = SafeOnSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            ) {
                Text(
                    text = "📞 GỌI NGAY CHO NGƯỜI THÂN",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }

        val targetPkg = payload.targetPackageName
        if (!targetPkg.isNullOrBlank()) {
            Button(
                onClick = { onOpenUninstall(targetPkg) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = CriticalRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = "MỞ TRANG GỠ ỨNG DỤNG NÀY",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HoldToDismissButton(
            onStopSpeech = onStopSpeech,
            onDismissConfirmed = onDismissConfirmed
        )
    }
}

@Composable
private fun HoldToDismissButton(onStopSpeech: () -> Unit, onDismissConfirmed: () -> Unit) {
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, CriticalOnRed, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onStopSpeech()
                        val ticker = scope.launch {
                            var elapsed = 0L
                            while (elapsed < HOLD_DURATION_MS) {
                                delay(HOLD_TICK_MS)
                                elapsed += HOLD_TICK_MS
                                holdProgress = (elapsed.toFloat() / HOLD_DURATION_MS)
                                    .coerceIn(0f, 1f)
                            }
                            onDismissConfirmed()
                        }
                        tryAwaitRelease()
                        ticker.cancel()
                        holdProgress = 0f
                    }
                )
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Nhấn giữ 3 giây để đóng cảnh báo",
                style = MaterialTheme.typography.bodyLarge,
                color = CriticalOnRed,
                textAlign = TextAlign.Center
            )
            if (holdProgress > 0f) {
                LinearProgressIndicator(
                    progress = { holdProgress },
                    color = Color.White,
                    trackColor = Color(0xFF7F1D1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
        }
    }
}

private const val HOLD_DURATION_MS = 3_000L
private const val HOLD_TICK_MS = 50L
