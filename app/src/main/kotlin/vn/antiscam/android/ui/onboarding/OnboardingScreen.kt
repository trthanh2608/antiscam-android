package vn.antiscam.android.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.launch
import vn.antiscam.android.ui.theme.CardBorder
import vn.antiscam.android.ui.theme.CautionOnSurface
import vn.antiscam.android.ui.theme.CautionSurface
import vn.antiscam.android.ui.theme.CriticalRed
import vn.antiscam.android.ui.theme.HeroBlueEnd
import vn.antiscam.android.ui.theme.HeroBlueStart
import vn.antiscam.android.ui.theme.HighContrastText
import vn.antiscam.android.ui.theme.MutedText
import vn.antiscam.android.ui.theme.SafeOnSurface
import vn.antiscam.android.ui.theme.SafeSurface
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore
import vn.antiscam.core.data.security.PinHasher

@Composable
fun OnboardingScreen(preferencesDataStore: SecurityPreferencesDataStore, onCompleted: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = context as? LifecycleOwner
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(1) }
    var notifListenerEnabled by remember {
        mutableStateOf(PermissionChecker.isNotificationListenerEnabled(context))
    }
    var postNotifGranted by remember {
        mutableStateOf(PermissionChecker.isPostNotificationsGranted(context))
    }
    var emergencyPhone by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var confirmPinCode by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotifGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    notifListenerEnabled = PermissionChecker.isNotificationListenerEnabled(context)
                    postNotifGranted = PermissionChecker.isPostNotificationsGranted(context)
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Bước $currentStep / 4",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Thiết lập Lá Chắn Gia Đình",
                    style = MaterialTheme.typography.titleLarge,
                    color = HighContrastText
                )
                Text(
                    text = "Hoàn tất nhanh trong 1 phút để bảo vệ điện thoại bố mẹ.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText
                )
            }

            LinearProgressIndicator(
                progress = { currentStep / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            when (currentStep) {
                1 -> StepWelcomeCard()
                2 -> StepPermissionsCard(
                    notifListenerEnabled = notifListenerEnabled,
                    postNotifGranted = postNotifGranted,
                    onOpenListenerSettings = {
                        PermissionChecker.openNotificationListenerSettings(context)
                    },
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                3 -> StepEmergencyPhoneCard(
                    phone = emergencyPhone,
                    onPhoneChange = { input ->
                        emergencyPhone = input.filter { it.isDigit() }.take(11)
                        errorMessage = null
                    }
                )
                4 -> StepCreatePinCard(
                    pin = pinCode,
                    confirmPin = confirmPinCode,
                    onPinChange = { input ->
                        pinCode = input.filter { it.isDigit() }.take(4)
                        errorMessage = null
                    },
                    onConfirmPinChange = { input ->
                        confirmPinCode = input.filter { it.isDigit() }.take(4)
                        errorMessage = null
                    }
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CriticalRed
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 1) {
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            currentStep--
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                    ) {
                        Text("QUAY LẠI", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = {
                        when (currentStep) {
                            1, 2 -> currentStep++
                            3 -> {
                                if (emergencyPhone.length !in 9..11) {
                                    errorMessage = "Vui lòng nhập số điện thoại hợp lệ (9–11 số)."
                                } else {
                                    currentStep = 4
                                }
                            }
                            4 -> {
                                when {
                                    pinCode.length != 4 ->
                                        errorMessage = "Mã PIN phải gồm đúng 4 chữ số."
                                    pinCode != confirmPinCode ->
                                        errorMessage = "Mã PIN nhập lại chưa khớp."
                                    else -> {
                                        val hashed = PinHasher.hashPin(pinCode)
                                        scope.launch {
                                            preferencesDataStore.saveOnboardingConfig(
                                                emergencyPhoneNumber = emergencyPhone,
                                                pinHash = hashed.hashBase64,
                                                pinSalt = hashed.saltBase64
                                            )
                                            onCompleted()
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                ) {
                    Text(
                        text = if (currentStep == 4) "HOÀN TẤT" else "TIẾP TỤC",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun StepWelcomeCard() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HeroBlueStart, HeroBlueEnd)))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🛡️", fontSize = 36.sp)
                }
                Text(
                    text = "Lá chắn số cho gia đình Việt",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "Bảo vệ ông bà, bố mẹ trước tin nhắn, đường link và " +
                        "tệp .apk giả mạo.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Cam kết quyền riêng tư",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HighContrastText
                )
                Text(
                    text = "✓ Xử lý 100% cục bộ trên máy — không gửi tin nhắn đi đâu.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "✓ Tin nhắn bình thường chỉ quét tạm trên RAM, không lưu lại.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "✓ Chỉ người thiết lập (có mã PIN) mới mở được Cài đặt.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun StepPermissionsCard(
    notifListenerEnabled: Boolean,
    postNotifGranted: Boolean,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotifications: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (notifListenerEnabled) SafeSurface else CautionSurface,
                contentColor = if (notifListenerEnabled) SafeOnSurface else CautionOnSurface
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (notifListenerEnabled) {
                        "1. Đọc lướt thông báo: ĐÃ BẬT ✓"
                    } else {
                        "1. Đọc lướt thông báo: CHƯA BẬT"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Giúp tự động phát hiện tin nhắn SMS hoặc Zalo có link lừa đảo. " +
                        "Trạng thái tự cập nhật ngay khi bạn quay lại.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = onOpenListenerSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("MỞ CÀI ĐẶT CẤP QUYỀN", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (postNotifGranted) SafeSurface else CautionSurface,
                    contentColor = if (postNotifGranted) SafeOnSurface else CautionOnSurface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (postNotifGranted) {
                            "2. Hiện thông báo cảnh báo: ĐÃ BẬT ✓"
                        } else {
                            "2. Hiện thông báo cảnh báo: CHƯA BẬT"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!postNotifGranted) {
                        Button(
                            onClick = onRequestPostNotifications,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text(
                                text = "CHO PHÉP HIỆN CẢNH BÁO",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepEmergencyPhoneCard(phone: String, onPhoneChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Nhập số điện thoại người thân tin cậy (con/cháu):",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Khi gặp cảnh báo nguy hiểm, bố mẹ chỉ cần bấm 1 nút để mở sẵn bàn phím " +
                "gọi ngay cho số này.",
            style = MaterialTheme.typography.bodyLarge
        )
        OutlinedTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = {
                Text(
                    text = "Số điện thoại người thân",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            placeholder = {
                Text(
                    text = "Ví dụ: 0912345678",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            textStyle = MaterialTheme.typography.titleMedium,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StepCreatePinCard(
    pin: String,
    confirmPin: String,
    onPinChange: (String) -> Unit,
    onConfirmPinChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Đặt mã PIN 4 số khóa phần Cài đặt:",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Giúp bố mẹ không vô tình tắt lớp bảo vệ. Mã PIN được băm an toàn trên máy.",
            style = MaterialTheme.typography.bodyLarge
        )
        OutlinedTextField(
            value = pin,
            onValueChange = onPinChange,
            label = {
                Text(
                    text = "Nhập mã PIN (4 chữ số)",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            textStyle = MaterialTheme.typography.titleMedium,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = confirmPin,
            onValueChange = onConfirmPinChange,
            label = { Text("Nhập lại mã PIN", style = MaterialTheme.typography.bodyLarge) },
            textStyle = MaterialTheme.typography.titleMedium,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
