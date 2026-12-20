package vn.antiscam.android.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import vn.antiscam.android.ui.theme.CardBorder
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.FeatureActionCard
import vn.antiscam.android.ui.theme.HeroAmberEnd
import vn.antiscam.android.ui.theme.HeroAmberStart
import vn.antiscam.android.ui.theme.HeroBlueEnd
import vn.antiscam.android.ui.theme.HeroBlueStart
import vn.antiscam.android.ui.theme.HeroGreenEnd
import vn.antiscam.android.ui.theme.HeroGreenStart
import vn.antiscam.android.ui.theme.HighContrastText
import vn.antiscam.android.ui.theme.MutedText
import vn.antiscam.android.ui.theme.PrimaryShieldBlue
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SectionLabel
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

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(HeroBlueStart, HeroBlueEnd))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🛡️", fontSize = 24.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lá Chắn Gia Đình",
                        style = MaterialTheme.typography.titleLarge,
                        color = HighContrastText
                    )
                    Text(
                        text = "An toàn cho bố mẹ • v2.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText
                    )
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "⚙️ Cài đặt",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HighContrastText
                    )
                }
            }

            HeroProtectionCard(
                listenerEnabled = listenerEnabled,
                onEnableListener = {
                    PermissionChecker.openNotificationListenerSettings(context)
                }
            )

            if (emergencyPhone.isNotBlank()) {
                Card(
                    onClick = { PermissionChecker.openDialer(context, emergencyPhone) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SafeOnSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "📞", fontSize = 24.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gọi người thân ngay",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = emergencyPhone,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = "GỌI ›",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            SectionLabel("Bảo vệ chủ động")

            FeatureActionCard(
                badgeEmoji = "🔍",
                badgeBg = Color(0xFFDCE8FF),
                title = "Kiểm tra tin nhắn & link",
                subtitle = "Dán hoặc chia sẻ từ SMS, Zalo để quét ngay",
                onClick = onOpenScanner
            )

            FeatureActionCard(
                badgeEmoji = "📱",
                badgeBg = Color(0xFFE0F2FE),
                title = "Kiểm tra ứng dụng trên máy",
                subtitle = "Phát hiện app giả mạo VNeID, ngân hàng, .apk lạ",
                onClick = onOpenAppGuardian
            )

            SectionLabel("Khẩn cấp & Gia đình")

            FeatureActionCard(
                badgeEmoji = "🆘",
                badgeBg = Color(0xFFFEE2E2),
                title = "Cứu hộ khẩn cấp",
                subtitle = "Hướng dẫn khi lỡ bấm link & gọi 113, ngân hàng",
                accentBorder = CriticalRed.copy(alpha = 0.35f),
                containerColor = Color(0xFFFFF8F8),
                onClick = onOpenRescue
            )

            FeatureActionCard(
                badgeEmoji = "👨\u200D👩\u200D👧",
                badgeBg = Color(0xFFDCFCE7),
                title = "Liên kết gia đình (Opt-in)",
                subtitle = "Ghép đôi QR/6 số với tối đa 3 người thân tin cậy",
                onClick = onOpenFamilyGuardian
            )

            SectionLabel("Luyện tập & Phòng tránh")

            FeatureActionCard(
                badgeEmoji = "🎓",
                badgeBg = Color(0xFFEDE9FE),
                title = "Luyện nhận diện lừa đảo",
                subtitle = "20 tình huống SMS/Zalo có đọc giọng nói tiếng Việt",
                onClick = onOpenScamQuiz
            )

            FeatureActionCard(
                badgeEmoji = "📖",
                badgeBg = Color(0xFFFEF3C7),
                title = "Cẩm nang phòng tránh",
                subtitle = "9 mẹo dễ nhớ, không thuật ngữ khó hiểu",
                onClick = onOpenSafetyGuide
            )

            FeatureActionCard(
                badgeEmoji = "🔊",
                badgeBg = Color(0xFFE2E8F0),
                title = "Tập dượt cảnh báo đỏ",
                subtitle = "Nghe thử chuông đọc cảnh báo để làm quen",
                onClick = onPracticeAlert
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, PrimaryShieldBlue.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "💡 Mẹo nhanh bảo vệ gia đình",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "• Công an, Điện lực, Thuế KHÔNG bao giờ gửi link Zalo " +
                            "bắt cài tệp .apk.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = HighContrastText
                    )
                    Text(
                        text = "• Khi gặp tin nhắn lạ, bấm 'Chia sẻ' sang " +
                            "Lá Chắn Gia Đình để kiểm tra ngay.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = HighContrastText
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun HeroProtectionCard(listenerEnabled: Boolean, onEnableListener: () -> Unit) {
    val gradientColors = if (listenerEnabled) {
        listOf(HeroGreenStart, HeroGreenEnd)
    } else {
        listOf(HeroAmberStart, HeroAmberEnd)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (listenerEnabled) "✓" else "⚠", fontSize = 28.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (listenerEnabled) {
                            "ĐANG ĐƯỢC BẢO VỆ"
                        } else {
                            "CẦN BẬT TỰ ĐỘNG QUÉT"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (listenerEnabled) {
                            "Quét thông báo trên RAM • Không lưu tin sạch"
                        } else {
                            "Chạm nút dưới để tự cảnh báo tin nhắn lạ"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            if (!listenerEnabled) {
                Button(
                    onClick = onEnableListener,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = HeroAmberStart
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = "BẬT BẢO VỆ TỰ ĐỘNG",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
