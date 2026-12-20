# Hồ sơ Tuân thủ Google Play & Closed Testing 14 Ngày (`v1.0-rc1`)

> Tài liệu chuẩn bị đầy đủ hồ sơ phát hành **Offline VN Anti-Scam (`vn.antiscam.android`)** lên Google Play Closed Testing: kết quả build `.aab` bật R8/ProGuard, ma trận Data Safety, bản giải trình quyền nhạy cảm, kịch bản video 45 giây cho reviewer, nội dung cửa hàng song ngữ VN/EN, hướng dẫn ký keystore cục bộ và checklist 14 ngày. Mọi bước cần thao tác trên Google Play Console được đánh dấu trung thực là `PENDING_PLAY_CONSOLE_SUBMISSION`.

---

## 1. Kết quả Build Release & Kiểm tra Dung lượng (R8 / ProGuard)

- **Phiên bản**: `versionCode = 1` | `versionName = "1.0.0-rc1"`
- **SDK**: `minSdk = 26` | `targetSdk = 35` | `compileSdk = 35`
- **Tối ưu hóa**: `isMinifyEnabled = true`, `isShrinkResources = true` ([proguard-rules.pro](../app/proguard-rules.pro))
- **Cổng dung lượng**: `< 15 MB` (`15,728,640` bytes) — **ĐẠT**
- **Lệnh build đã xác thực**:
  ```powershell
  .\gradlew.bat ktlintCheck :core-security:test :core-security:jacocoTestCoverageVerification testDebugUnitTest assembleDebug bundleRelease assembleRelease --no-daemon --console=plain
  ```
- **Kết quả**: `BUILD SUCCESSFUL in 1m 21s` (`lintVitalRelease`, `minifyReleaseWithR8`, `shrinkBundleReleaseResources`, `ktlintCheck`, `94/94` unit tests, JaCoCo `98.92%` line coverage).

| Artifact | Đường dẫn | Kích thước (bytes) | Kích thước (MB) | Trạng thái |
|---|---|---:|---:|---|
| **Release App Bundle** | `app/build/outputs/bundle/release/app-release.aab` | `3,255,377` | **3.10 MB** | **PASS (`< 15 MB`)** |
| **Release APK (unsigned)** | `app/build/outputs/apk/release/app-release-unsigned.apk` | `1,371,089` | **1.31 MB** | **PASS** |
| **Debug APK** | `app/build/outputs/apk/debug/app-debug.apk` | `11,011,551` | **10.50 MB** | **PASS** |

> **Lưu ý về chữ ký release**: Tệp `app-release.aab` trên được build cục bộ khi chưa cấu hình `upload-keystore.jks` (tuyệt đối không lưu keystore vào repo). Xem Mục 6 để tạo keystore bên ngoài repo và ký bản nộp Play Console.

---

## 2. Ma trận Khai báo Google Play Data Safety

Khớp 100% với [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) và `app/src/main/AndroidManifest.xml` (không có quyền `INTERNET`).

| Câu hỏi Play Console | Câu trả lời | Lý do kỹ thuật |
|---|---|---|
| Ứng dụng có **thu thập** bất kỳ loại dữ liệu người dùng bắt buộc nào không? | **Không (`No`)** | Không có quyền `INTERNET`; không có server, analytics hay crash reporter. |
| Ứng dụng có **chia sẻ** dữ liệu người dùng với bên thứ ba không? | **Không (`No`)** | Không có SDK quảng cáo hay thư viện bên thứ ba gửi dữ liệu ra ngoài. |
| Dữ liệu được xử lý ở đâu? | **Chỉ trên thiết bị (`On-device only`)** | Quét thông báo RAM-only; lịch sử cảnh báo lưu cục bộ Room/DataStore (`allowBackup="false"`). |
| Người dùng có thể yêu cầu xóa dữ liệu không? | **Có — ngay trong ứng dụng** | Màn hình **Privacy Center** → nút **Xóa sạch dữ liệu (`Wipe All Data`)** (xác nhận PIN). |
| URL Chính sách Quyền riêng tư | `https://trthanh2608.github.io/antiscam-android/PRIVACY_POLICY` *(sau khi bật GitHub Pages)* | File nguồn: [PRIVACY_POLICY.md](../PRIVACY_POLICY.md). |

