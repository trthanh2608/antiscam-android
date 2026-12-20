# Kế hoạch Kiểm thử Bảo mật & Hardening 48h trên Máy OEM (`v1.0`)

> Tài liệu này ghi nhận kết quả kiểm thử tự động thực tế của dự án **Offline VN Anti-Scam** và cung cấp quy trình kiểm thử thực tế 48 giờ trên thiết bị thật (Samsung One UI, Xiaomi HyperOS/MIUI, Oppo ColorOS). Mọi chỉ số đo trên thiết bị thật chưa chạy đều được đánh dấu trung thực là `PENDING_REAL_DEVICE_RUN` — tuyệt đối không bịa số liệu.

---

## 1. Tổng quan Kiểm thử Tự động (Automated Verification)

Lệnh kiểm chứng chuẩn (CI & local):

```powershell
.\gradlew.bat ktlintCheck :core-security:test :core-security:jacocoTestCoverageVerification testDebugUnitTest assembleDebug --no-daemon --console=plain
```

### 1.1. Kết quả Unit Test theo Module

| Module | Bộ test | Số test | Fail / Error / Skip | Trạng thái |
|---|---|---:|---|---|
| `:core-security` | `UrlAnalyzerTest` (`URL-01..12`, whitelist, private IP, deep subdomain, shortener) | 13 | 0 / 0 / 0 | PASS |
| `:core-security` | `PackageSecurityAuditorTest` (`APK-01..09`, `InstallSourceClassifier`) | 11 | 0 / 0 / 0 | PASS |
| `:core-security` | `AppImpersonationDetectorTest` (`IMP-01..05`, SHA-256 pinning, system skip) | 9 | 0 / 0 / 0 | PASS |
| `:core-security` | `TextPsychologyAnalyzerTest` (`PSY-01..10`, OTP disclaimer, news suppression) | 9 | 0 / 0 / 0 | PASS |
| `:core-security` | `VnScenarioMatcherTest` (`SCN-01..08`, benign notice guards) | 9 | 0 / 0 / 0 | PASS |
| `:core-security` | `RiskScoreAggregatorTest` (group caps, synergy, `IMP-02`/`APK-08`/`URL-12` overrides) | 9 | 0 / 0 / 0 | PASS |
| `:core-security` | `TextNormalizerTest` (NFC, folding tiếng Việt, confusables, mixed-script, Levenshtein) | 8 | 0 / 0 / 0 | PASS |
| `:core-security` | `ExplainabilityFormatterTest` (giải thích 4 câu hỏi tiếng Việt dễ hiểu) | 7 | 0 / 0 / 0 | PASS |
| `:core-security` | `ScamBenchmark60Test` (60 mẫu: 40 lừa đảo + 20 hợp lệ) | 1 | 0 / 0 / 0 | PASS |
| **Tổng `:core-security`** | **9 test classes (JUnit 5)** | **76** | **0 / 0 / 0** | **PASS (mục tiêu `>= 60`)** |
| `:core-data` | `PinHasherTest` (2), `PrivacyVaultRepositoryTest` (2) | 4 | 0 / 0 / 0 | PASS |
| `:app` | `AlertSpeechBuilderTest` (2), `ApkScanDebouncerTest` (2), `ManifestComplianceTest` (1), `OemAutoStartGuideTest` (1), `IncidentPlaybookRepositoryTest` (2), `NotificationCooldownTrackerTest` (3), `ShareIntentExtractorTest` (3) | 14 | 0 / 0 / 0 | PASS |
| **Toàn dự án** | **18 test classes** | **94** | **0 / 0 / 0** | **PASS** |

### 1.2. Độ bao phủ JaCoCo (`:core-security`)

Nguồn báo cáo: `core-security/build/reports/jacoco/test/jacocoTestReport.xml`.
Cổng CI bắt buộc (`jacocoTestCoverageVerification`): **Line coverage `>= 80%`**.

| Metric | Covered / Total | Tỷ lệ |
|---|---:|---:|
| **LINE** | 1562 / 1579 | **98.92%** *(đạt cổng `>= 80%`)* |
| **INSTRUCTION** | 8028 / 8332 | **96.35%** |
| **BRANCH** | 637 / 777 | **81.98%** |
| **CLASS** | 25 / 28 | **89.29%** |
| **METHOD** | 151 / 191 | **79.06%** |
| **COMPLEXITY** | 417 / 583 | **71.53%** |

### 1.3. Benchmark 60 Mẫu Lừa đảo VN (`ScamBenchmark60Test`)

Chạy thực tế trên JVM (JDK 21):
- **Recall (`HIGH` / `CRITICAL` trên 40 mẫu lừa đảo)**: **92.5% (37/40)**
- **False Positive (trên 20 mẫu hợp lệ)**: **0.0% (0/20)**
- **Độ trễ trung bình mỗi lần quét**: **0.67 ms**
- **3 mẫu dưới ngưỡng `HIGH` (nhưng vẫn gắn cờ `CAUTION` — không bỏ sót thành `SAFE`)**:
  - `#31`: điểm `35` — `[URL-07, SCN-06]` (link rút gọn + shipper)
  - `#32`: điểm `37` — `[PSY-01, SCN-08]` (giả người thân thúc ép thuần văn bản)
  - `#33`: điểm `37` — `[PSY-01, SCN-08]` (giả người thân thúc ép thuần văn bản)

