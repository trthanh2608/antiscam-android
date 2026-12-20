package vn.antiscam.android.ui.privacy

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.HighOnSurface
import vn.antiscam.android.ui.theme.HighSurface
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.repository.PrivacyVaultRepository

private enum class HistoryFilter(val label: String) {
    ALL("Tất cả"),
    MESSAGES("Tin nhắn / Link"),
    APPS("Ứng dụng / APK")
}

@Composable
fun AlertHistoryScreen(repository: PrivacyVaultRepository, onBack: () -> Unit) {
    val alerts by repository.observeAlerts().collectAsState(initial = emptyList())
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    val filtered = remember(alerts, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> alerts
            HistoryFilter.MESSAGES -> alerts.filter {
                it.sourceType == "MANUAL" ||
                    it.sourceType == "SHARE" ||
                    it.sourceType == "NOTIFICATION"
            }
            HistoryFilter.APPS -> alerts.filter {
                it.sourceType == "APK_DOWNLOAD" || it.sourceType == "PACKAGE_ADDED"
            }
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.Builder().setLanguage("vi").build())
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
                    text = "Lịch sử Cảnh báo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                    if (selectedFilter == filter) {
                        Button(onClick = { selectedFilter = filter }, modifier = modifier) {
                            Text(filter.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedFilter = filter },
                            modifier = modifier
                        ) {
                            Text(filter.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SafeSurface,
                        contentColor = SafeOnSurface
                    )
                ) {
                    Text(
                        text = "Chưa có cảnh báo nào trong mục này. " +
                            "Tin nhắn bình thường không bao giờ bị lưu lại.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                filtered.forEach { entity ->
                    AlertHistoryCard(entity, dateFormatter)
                }
            }
        }
    }
}

@Composable
private fun AlertHistoryCard(entity: AlertHistoryEntity, formatter: SimpleDateFormat) {
    val (bgColor, fgColor, levelLabel) = when (entity.riskLevel) {
        "CRITICAL" -> Triple(CriticalRed, CriticalOnRed, "NGUY HIỂM")
        "HIGH" -> Triple(HighSurface, HighOnSurface, "RỦI RO CAO")
        else -> Triple(CautionSurface, CautionOnSurface, "CẦN CHÚ Ý")
    }

    val sourceLabel = when (entity.sourceType) {
        "NOTIFICATION" -> "Thông báo đến"
        "SHARE" -> "Chia sẻ từ ứng dụng"
        "MANUAL" -> "Kiểm tra dán tay"
        "APK_DOWNLOAD" -> "Tệp .apk tải về"
        "PACKAGE_ADDED" -> "Ứng dụng mới cài"
        else -> entity.sourceType
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = fgColor
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$levelLabel (${entity.riskScore}/100)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = entity.summaryReason,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "$sourceLabel • ${formatter.format(Date(entity.createdAtEpochMs))}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