---

## 3. Giải trình Quyền Nhạy cảm (Copy-paste cho Play Console)

### 3.1. `QUERY_ALL_PACKAGES`
- **Tiếng Việt**: Ứng dụng có tính năng cốt lõi là phát hiện ứng dụng giả mạo cơ quan nhà nước/ngân hàng tại Việt Nam (như VNeID giả, EVN giả, ngân hàng giả) và nhận diện mã độc ngân hàng (Banking Trojan) xin tổ hợp quyền nguy hiểm (`Accessibility` + `Overlay` + `READ_SMS`). Vì vậy ứng dụng cần `QUERY_ALL_PACKAGES` để kiểm tra nguồn cài đặt, danh sách quyền và đối chiếu chữ ký số SHA-256 của toàn bộ ứng dụng đã cài trên máy — **hoàn toàn offline**, không gửi danh sách ứng dụng ra ngoài.
- **English**: Our app's core security purpose is anti-scam and anti-phishing protection for Vietnamese users. It requires `QUERY_ALL_PACKAGES` to inspect installed apps' install sources, declared permission matrices (detecting Banking Trojan combinations such as Accessibility + Overlay + SMS reading), and SHA-256 signing certificates against an on-device official Vietnamese app registry (government & banking apps). All scanning happens 100% offline; no package inventory ever leaves the device.

### 3.2. `FOREGROUND_SERVICE_SPECIAL_USE`
- **Tiếng Việt**: Dùng `specialUse` để duy trì dịch vụ bảo vệ ngoại tuyến theo thời gian thực (`ProtectionForegroundService`) theo dõi tệp `.apk` mới tải về (`FileObserver`/`MediaStore`) và sự kiện cài app mới (`PACKAGE_ADDED`), nhằm cảnh báo kịp thời trước khi nạn nhân cấp quyền cho mã độc. Không thể thay bằng `WorkManager` định kỳ vì cần cảnh báo gần như tức thì (`<= 2s`).
- **English**: The `specialUse` foreground service (`ProtectionForegroundService`) performs real-time offline monitoring for newly downloaded `.apk` files and newly installed packages (`PACKAGE_ADDED`). Periodic background schedulers like WorkManager cannot meet the real-time warning latency needed to intercept Banking Trojan installation attempts before users grant dangerous permissions.

### 3.3. `USE_FULL_SCREEN_INTENT`
- **Tiếng Việt**: Chỉ kích hoạt màn hình cảnh báo đỏ toàn màn hình (`FullScreenAlertActivity`) kèm giọng đọc tiếng Việt (TTS) khi phát hiện mối đe dọa mức `CRITICAL` (như tệp `.apk` giả VNeID hoặc Trojan ngân hàng) để giúp người lớn tuổi kịp thời dừng thao tác dù máy đang khóa hoặc đang mở ứng dụng khác.
- **English**: `USE_FULL_SCREEN_INTENT` is strictly reserved for `CRITICAL`-severity scam/malware alerts (e.g., fake VNeID APK or Banking Trojan permission combo). It displays a high-visibility warning screen with Vietnamese TTS so seniors stop before granting permissions or transferring money.

### 3.4. `BIND_NOTIFICATION_LISTENER_SERVICE` *(Tùy chọn)*
- **Tiếng Việt**: Người dùng chủ động bật trong Onboarding để quét nội dung thông báo SMS/Zalo trực tiếp **trên RAM** nhằm cảnh báo link lừa đảo mà không cần xin quyền `READ_SMS`. Thông báo sạch không bao giờ được lưu xuống ổ đĩa.
- **English**: Optional, user-granted permission enabling RAM-only scanning of incoming SMS/chat notifications for phishing links and scam scripts without requesting `READ_SMS`. Benign notifications are never persisted to disk.

---

## 4. Kịch bản Video Giải trình Quyền 45 Giây (Reviewer Demo Script)

