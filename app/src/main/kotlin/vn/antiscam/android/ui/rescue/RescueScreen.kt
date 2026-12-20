package vn.antiscam.android.ui.rescue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import vn.antiscam.android.rescue.EmergencyHotline
import vn.antiscam.android.rescue.IncidentPlaybookRepository
import vn.antiscam.android.rescue.IncidentScenarioId
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker

@Composable
fun RescueScreen(emergencyPhone: String, onOpenAppGuardian: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedScenarioId by remember { mutableStateOf(IncidentScenarioId.INSTALLED_APK) }
    val selectedPlaybook = IncidentPlaybookRepository.PLAYBOOKS
        .first { it.id == selectedScenarioId }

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
                    text = "Cứu hộ Khẩn cấp",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CriticalRed,
                    contentColor = CriticalOnRed
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "THAO TÁC CỨU HỘ NHANH",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (emergencyPhone.isNotBlank()) {
                        Button(
                            onClick = { PermissionChecker.openDialer(context, emergencyPhone) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafeSurface,
                                contentColor = SafeOnSurface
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
                    Button(
                        onClick = { PermissionChecker.openAirplaneModeSettings(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CriticalOnRed,
                            contentColor = CriticalRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = "✈️ MỞ CHẾ ĐỘ MÁY BAY (NGẮT MẠNG)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = { PermissionChecker.openWifiSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text(
                            text = "📶 TẮT NHANH WI-FI / 4G",
                            style = MaterialTheme.typography.labelLarge,
                            color = CriticalOnRed
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAppGuardian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text(
                            text = "🗑️ MỞ DANH SÁCH ỨNG DỤNG ĐỂ GỠ",
                            style = MaterialTheme.typography.labelLarge,
                            color = CriticalOnRed
                        )
                    }
                }
            }

            Text(
                text = "Cẩm nang xử lý khi đã lỡ làm theo",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Chọn tình huống bạn đang gặp:",
                style = MaterialTheme.typography.bodyLarge
            )

            IncidentPlaybookRepository.PLAYBOOKS.forEach { playbook ->
                val isSelected = playbook.id == selectedScenarioId
                if (isSelected) {
                    Button(
                        onClick = { selectedScenarioId = playbook.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = "✓ ${playbook.title}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { selectedScenarioId = playbook.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = playbook.title,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = CautionSurface,
                    contentColor = CautionOnSurface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = selectedPlaybook.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = selectedPlaybook.shortPrompt,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    selectedPlaybook.steps.forEachIndexed { index, step ->
                        Text(
                            text = "${index + 1}. $step",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            Text(
                text = "Đường dây nóng Báo Công an",
                style = MaterialTheme.typography.titleLarge
            )
            IncidentPlaybookRepository.AUTHORITY_HOTLINES.forEach { hotline ->
                HotlineCard(
                    hotline = hotline,
                    onCall = { PermissionChecker.openDialer(context, hotline.phoneNumber) }
                )
            }

            Text(
                text = "Tổng đài Khóa thẻ Ngân hàng 24/7",
                style = MaterialTheme.typography.titleLarge
            )
            IncidentPlaybookRepository.BANK_HOTLINES.forEach { hotline ->
                HotlineCard(
                    hotline = hotline,
                    onCall = { PermissionChecker.openDialer(context, hotline.phoneNumber) }
                )
            }
        }
    }
}

@Composable
private fun HotlineCard(hotline: EmergencyHotline, onCall: () -> Unit) {
    val bgColor = if (hotline.isPoliceOrAuthority) CautionSurface else SafeSurface
    val fgColor = if (hotline.isPoliceOrAuthority) CautionOnSurface else SafeOnSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = fgColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${hotline.name} — ${hotline.phoneNumber}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = hotline.description,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onCall,
                colors = ButtonDefaults.buttonColors(
                    containerColor = fgColor,
                    contentColor = bgColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "📞 GỌI ${hotline.phoneNumber}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
