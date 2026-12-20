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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.core.data.local.entity.CustomRuleEntity
import vn.antiscam.core.data.repository.PrivacyVaultRepository

private enum class TrustTab(val label: String) {
    BLACKLIST("DS Chặn"),
    WHITELIST("Tên miền Tin cậy"),
    TRUSTED_APPS("App Tin cậy")
}

@Composable
fun TrustRulesScreen(repository: PrivacyVaultRepository, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val blacklist by repository.observeBlacklist().collectAsState(initial = emptyList())
    val whitelist by repository.observeWhitelist().collectAsState(initial = emptyList())
    val trustedApps by repository.observeTrustedApps().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableStateOf(TrustTab.BLACKLIST) }
    var newEntryText by remember { mutableStateOf("") }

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
                    text = "Danh sách Chặn / Tin cậy",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrustTab.entries.forEach { tab ->
                    val modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                    if (selectedTab == tab) {
                        Button(onClick = { selectedTab = tab }, modifier = modifier) {
                            Text(tab.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedTab = tab },
                            modifier = modifier
                        ) {
                            Text(tab.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (selectedTab != TrustTab.TRUSTED_APPS) {
                val hint = if (selectedTab == TrustTab.BLACKLIST) {
                    "Nhập tên miền hoặc SĐT muốn chặn"
                } else {
                    "Nhập tên miền chính chủ tin cậy"
                }
                val ruleType = if (selectedTab == TrustTab.BLACKLIST) {
                    PrivacyVaultRepository.TYPE_BLACKLIST
                } else {
                    PrivacyVaultRepository.TYPE_WHITELIST
                }

                OutlinedTextField(
                    value = newEntryText,
                    onValueChange = { newEntryText = it },
                    label = { Text(hint, style = MaterialTheme.typography.bodyLarge) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val candidate = newEntryText
                        newEntryText = ""
                        scope.launch {
                            repository.addCustomRule(ruleType, candidate)
                        }
                    },
                    enabled = newEntryText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = if (selectedTab == TrustTab.BLACKLIST) {
                            "THÊM VÀO DANH SÁCH CHẶN"
                        } else {
                            "THÊM TÊN MIỀN TIN CẬY"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            when (selectedTab) {
                TrustTab.BLACKLIST -> RuleListSection(
                    items = blacklist,
                    isBlacklist = true,
                    emptyMessage = "Chưa có URL hoặc số điện thoại nào trong danh sách chặn.",
                    onDelete = { id -> scope.launch { repository.deleteCustomRule(id) } }
                )
                TrustTab.WHITELIST -> RuleListSection(
                    items = whitelist,
                    isBlacklist = false,
                    emptyMessage = "Chưa có tên miền tin cậy tự thêm nào.",
                    onDelete = { id -> scope.launch { repository.deleteCustomRule(id) } }
                )
                TrustTab.TRUSTED_APPS -> {
                    if (trustedApps.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = SafeSurface,
                                contentColor = SafeOnSurface
                            )
                        ) {
                            Text(
                                text = "Chưa có ứng dụng nào được đánh dấu Tin cậy. " +
                                    "Bạn có thể thêm trong màn hình Kiểm tra Ứng dụng.",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        trustedApps.forEach { app ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = SafeSurface,
                                    contentColor = SafeOnSurface
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                repository.removeTrustedApp(app.packageName)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                    ) {
                                        Text(
                                            text = "BỎ TIN CẬY",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleListSection(
    items: List<CustomRuleEntity>,
    isBlacklist: Boolean,
    emptyMessage: String,
    onDelete: (Long) -> Unit
) {
    val bgColor = if (isBlacklist) CriticalRed else SafeSurface
    val fgColor = if (isBlacklist) CriticalOnRed else SafeOnSurface

    if (items.isEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(20.dp)
            )
        }
        return
    }

    items.forEach { rule ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = bgColor,
                contentColor = fgColor
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rule.value,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onDelete(rule.id) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Xóa", style = MaterialTheme.typography.bodyLarge, color = fgColor)
                }
            }
        }
    }
}