| Thời gian | Màn hình / Thao tác | Lời dẫn / Chú thích tiếng Anh |
|---|---|---|
| `0:00–0:08` | Mở app → Onboarding bước 1–4 (bật Notification Listener, Notification, Full-Screen Intent) | "Offline VN Anti-Scam is a 100% offline scam shield with zero INTERNET permission." |
| `0:08–0:18` | Màn hình Home → mở Scanner → dán SMS giả VNeID → hiện báo cáo đỏ 4 câu hỏi | "Text scanner analyzes Vietnamese scam links and scripts completely on-device." |
| `0:18–0:30` | Mở App Guardian → chạm tab Quét ứng dụng → minh họa kiểm tra nguồn cài & quyền (`QUERY_ALL_PACKAGES` & `FGS specialUse`) | "QUERY_ALL_PACKAGES & foreground service detect sideloaded Banking Trojans and fake government/bank APKs offline." |
| `0:30–0:39` | Chạm *"Thử cảnh báo giả"* trên Home → bật `FullScreenAlertActivity` + TTS `vi-VN` (`USE_FULL_SCREEN_INTENT`) + giữ 3s tắt | "USE_FULL_SCREEN_INTENT warns seniors immediately on CRITICAL threats with Vietnamese TTS and one-tap ACTION_DIAL rescue." |
| `0:39–0:45` | Mở Privacy Center → minh họa Wipe All Data & tắt Airplane Mode vẫn hoạt động | "Zero data collected or shared. Users can wipe all local alerts anytime." |

---

## 5. Nội dung Store Listing Song ngữ (VN & EN)

### 5.1. Tiếng Việt (Mặc định)
- **App Name**: `Lá chắn chống lừa đảo VN` *(25/30 ký tự)*
- **Short Description**: `Lá chắn chống lừa đảo SMS, link và APK giả mạo — 100% offline, không theo dõi.` *(78/80 ký tự)*
- **Full Description**:
  > **Lá chắn số cho gia đình Việt — bảo vệ ông bà, bố mẹ trước chiêu trò lừa đảo mạng mà không gửi tin nhắn đi bất kỳ đâu.**
  >
  > **100% Offline & Quyền riêng tư tuyệt đối**
  > - Bản v1.0 không yêu cầu quyền `INTERNET`, không quảng cáo, không theo dõi người dùng.
  > - Không dùng quyền Trợ năng (`AccessibilityService`) và không đọc trực tiếp hộp thư SMS (`READ_SMS`).
  > - Thông báo SMS/Zalo sạch chỉ quét trên RAM và không bao giờ lưu xuống ổ đĩa.
  >
  > **Tính năng bảo vệ cốt lõi**
  > - **Quét tin nhắn & đường link lừa đảo**: Phát hiện link giả mạo `.gov.vn`, rút gọn, kịch bản giả Công an, VNeID, EVN, Thuế, Ngân hàng, Shipper, người thân đổi số.
  > - **Giải thích dễ hiểu bằng tiếng Việt**: Chữ to, tương phản cao, trả lời rõ 4 câu hỏi (Có nguy hiểm không? Vì sao? Hậu quả gì? Nên làm gì?).
  > - **Lá chắn APK & Banking Trojan**: Phát hiện tệp `.apk` cài ngoài Google Play giả danh ứng dụng chính chủ VN hoặc xin tổ hợp quyền nguy hiểm.
  > - **Cảnh báo đỏ & Gọi người thân 1 chạm**: Toàn màn hình kèm giọng đọc tiếng Việt (TTS) và nút quay số gọi nhanh (`ACTION_DIAL`).

### 5.2. English
- **App Name**: `Offline VN Anti-Scam Shield` *(27/30 chars)*
- **Short Description**: `100% offline anti-scam shield for VN SMS, links & fake APKs. Zero tracking.` *(75/80 chars)*
- **Full Description**:
  > A privacy-first, 100% offline Android shield protecting Vietnamese families and seniors from phishing SMS, fake government/bank links, and sideloaded Banking Trojan APKs.
  >
  > - **Zero Network (`v1.0`)**: No `INTERNET` permission, no ads, no analytics, no telemetry.
  > - **RAM-Only Scanning**: Benign notifications are never written to disk.
  > - **Vietnamese Scam Engine**: Detects typosquatting, fake `.gov.vn`/bank URLs, and 8 common VN scam scenarios with plain-language explanations.
  > - **APK & Permission Guardian**: Flags sideloaded `.apk` files, impersonated official VN apps, and lethal Banking Trojan permission combos.
  > - **Senior-Friendly Alerts**: Large text (`>= 20sp`), red full-screen alerts with Vietnamese TTS, and one-tap `ACTION_DIAL` family rescue.