### 1.4. Kiểm tra Tuân thủ Mã nguồn & Quyền Android

- `ktlintCheck`: **PASS** (`:core-security`, `:core-data`, `:app`).
- `ManifestComplianceTest`: **PASS** — v1.0 không chứa `INTERNET`, `BIND_ACCESSIBILITY_SERVICE`, `CALL_PHONE`, `READ_SMS`; `ScamNotificationListener` cấu hình `exported="true"` + `BIND_NOTIFICATION_LISTENER_SERVICE`; `android:allowBackup="false"`.
- `assembleDebug`: **PASS** (`app/build/outputs/apk/debug/app-debug.apk`).

---

## 2. Ma trận Kiểm thử APK Giả mạo & Banking Trojan (`APK-01..09`, `IMP-01..05`)

| Mã kịch bản | Tình huống kiểm thử | Tín hiệu kỳ vọng | Mức cảnh báo | Kết quả Unit Test |
|---|---|---|---|---|
| **M2-T01** | App sideload từ Zalo/Chrome xin `Accessibility` + `Overlay` + `READ_SMS` + `DeviceAdmin` | `APK-01`, `APK-03`, `APK-04`, `APK-05`, `APK-07`, `APK-08` | `CRITICAL` (`>= 85`) | PASS |
| **M2-T02** | Tệp `.apk` chưa cài (`isPreinstallApkArchive = true`) xin quyền Trojan | `APK-02`, `APK-08` | `CRITICAL` (`>= 85`) | PASS |
| **M2-T03** | App giả tên hiển thị `"VNeID Dịch vụ công"` + package `com.fake.vneid.update` | `IMP-01`, `IMP-03` | `CRITICAL` (`>= 85`) | PASS |
| **M2-T04** | App giả tên ngân hàng `"Vietcombank Digibank"` với package sai | `IMP-01` | `HIGH`/`CRITICAL` | PASS |
| **M2-T05** | Package trùng `com.vnid` nhưng **sai SHA-256** (kể cả khi user đã Trust) | `IMP-02` | `CRITICAL` (`>= 90`) | PASS |
| **M2-T06** | Package nhái token (`com.vneid.helper`) không trùng tên hiển thị | `IMP-03` | `CAUTION`+ (tăng mạnh khi sideload) | PASS |
| **M2-T07** | App sideload có từ khóa cơ quan nhà nước (`"Công an hỗ trợ định danh"`) | `IMP-04` | `HIGH` (cộng synergy `+15`) | PASS |
| **M2-T08** | Tệp `.apk` chưa cài giả VNeID, chưa có chữ ký xác thực | `IMP-05` | `CRITICAL` (`>= 85`) | PASS |
| **M2-T09** | Tệp `.apk` chưa cài trùng package và **khớp SHA-256 ghim** | Không phát `IMP-02`/`IMP-05` | `SAFE` (nếu không xin quyền lạ) | PASS |
| **M2-T10** | App cài từ Google Play không xin quyền nguy hiểm | Không tín hiệu | `SAFE` (`0`) | PASS |
| **M2-T11** | App hệ thống / app nhắn tin mặc định (`com.google.android.apps.messaging`) | Bỏ qua `APK-05` | `SAFE` | PASS |
| **M2-T12** | Package obfuscated (không có nguyên âm, `>= 12` ký tự) hoặc `isDebuggable` | `APK-09` | `CAUTION` (kèm cờ phụ) | PASS |

> **Ghi chú trung thực về SHA-256 Play Store**: 23 ứng dụng trong `OfficialVnAppsRegistry` hiện để `sha256CertDigests = emptySet()` cho đến khi trích xuất hash thật từ APK/AAB chính thức bằng `apksigner` / `keytool`. Không sử dụng hash giả lập trong bản sản phẩm.

---

## 3. Quy trình Hardening 48 Giờ trên Thiết bị Thật (OEM Matrix)

### 3.1. Điều kiện Tiên quyết

- Build debug hoặc release staging được cài trên ít nhất 3 dòng máy OEM phổ biến tại Việt Nam:
  1. **Samsung One UI** (Android 13–15)
  2. **Xiaomi HyperOS / MIUI** (Android 13–14)
  3. **Oppo ColorOS** (Android 13–14)
- Hoàn tất Onboarding 4 bước: cấp quyền Notification Listener, Full-Screen Intent (Android 14+), POST_NOTIFICATIONS, và làm theo hướng dẫn `OemAutoStartGuide` (tắt tối ưu pin / bật Tự khởi chạy / khóa ứng dụng ở Recents).
- Cắm sạc đầy 100% trước khi rút cáp bắt đầu đo 48h.

### 3.2. Các Bước Kiểm tra & Lệnh ADB Hỗ trợ

1. **Reset thống kê pin trước khi bắt đầu**:
   ```bash
   adb shell dumpsys batterystats --reset
   ```
