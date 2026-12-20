package vn.antiscam.android.ui.home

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalOnRed
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker

@Composable
fun HomeScreen(
    emergencyPhone: String,
    onOpenScanner: () -> Unit,
    onOpenAppGuardian: () -> Unit,
    onOpenRescue: () -> Unit,
    onOpenScamQuiz: () -> Unit,
    onOpenSafetyGuide: () -> Unit,
    onOpenFamilyGuardian: () -> Unit,
    onPracticeAlert: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = context as? LifecycleOwner
    var listenerEnabled by remember {
        mutableStateOf(PermissionChecker.isNotificationListenerEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    listenerEnabled = PermissionChecker.isNotificationListenerEnabled(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lá Chắn Gia Đình",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.height(52.dp)
                ) {
                    Text(
                        text = "Cài đặt 🔒",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (listenerEnabled) SafeSurface else CautionSurface,
                    contentColor = if (listenerEnabled) SafeOnSurface else CautionOnSurface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (listenerEnabled) {
                            "✓ ĐIỆN THOẠI ĐANG ĐƯỢC BẢO VỆ"
                        } else {
                            "⚠ CHƯA BẬT QUÉT THÔNG BÁO TỰ ĐỘNG"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (listenerEnabled) {
                            "Hoạt động 100% không cần mạng. " +
                                "Tin nhắn bình thường không bao giờ bị lưu lại."
                        } else {
                            "Bạn vẫn có thể dán tin nhắn để kiểm tra, hoặc bật quyền " +
                                "để máy tự cảnh báo khi có tin nhắn lạ."
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (!listenerEnabled) {
                        Button(
                            onClick = {
                                PermissionChecker.openNotificationListenerSettings(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text(
                                text = "BẬT BẢO VỆ TỰ ĐỘNG",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onOpenScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "🔍 KIỂM TRA TIN NHẮN / ĐƯỜNG LINK",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onOpenAppGuardian,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "🛡️ KIỂM TRA ỨNG DỤNG TRÊN MÁY",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onOpenRescue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CriticalRed,
                    contentColor = CriticalOnRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "🆘 CỨU HỘ KHẨN CẤP & CẨM NANG",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onOpenScamQuiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(
                    text = "🎓 LUYỆN NHẬN DIỆN LỪA ĐẢO (20 TÌNH HUỐNG)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onOpenSafetyGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = "📖 CẨM NANG PHÒNG TRÁNH LỪA ĐẢO",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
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

            OutlinedButton(
                onClick = onPracticeAlert,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = "🔊 TẬP DƯỢT CẢNH BÁO ĐỂ LÀM QUEN",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (emergencyPhone.isNotBlank()) {
                Button(
                    onClick = { PermissionChecker.openDialer(context, emergencyPhone) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeOnSurface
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

            Spacer(modifier = Modifier.height(4.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Mẹo nhanh bảo vệ gia đình",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "• Công an, Điện lực, Thuế KHÔNG bao giờ gửi link Zalo " +
                            "bắt cài tệp .apk.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "• Khi nhận được tin nhắn lạ từ Zalo hoặc trình duyệt, " +
                            "hãy bấm 'Chia sẻ' sang Lá Chắn Gia Đình để kiểm tra ngay.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
