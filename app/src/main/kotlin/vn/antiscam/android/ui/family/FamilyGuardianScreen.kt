package vn.antiscam.android.ui.family

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.family.QrBitmapGenerator
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.dao.FamilyGuardianDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.local.entity.FamilyGuardianEntity
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore
import vn.antiscam.core.data.preferences.SecuritySettings
import vn.antiscam.core.security.family.FamilyAlertPayloadBuilder
import vn.antiscam.core.security.family.FamilyPairingProtocol
import vn.antiscam.core.security.family.PairingToken
import vn.antiscam.core.security.family.PairingVerificationResult
import vn.antiscam.core.security.model.RiskLevel

@Composable
fun FamilyGuardianScreen(
    settings: SecuritySettings,
    familyGuardianDao: FamilyGuardianDao,
    alertHistoryDao: AlertHistoryDao,
    preferencesDataStore: SecurityPreferencesDataStore,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guardians by familyGuardianDao.observeAll().collectAsState(initial = emptyList())
    val allAlerts by alertHistoryDao.observeAll().collectAsState(initial = emptyList())
    val shareableAlerts = remember(allAlerts) {
        allAlerts.filter { it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL" }.take(10)
    }

    var activeToken by remember { mutableStateOf<PairingToken?>(null) }
    var guardianName by remember { mutableStateOf("") }
    var guardianPhone by remember { mutableStateOf("") }
    var confirmCode by remember { mutableStateOf("") }
    var pairingFeedback by remember { mutableStateOf<String?>(null) }

    val qrBitmap = remember(activeToken) {
        val tok = activeToken ?: return@remember null
        QrBitmapGenerator.generate(FamilyPairingProtocol.toQrPayload(tok), sizePx = 420)
    }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onBack, modifier = Modifier.height(52.dp)) {
                    Text("← Quay lại", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Liên kết Gia đình",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            ConsentSettingsCard(
                settings = settings,
                onToggleOptIn = { enabled ->
                    scope.launch { preferencesDataStore.setFamilyOptInEnabled(enabled) }
                },
                onToggleSmsFallback = { enabled ->
                    scope.launch { preferencesDataStore.setFamilySmsFallbackEnabled(enabled) }
                }
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ghép đôi người thân (${guardians.size}/" +
                            "${FamilyPairingProtocol.MAX_TRUSTED_GUARDIANS})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mã 6 số và QR chỉ dùng 1 lần, tự hết hạn sau 5 phút và cần " +
                            "xác nhận trực tiếp trên máy này.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = {
                            if (guardians.size >= FamilyPairingProtocol.MAX_TRUSTED_GUARDIANS) {
                                pairingFeedback = "Đã đủ tối đa 3 người thân tin cậy."
                            } else {
                                activeToken = FamilyPairingProtocol.generateToken("Máy bố mẹ")
                                confirmCode = ""
                                pairingFeedback = "Đã tạo mã mới (hiệu lực 5 phút)."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text("🔑 TẠO MÃ QR / 6 SỐ MỚI", style = MaterialTheme.typography.labelLarge)
                    }

                    val tok = activeToken
                    if (tok != null) {
                        Text(
                            text = "Mã ghép đôi: ${tok.code6Digits}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "Mã QR ghép đôi gia đình",
                                modifier = Modifier
                                    .size(200.dp)
                                    .align(Alignment.CenterHorizontally)
                            )
                        }
                        OutlinedTextField(
                            value = guardianName,
                            onValueChange = { guardianName = it },
                            label = { Text("Tên người thân (vd: Con trai Minh)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = guardianPhone,
                            onValueChange = { guardianPhone = it },
                            label = { Text("Số điện thoại người thân") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmCode,
                            onValueChange = { input ->
                                confirmCode = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text("Nhập lại mã 6 số để xác nhận") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (guardianName.isBlank() || guardianPhone.isBlank()) {
                                    pairingFeedback = "Vui lòng điền tên và số điện thoại."
                                    return@Button
                                }
                                if (guardians.size >= FamilyPairingProtocol.MAX_TRUSTED_GUARDIANS) {
                                    pairingFeedback = "Đã đủ tối đa 3 người thân."
                                    return@Button
                                }
                                val res = FamilyPairingProtocol.verifyAndConsume(
                                    tok,
                                    confirmCode
                                )
                                when (res) {
                                    is PairingVerificationResult.Accepted -> {
                                        activeToken = res.token
                                        val nameToSave = guardianName.trim()
                                        val phoneToSave = guardianPhone.trim()
                                        val secretB64 = res.token.sessionSecretBase64
                                        scope.launch {
                                            familyGuardianDao.insert(
                                                FamilyGuardianEntity(
                                                    displayName = nameToSave,
                                                    phoneNumber = phoneToSave,
                                                    sharedSecretBase64 = secretB64,
                                                    pairedAtEpochMs = System.currentTimeMillis()
                                                )
                                            )
                                        }
                                        guardianName = ""
                                        guardianPhone = ""
                                        confirmCode = ""
                                        activeToken = null
                                        pairingFeedback = "✓ Đã liên kết thành công $nameToSave."
                                    }
                                    PairingVerificationResult.Expired ->
                                        pairingFeedback = "Mã đã hết hạn 5 phút. Hãy tạo mã mới."
                                    PairingVerificationResult.AlreadyUsed ->
                                        pairingFeedback = "Mã này đã được sử dụng."
                                    PairingVerificationResult.InvalidCode ->
                                        pairingFeedback = "Mã 6 số chưa khớp. Vui lòng thử lại."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text("XÁC NHẬN GHÉP ĐÔI", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    pairingFeedback?.let {
                        Text(text = it, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if (guardians.isNotEmpty()) {
                Text(
                    text = "Người thân đang liên kết",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                guardians.forEach { guardian ->
                    GuardianItemCard(
                        guardian = guardian,
                        onToggleAlerts = { enabled ->
                            scope.launch {
                                familyGuardianDao.updateAlertsEnabled(guardian.id, enabled)
                            }
                        },
                        onUnlink = {
                            scope.launch { familyGuardianDao.deleteById(guardian.id) }
                        }
                    )
                }
            }

            Text(
                text = "Chia sẻ lịch sử có chọn lọc (không gửi tin nhắn gốc)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (shareableAlerts.isEmpty()) {
                Text(
                    text = "Chưa có cảnh báo mức CAO hoặc RẤT CAO để chia sẻ.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                shareableAlerts.forEach { alert ->
                    ShareableAlertCard(
                        alert = alert,
                        guardians = guardians,
                        onShareSms = { phone, body -> openSmsComposer(context, phone, body) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ConsentSettingsCard(
    settings: SecuritySettings,
    onToggleOptIn: (Boolean) -> Unit,
    onToggleSmsFallback: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cho phép gửi cảnh báo (Opt-in)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.familyOptInEnabled,
                    onCheckedChange = onToggleOptIn
                )
            }
            Text(
                text = "Chỉ gửi tóm tắt tối giản (mức rủi ro, điểm số, lý do ngắn) và mã hóa " +
                    "AES-256-GCM. Mặc định KHÔNG BAO GIỜ gửi nguyên văn tin nhắn riêng tư.",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dự phòng SMS khi mất mạng",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.familySmsFallbackEnabled,
                    onCheckedChange = onToggleSmsFallback
                )
            }
        }
    }
}

@Composable
private fun GuardianItemCard(
    guardian: FamilyGuardianEntity,
    onToggleAlerts: (Boolean) -> Unit,
    onUnlink: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = guardian.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = guardian.phoneNumber, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = guardian.alertsEnabled, onCheckedChange = onToggleAlerts)
            }
            OutlinedButton(
                onClick = onUnlink,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Hủy liên kết")
            }
        }
    }
}

@Composable
private fun ShareableAlertCard(
    alert: AlertHistoryEntity,
    guardians: List<FamilyGuardianEntity>,
    onShareSms: (String, String) -> Unit
) {
    val level = runCatching { RiskLevel.valueOf(alert.riskLevel) }.getOrDefault(RiskLevel.HIGH)
    val summary = FamilyAlertPayloadBuilder.buildMinimalSummary(
        alertId = alert.id.toString(),
        riskLevel = level,
        score = alert.riskScore,
        sourceType = alert.sourceType,
        reasons = listOf(alert.summaryReason),
        timestampEpochMs = alert.createdAtEpochMs
    )
    val smsBody = FamilyAlertPayloadBuilder.buildFallbackSmsText(summary)
    val targetPhone = guardians.firstOrNull { it.alertsEnabled }?.phoneNumber
        ?: guardians.firstOrNull()?.phoneNumber
        ?: ""

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Mức ${alert.riskLevel} (${alert.riskScore}/100) — ${alert.sourceType}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(text = summary.topReasonVi, style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(
                onClick = { onShareSms(targetPhone, smsBody) },
                enabled = targetPhone.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                val targetLabel = if (targetPhone.isNotBlank()) targetPhone else "chưa liên kết"
                Text("Chia sẻ tóm tắt qua SMS ($targetLabel)")
            }
        }
    }
}

private fun openSmsComposer(context: Context, phoneNumber: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
        putExtra("sms_body", body)
    }
    runCatching { context.startActivity(intent) }
}
