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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.preferences.SecuritySettings

@Composable
fun SettingsScreen(
    settings: SecuritySettings,
    alertHistoryDao: AlertHistoryDao,
    onOpenAlertHistory: () -> Unit,
    onOpenTrustRules: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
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
