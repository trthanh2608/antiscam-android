package vn.antiscam.android.ui.guardian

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.launch
import vn.antiscam.android.guardian.AppRiskGroup
import vn.antiscam.android.guardian.AuditedAppItem
import vn.antiscam.android.guardian.InstalledAppsScanner
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.local.dao.TrustedAppDao
import vn.antiscam.core.data.local.entity.TrustedAppEntity
import vn.antiscam.core.security.analyzer.PackageSecurityAuditor

@Composable
fun AppGuardianScreen(
    auditor: PackageSecurityAuditor,
    trustedAppDao: TrustedAppDao,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trustedEntities by trustedAppDao.observeAll().collectAsState(initial = emptyList())
    val trustedSet = remember(trustedEntities) {
        trustedEntities.map { it.packageName }.toSet()
    }

    var isScanning by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<AuditedAppItem>>(emptyList()) }
    var selectedGroup by remember { mutableStateOf(AppRiskGroup.DANGEROUS) }
    var scanTrigger by remember { mutableIntStateOf(0) }
    var hasResumedOnce by remember { mutableStateOf(false) }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    if (hasResumedOnce) {
                        scanTrigger++
                    } else {
                        hasResumedOnce = true
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }

    LaunchedEffect(trustedSet, scanTrigger) {
        isScanning = true
        items = InstalledAppsScanner.scanInstalledApps(
            context = context,
            auditor = auditor,
            trustedPackages = trustedSet
        )
        isScanning = false
    }

    val dangerousCount = items.count { it.group == AppRiskGroup.DANGEROUS }
    val cautionCount = items.count { it.group == AppRiskGroup.CAUTION }
    val trustedCount = items.count { it.group == AppRiskGroup.TRUSTED }
    val filteredItems = items.filter { it.group == selectedGroup }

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
                    text = "Ứng dụng trên máy",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = { scanTrigger++ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("QUÉT LẠI ỨNG DỤNG", style = MaterialTheme.typography.labelLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipButton(
                    label = "Nguy hiểm ($dangerousCount)",
                    selected = selectedGroup == AppRiskGroup.DANGEROUS,
                    onClick = { selectedGroup = AppRiskGroup.DANGEROUS },
                    modifier = Modifier.weight(1f)
                )
                FilterChipButton(
                    label = "Chú ý ($cautionCount)",
                    selected = selectedGroup == AppRiskGroup.CAUTION,
                    onClick = { selectedGroup = AppRiskGroup.CAUTION },
                    modifier = Modifier.weight(1f)
                )
                FilterChipButton(
                    label = "Tin cậy ($trustedCount)",
                    selected = selectedGroup == AppRiskGroup.TRUSTED,
                    onClick = { selectedGroup = AppRiskGroup.TRUSTED },
                    modifier = Modifier.weight(1f)
                )
            }

            if (isScanning) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Đang kiểm tra các ứng dụng trên máy...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else if (filteredItems.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SafeSurface,
                        contentColor = SafeOnSurface
                    )
                ) {
                    Text(
                        text = "Không có ứng dụng nào trong nhóm này.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                filteredItems.forEach { item ->
                    AuditedAppCard(
                        item = item,
                        onOpenAppSettings = {
                            PermissionChecker.openAppDetailsSettings(
                                context,
                                item.input.packageName
                            )
                        },
                        onOpenAccessibility = {
                            PermissionChecker.openAccessibilitySettings(context)
                        },
                        onUninstall = {
                            PermissionChecker.requestUninstallPackage(
                                context,
                                item.input.packageName
                            )
                        },
                        onToggleTrust = {
                            scope.launch {
                                if (item.input.isUserTrusted) {
                                    trustedAppDao.deleteByPackageName(item.input.packageName)
                                } else {
                                    trustedAppDao.insert(
                                        TrustedAppEntity(
                                            packageName = item.input.packageName,
                                            appLabel = item.input.appLabel,
                                            addedAtEpochMs = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(56.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(56.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AuditedAppCard(
    item: AuditedAppItem,
    onOpenAppSettings: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onUninstall: () -> Unit,
    onToggleTrust: () -> Unit
) {
    val (bgColor, fgColor, badgeText) = when (item.group) {
        AppRiskGroup.DANGEROUS -> Triple(
            CriticalRed,
            CriticalOnRed,
            "🚨 NGUY HIỂM (${item.report.score}/100)"
        )
        AppRiskGroup.CAUTION -> Triple(
            CautionSurface,
            CautionOnSurface,
            "⚠ CẦN CHÚ Ý (${item.report.score}/100)"
        )
        AppRiskGroup.TRUSTED -> Triple(
            SafeSurface,
            SafeOnSurface,
            "✓ TIN CẬY (${item.report.score}/100)"
        )
    }

    val hasAccessibility = item.report.triggeredSignalIds.contains("APK-03")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = fgColor
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = badgeText, style = MaterialTheme.typography.titleMedium)
            Text(text = item.input.appLabel, style = MaterialTheme.typography.titleLarge)
            Text(text = item.sourceLabelVi, style = MaterialTheme.typography.bodyLarge)

            if (item.group != AppRiskGroup.TRUSTED) {
                item.report.reasons.forEach { reason ->
                    Text(text = "• $reason", style = MaterialTheme.typography.bodyLarge)
                }

                if (item.permissionExplanationsVi.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ý nghĩa các quyền nhạy cảm:",
                        style = MaterialTheme.typography.titleMedium
                    )
                    item.permissionExplanationsVi.forEach { exp ->
                        Text(text = "• $exp", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                if (hasAccessibility) {
                    Button(
                        onClick = onOpenAccessibility,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafeSurface,
                            contentColor = SafeOnSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text(
                            text = "TẮT QUYỀN ĐIỀU KHIỂN MÀN HÌNH",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Button(
                    onClick = onOpenAppSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeSurface,
                        contentColor = SafeOnSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = "MỞ TRANG THU HỒI QUYỀN",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onUninstall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = "GỠ CÀI ĐẶT ỨNG DỤNG",
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleTrust,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (item.input.isUserTrusted) {
                        "BỎ ĐÁNH DẤU TIN CẬY"
                    } else {
                        "ĐÁNH DẤU ỨNG DỤNG TIN CẬY"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = fgColor
                )
            }
        }
    }
}
