package vn.antiscam.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.core.data.security.PinHasher

@Composable
fun PinLockScreen(
    expectedHashBase64: String,
    expectedSaltBase64: String,
    onUnlocked: () -> Unit,
    onBack: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds--
        }
    }

    fun submitDigit(digit: String) {
        if (lockoutSeconds > 0 || enteredPin.length >= 4) return
        val next = enteredPin + digit
        enteredPin = next
        errorText = null

        if (next.length == 4) {
            if (PinHasher.verifyPin(next, expectedHashBase64, expectedSaltBase64)) {
                onUnlocked()
            } else {
                failedAttempts++
                enteredPin = ""
                if (failedAttempts >= 5) {
                    lockoutSeconds = 30
                    failedAttempts = 0
                    errorText = "Nhập sai 5 lần. Vui lòng đợi 30 giây rồi thử lại."
                } else {
                    errorText = "Mã PIN chưa đúng ($failedAttempts/5)."
                }
            }
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("← Quay lại", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Text(
                text = "Nhập mã PIN 4 số để mở Cài đặt",
                style = MaterialTheme.typography.titleLarge
            )

            val dots = (0 until 4).joinToString("   ") { idx ->
                if (idx < enteredPin.length) "●" else "○"
            }
            Text(text = dots, style = MaterialTheme.typography.displaySmall)

            if (lockoutSeconds > 0) {
                Text(
                    text = "Đang tạm khóa: còn $lockoutSeconds giây.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CriticalRed
                )
            } else if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CriticalRed
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("Xóa", "0", "←")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { label ->
                        Button(
                            onClick = {
                                when (label) {
                                    "Xóa" -> enteredPin = ""
                                    "←" -> if (enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                    }
                                    else -> submitDigit(label)
                                }
                            },
                            enabled = lockoutSeconds == 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                        ) {
                            Text(text = label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