### 5.3. Checklist Tài sản Đồ họa CH Play
- [ ] App Icon `512x512` PNG (32-bit, không bo góc sẵn) — `PENDING_ASSET_DESIGN`
- [ ] Feature Graphic `1024x500` PNG/JPG — `PENDING_ASSET_DESIGN`
- [ ] 4–6 ảnh chụp màn hình điện thoại `1080x1920` (Home, Scanner kết quả đỏ, App Guardian, Full-Screen Alert, Rescue, Privacy Center) — `PENDING_REAL_DEVICE_CAPTURE`
- [ ] Video giải trình quyền 45s (upload YouTube Unlisted) — `PENDING_RECORDING`

---

## 6. Hướng dẫn Tạo Upload Keystore & Ký Bản `.aab` (Lưu Ngoài Repo)

> **CẢNH BÁO**: Tuyệt đối không commit `upload-keystore.jks` hoặc `keystore.properties` lên Git (đã được chặn trong `.gitignore`). Sao lưu keystore + mật khẩu ở ít nhất 2 nơi an toàn.

1. Tạo keystore **bên ngoài thư mục repo** (ví dụ `D:\antiscam-secrets\upload-keystore.jks`):
   ```powershell
   New-Item -ItemType Directory -Force D:\antiscam-secrets
   & "C:\Program Files\Microsoft\jdk-21.0.9.10-hotspot\bin\keytool.exe" -genkeypair `
     -v -keystore D:\antiscam-secrets\upload-keystore.jks `
     -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Tạo file `d:\antiscam\antiscam-android\keystore.properties` (đã bị `.gitignore` bỏ qua) **hoặc** truyền biến môi trường CI (`ANTISCAM_KEYSTORE_PATH`, `ANTISCAM_KEYSTORE_PASSWORD`, `ANTISCAM_KEY_ALIAS`, `ANTISCAM_KEY_PASSWORD`):
   ```properties
   storeFile=D:/antiscam-secrets/upload-keystore.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=upload
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. Build lại `.aab` đã ký:
   ```powershell
   .\gradlew.bat bundleRelease --no-daemon --console=plain
   ```
   Tệp ký hoàn chỉnh nằm tại `app/build/outputs/bundle/release/app-release.aab`.

---

## 7. Checklist Nộp Closed Testing 14 Ngày (Play Console)

| Hạng mục | Yêu cầu | Trạng thái |
|---|---|---|
| Release `.aab` bật R8/ProGuard (`< 15 MB`) | `3.10 MB` (`app-release.aab`) | **DONE (chờ ký keystore)** |
| Chính sách Quyền riêng tư song ngữ VN–EN | [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) | **DONE** |
| Khai báo Data Safety & giải trình 4 quyền nhạy cảm | Mục 2 & Mục 3 tài liệu này | **DONE (sẵn sàng điền)** |
| Bật GitHub Pages host `PRIVACY_POLICY.md` | Repo Settings → Pages → Branch `main` | `PENDING_PLAY_CONSOLE_SUBMISSION` |
| Tạo Upload Keystore ngoài repo & ký `v1.0.0-rc1` | Mục 6 tài liệu này | `PENDING_PLAY_CONSOLE_SUBMISSION` |
| Chụp bộ ảnh CH Play + quay video 45s | Mục 4 & Mục 5.3 tài liệu này | `PENDING_PLAY_CONSOLE_SUBMISSION` |
| Mời `>= 15` tester (duy trì `>= 12` active liên tục 14 ngày) | Google Play Closed Testing | `PENDING_PLAY_CONSOLE_SUBMISSION` |
| Kết quả thực đo 48h trên máy thật OEM (Samsung/Xiaomi/Oppo) | [06_TEST_PLAN_OEM.md](06_TEST_PLAN_OEM.md) | `PENDING_REAL_DEVICE_RUN` |
