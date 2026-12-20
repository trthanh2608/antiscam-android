package vn.antiscam.android.ui.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.ui.theme.AntiScamTopBar
import vn.antiscam.android.ui.theme.CardBorder
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.HighOnSurface
import vn.antiscam.android.ui.theme.HighSurface
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.repository.PrivacyVaultRepository
import vn.antiscam.core.security.engine.ScamDetectionEngine
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.ScanTextRequest
import vn.antiscam.core.security.util.TextNormalizer

@Composable
fun ScannerScreen(
    detectionEngine: ScamDetectionEngine,
    alertHistoryDao: AlertHistoryDao,
    privacyVaultRepository: PrivacyVaultRepository,
    emergencyPhone: String,
    initialSharedText: String?,
    onConsumeSharedText: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var currentReport by remember { mutableStateOf<RiskReport?>(null) }

    fun runScan(rawText: String, sourceType: String) {
        val clamped = TextNormalizer.clampInput(rawText.trim())
        if (clamped.isBlank()) return
        scope.launch {
            val blacklist = privacyVaultRepository.getBlacklistedEntries()
            val whitelist = privacyVaultRepository.getWhitelistedDomains()
            val report = detectionEngine.analyzeText(
                ScanTextRequest(
                    text = clamped,
                    userWhitelistedDomains = whitelist,
                    userBlacklistedEntries = blacklist
                )
            )
            currentReport = report
            if (report.level != RiskLevel.SAFE) {
                alertHistoryDao.insert(
                    AlertHistoryEntity(
                        sourceType = sourceType,
                        riskScore = report.score,
                        riskLevel = report.level.name,
                        summaryReason = report.reasons.firstOrNull()
                            ?: "Phát hiện dấu hiệu đáng ngờ.",
                        triggeredSignalIdsCsv = report.triggeredSignalIds.joinToString(","),
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    LaunchedEffect(initialSharedText) {
        val shared = initialSharedText
        if (!shared.isNullOrBlank()) {
            inputText = shared
            runScan(shared, "SHARE")
            onConsumeSharedText()
        }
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
            AntiScamTopBar(
                title = "Kiểm tra Tin nhắn",
                subtitle = "Quét 100% cục bộ trên máy",
                onBack = onBack
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = TextNormalizer.clampInput(it) },
                        label = {
                            Text(
                                text = "Dán tin nhắn hoặc đường link vào đây",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge,
                        shape = RoundedCornerShape(14.dp),
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) {
                                    inputText = TextNormalizer.clampInput(pasted)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("📋 DÁN CHỮ", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = { runScan(inputText, "MANUAL") },
                            enabled = inputText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("🔍 KIỂM TRA", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val sample = "Công an yêu cầu giữ bí mật và tải file " +
                                "vneid-update.apk tại https://vneid-gov.top trong 2 giờ " +
                                "nếu không sẽ khởi tố."
                            inputText = sample
                            runScan(sample, "MANUAL")
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "⚡ Thử tin nhắn lừa đảo mẫu",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            currentReport?.let { report ->
                RiskReportCard(
                    report = report,
                    emergencyPhone = emergencyPhone,
                    onCallFamily = { PermissionChecker.openDialer(context, emergencyPhone) }
                )
            }
        }
    }
}

@Composable
fun RiskReportCard(report: RiskReport, emergencyPhone: String, onCallFamily: () -> Unit) {
    val (bgColor, fgColor, titleText) = when (report.level) {
        RiskLevel.SAFE -> Triple(
            SafeSurface,
            SafeOnSurface,
            "✓ AN TOÀN (${report.score}/100)"
        )
        RiskLevel.CAUTION -> Triple(
            CautionSurface,
            CautionOnSurface,
            "⚠ CẦN CHÚ Ý (${report.score}/100)"
        )
        RiskLevel.HIGH -> Triple(
            HighSurface,
            HighOnSurface,
            "⚠ RỦI RO CAO (${report.score}/100)"
        )
        RiskLevel.CRITICAL -> Triple(
            CriticalRed,
            CriticalOnRed,
            "🚨 NGUY HIỂM LỪA ĐẢO (${report.score}/100)"
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = fgColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = fgColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Điểm rủi ro: ${report.score} / 100",
                    color = fgColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Text(text = titleText, style = MaterialTheme.typography.titleLarge)

            Text(
                text = "1. Vì sao đánh giá như vậy?",
                style = MaterialTheme.typography.titleMedium
            )
            report.reasons.forEach { reason ->
                Text(text = "• $reason", style = MaterialTheme.typography.bodyLarge)
            }

            Text(
                text = "2. Nguy hiểm gì?",
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = report.potentialImpact, style = MaterialTheme.typography.bodyLarge)

            Text(
                text = "3. Làm gì tiếp theo?",
                style = MaterialTheme.typography.titleMedium
            )
            report.recommendedActions.forEach { action ->
                Text(text = "• $action", style = MaterialTheme.typography.bodyLarge)
            }

            Text(
                text = "4. Nhờ ai kiểm tra?",
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = report.supportGuidance, style = MaterialTheme.typography.bodyLarge)

            if (emergencyPhone.isNotBlank() && report.level != RiskLevel.SAFE) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onCallFamily,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (report.level == RiskLevel.CRITICAL) {
                            SafeSurface
                        } else {
                            SafeOnSurface
                        },
                        contentColor = if (report.level == RiskLevel.CRITICAL) {
                            SafeOnSurface
                        } else {
                            CriticalOnRed
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    Text(
                        text = "📞 GỌI NGƯỜI THÂN ($emergencyPhone)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