2. **Kiểm tra trạng thái Foreground Service & Notification Listener đang chạy**:
   ```bash
   adb shell dumpsys activity services vn.antiscam.android
   adb shell dumpsys notification | grep -A 5 "ScamNotificationListener"
   ```
3. **Giả lập Doze Mode sâu (Deep Doze) để kiểm tra khả năng sống sót**:
   ```bash
   adb shell dumpsys deviceidle force-idle
   # Chờ 15 phút, gửi thông báo lừa đảo thử nghiệm hoặc tải file .apk mẫu vào Download/
   adb shell dumpsys deviceidle unforce
   ```
4. **Kiểm tra tự khôi phục sau khi khởi động lại máy (`BootReceiver`)**:
   ```bash
   adb reboot
   # Đợi 60 giây sau khi mở khóa màn hình rồi kiểm tra lại:
   adb shell dumpsys activity services vn.antiscam.android
   ```
5. **Đo độ trễ phát hiện tệp `.apk` tải về (mục tiêu `<= 2 giây`)**:
   - Sao chép 1 tệp `.apk` thử nghiệm (vô hại, tự đóng gói debug) vào `/sdcard/Download/`.
   - Ghi lại thời gian từ lúc file hoàn tất đến khi thông báo cảnh báo xuất hiện.
6. **Đo độ trễ Cảnh báo đỏ toàn màn hình + TTS tiếng Việt (mục tiêu `<= 2 giây`)**:
   - Chạm nút *"Thử cảnh báo giả"* trên màn hình Home hoặc gửi tin nhắn mẫu mức `CRITICAL`.
   - Kiểm tra màn hình `FullScreenAlertActivity` bật trên màn hình khóa, chặn nút Back đơn, giữ 3 giây để tắt, và phát giọng đọc `vi-VN`.
7. **Kiểm tra hiển thị Accessibility (`1.5x` font scale)**:
   ```bash
   adb shell settings put system font_scale 1.5
   # Mở lần lượt: Home, Scanner, App Guardian, Rescue, Alert History, Trust Rules, Privacy Center
   # Sau khi kiểm tra xong đặt lại:
   adb shell settings put system font_scale 1.0
   ```
8. **Thu thập mức tiêu thụ pin sau 48 giờ (mục tiêu `< 3%/ngày`)**:
   ```bash
   adb shell dumpsys batterystats --charged vn.antiscam.android > batterystats_48h.txt
   ```

### 3.3. Tiêu chí Đạt (Acceptance Gates)

| Chỉ số | Mục tiêu `v1.0` |
|---|---|
| Service chạy ổn định liên tục 48h (không bị OEM kill vĩnh viễn) | **Có** |
| Tự khởi động lại sau `adb reboot` (`BootReceiver`) | **Có** |
| Mức tiêu thụ pin trung bình | **`< 3% / ngày`** |
| Độ trễ cảnh báo tệp `.apk` tải về | **`<= 2 giây`** |
| Độ trễ bật `FullScreenAlertActivity` + TTS tiếng Việt | **`<= 2 giây`** |
| Không vỡ layout / cắt chữ ở mức phóng chữ `1.5x` | **Có** |
| Tắt mạng (Airplane Mode) vẫn quét SMS/APK & phát TTS offline | **Có** |

---

## 4. Nhật ký Đo lường 48h trên Thiết bị Thật (Real-Device Log)

> **Lưu ý**: Hiện chưa có thiết bị thật OEM kết nối trong môi trường CI/dev. Toàn bộ hàng bên dưới được ghi nhận trung thực là `PENDING_REAL_DEVICE_RUN` để nhóm thực thi cập nhật khi chạy thực tế trước khi phát hành Closed Testing.

| Thiết bị / ROM | Android | Sống sót 48h | Reboot (`BootReceiver`) | Pin (`%/ngày`) | Trễ quét APK | Trễ Alert + TTS | Font `1.5x` | Offline Mode | Trạng thái |
|---|---|---|---|---|---|---|---|---|---|
| Samsung (One UI) | API 33–35 | TBD | TBD | TBD | TBD | TBD | TBD | TBD | `PENDING_REAL_DEVICE_RUN` |
| Xiaomi (HyperOS / MIUI) | API 33–34 | TBD | TBD | TBD | TBD | TBD | TBD | TBD | `PENDING_REAL_DEVICE_RUN` |
| Oppo (ColorOS) | API 33–34 | TBD | TBD | TBD | TBD | TBD | TBD | TBD | `PENDING_REAL_DEVICE_RUN` |

### Mẫu ghi chú lỗi / điều chỉnh sau mỗi lượt chạy thật

- **Thiết bị & phiên bản ROM**: *(điền)*
- **Ngày giờ bắt đầu / kết thúc 48h**: *(điền)*
- **Trạng thái pin trước / sau & log `batterystats`**: *(điền)*
- **Có bị kill trong nền không? Sau bao lâu?**: *(điền)*
- **Biện pháp OEM đã bật (`OemAutoStartGuide`)**: *(điền)*
- **Hành động khắc phục (nếu cần)**: *(điền)*
