package vn.antiscam.android.ui.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.privacy.OemAutoStartGuide
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.core.data.preferences.SecuritySettings
import vn.antiscam.core.data.repository.PrivacyVaultRepository
import vn.antiscam.core.data.security.PinHasher

@Composable
fun PrivacyCenterScreen(
    settings: SecuritySettings,
    repository: PrivacyVaultRepository,
    onDataWiped: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val alerts by repository.observeAlerts().collectAsState(initial = emptyList())
    val blacklist by repository.observeBlacklist().collectAsState(initial = emptyList())
    val whitelist by repository.observeWhitelist().collectAsState(initial = emptyList())
    val trustedApps by repository.observeTrustedApps().collectAsState(initial = emptyList())

    var selectedGuideId by remember { mutableStateOf(OemAutoStartGuide.GUIDES.first().id) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var confirmPin by remember { mutableStateOf("") }
    var wipeError by remember { mutableStateOf<String?>(null) }

    val selectedGuide = OemAutoStartGuide.GUIDES.first { it.id == selectedGuideId }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("← Quay lại", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Trung tâm Quyền riêng tư",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SafeSurface,
                    contentColor = SafeOnSurface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Dữ liệu đang lưu cục bộ trên máy này",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "• Tin nhắn sạch: 0 bản ghi (chỉ kiểm tra trên RAM).",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "• Cảnh báo đã lưu: ${alerts.size} bản ghi.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "• Danh sách chặn: ${blacklist.size} | " +
                            "Tên miền tin cậy: ${whitelist.size}.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "• Ứng dụng tin cậy: ${trustedApps.size} ứng dụng.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "• Gửi dữ liệu cá nhân ra Internet: KHÔNG (tải quy tắc Ed25519 " +
                            "và tóm tắt mã hóa AES-256-GCM cho người thân chỉ khi bạn tự bật).",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Text(
                text = "Hướng dẫn chạy ngầm theo hãng máy",
                style = MaterialTheme.typography.titleLarge
            )

            OemAutoStartGuide.GUIDES.forEach { guide ->
                val isSelected = guide.id == selectedGuideId
                if (isSelected) {
                    Button(
                        onClick = { selectedGuideId = guide.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("✓ ${guide.brandName}", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { selectedGuideId = guide.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(guide.brandName, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cách giữ bảo vệ trên ${selectedGuide.brandName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    selectedGuide.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            Button(
                onClick = {
                    confirmPin = ""
                    wipeError = null
                    showWipeDialog = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CriticalRed,
                    contentColor = CriticalOnRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text(
                    text = "🗑️ XÓA TOÀN BỘ DỮ LIỆU TRÊN MÁY",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = {
                Text(
                    text = "Xác nhận xóa toàn bộ dữ liệu?",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Thao tác này sẽ xóa sạch lịch sử cảnh báo, " +
                            "danh sách chặn/tin cậy và đưa ứng dụng về trạng thái mới cài đặt.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (settings.pinHash.isNotBlank()) {
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { input ->
                                confirmPin = input.filter { it.isDigit() }.take(4)
                                wipeError = null
                            },
                            label = {
                                Text(
                                    text = "Nhập mã PIN 4 số xác nhận",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (wipeError != null) {
                        Text(
                            text = wipeError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CriticalRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pinOk = settings.pinHash.isBlank() ||
                            PinHasher.verifyPin(confirmPin, settings.pinHash, settings.pinSalt)
                        if (!pinOk) {
                            wipeError = "Mã PIN chưa đúng."
                        } else {
                            showWipeDialog = false
                            scope.launch {
                                repository.wipeAllData()
                                onDataWiped()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CriticalRed,
                        contentColor = CriticalOnRed
                    )
                ) {
                    Text("XÓA SẠCH", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showWipeDialog = false }) {
                    Text("HỦY", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}
