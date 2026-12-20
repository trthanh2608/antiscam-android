package vn.antiscam.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.rulepack.RulepackSyncManager
import vn.antiscam.android.rulepack.RulepackSyncOutcome
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore
import vn.antiscam.core.data.preferences.SecuritySettings

@Composable
fun SettingsScreen(
    settings: SecuritySettings,
    alertHistoryDao: AlertHistoryDao,
    preferencesDataStore: SecurityPreferencesDataStore,
    rulepackSyncManager: RulepackSyncManager,
    onOpenAlertHistory: () -> Unit,
    onOpenTrustRules: () -> Unit,
    onOpenFamilyGuardian: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val alerts by alertHistoryDao.observeAll().collectAsState(initial = emptyList())
    val listenerEnabled = PermissionChecker.isNotificationListenerEnabled(context)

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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("← Quay lại", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Cài đặt Người thiết lập",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SĐT người thân: ${settings.emergencyPhoneNumber}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Đọc lướt thông báo: " +
                            if (listenerEnabled) "Đang bật ✓" else "Chưa bật",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Số cảnh báo đã ghi nhận cục bộ: ${alerts.size}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cập nhật quy tắc ký số Ed25519",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.rulepackAutoSyncEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    preferencesDataStore.setRulepackAutoSyncEnabled(enabled)
                                    if (enabled) {
                                        RulepackSyncManager.schedulePeriodicSync(context)
                                    } else {
                                        RulepackSyncManager.cancelPeriodicSync(context)
                                    }
                                }
                            }
                        )
                    }
                    Text(
                        text = "Tùy chọn tải 1 chiều danh sách tên miền mới (không gửi dữ liệu " +
                            "cá nhân). Phiên bản hiện tại: v${settings.rulepackVersion}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = settings.rulepackLastSyncStatus,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val outcome = rulepackSyncManager.syncFromUrls()
                                val status = when (outcome) {
                                    is RulepackSyncOutcome.Updated ->
                                        "Đã cập nhật v${outcome.version} (đã xác thực Ed25519)."
                                    is RulepackSyncOutcome.UpToDate ->
                                        "Bộ quy tắc đã mới nhất (v${outcome.version})."
                                    is RulepackSyncOutcome.Rejected ->
                                        "Từ chối: ${outcome.reason}"
                                    is RulepackSyncOutcome.OfflineFallback -> outcome.reason
                                }
                                val version = rulepackSyncManager.getActiveRulepack().version
                                preferencesDataStore.updateRulepackSyncMeta(version, status)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = "KIỂM TRA CẬP NHẬT NGAY",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Button(
                onClick = onOpenAlertHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text("📜 LỊCH SỬ CẢNH BÁO", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = onOpenTrustRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text("🛡️ DANH SÁCH CHẶN / TIN CẬY", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = onOpenFamilyGuardian,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = "👨‍👩‍👧 LIÊN KẾT GIA ĐÌNH (OPT-IN)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onOpenPrivacyCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = "🔐 QUYỀN RIÊNG TƯ & XÓA DỮ LIỆU",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = { PermissionChecker.openNotificationListenerSettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text("MỞ CÀI ĐẶT QUYỀN THÔNG BÁO", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onReopenOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text("THIẾT LẬP LẠI TỪ ĐẦU", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
