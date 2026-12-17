# 03 — Kiến trúc Hệ thống (Clean Architecture & Offline-First)

- **Dự án**: Offline VN Anti-Scam (`v1.0` -> `v1.1` -> `v2.0`)
- **Mô hình**: Multi-Module Clean Architecture + Offline-First
- **Tham chiếu**: [PROJECT_RULES.md](../PROJECT_RULES.md), [01_PRD_AND_SCOPE.md](01_PRD_AND_SCOPE.md), [02_THREAT_MODEL.md](02_THREAT_MODEL.md), [04_DETECTION_SPEC.md](04_DETECTION_SPEC.md)

---

## 1. Kiến trúc Đa Module (Multi-Module Dependency Graph)

Hệ thống được tách thành 3 Gradle module để cô lập hoàn toàn thuật toán phát hiện thuần Kotlin khỏi tầng Android SDK và tầng lưu trữ, giúp `:core-security` đạt tốc độ kiểm thử `< 50ms` và dễ bảo trì xuyên suốt 6 module chức năng.

```mermaid
flowchart TD
    APP[":app\nJetpack Compose Material 3 + Android Services\n(UI, ViewModels, NotificationListener, FGS, Receivers)"]
    DATA[":core-data\nAndroid Library (Room DB + Preferences DataStore)\n(AlertHistory, Whitelist/Blacklist, PinHasher, WipeData)"]
    SEC[":core-security\nPure Kotlin JVM Library (Zero Android SDK)\n(URL Analyzer, Psychology/VN Scenarios, APK/Cert Matrix, RiskScoreAggregator)"]

    APP -->|depends on| SEC
    APP -->|depends on| DATA
    DATA -->|depends on| SEC
```

### Nguyên tắc Ranh giới Module
1. **`:core-security` (Pure Kotlin JVM)**:
   - Không import `android.*`, `androidx.*`, `Context`, hoặc `android.util.Log`.
   - Nhận các DTO thuần Kotlin (`ScanTextRequest`, `PackageAuditInput`) và trả về `RiskReport`.
   - Dễ dàng chạy JUnit 5 trên JVM (không cần Robolectric hay Emulator).
2. **`:core-data` (Android Library)**:
   - Đóng gói Room Database (`AntiScamDatabase`), `Preferences DataStore` (`SecurityPreferencesDataStore`), `PinHasher` (`PBKDF2WithHmacSHA256`) và Repository interfaces.
   - Chịu trách nhiệm `Wipe All Data` (xóa sạch bảng Room + DataStore) và cài đặt `allowBackup=false`.
3. **`:app` (Android Application)**:
   - Giao diện Jetpack Compose Material 3 tối ưu cho người lớn tuổi (theo [05_UX_ACCESSIBILITY_GUIDE.md](05_UX_ACCESSIBILITY_GUIDE.md)).
   - Chuyển đổi dữ liệu Android OS (`StatusBarNotification`, `PackageInfo`, `SigningInfo`, `InstallSourceInfo`) thành model thuần trước khi gọi `:core-security`.

---

## 2. Cấu trúc Package chi tiết theo Module

### 2.1. Module `:core-security` (`vn.antiscam.core.security`)
```text
core-security/src/main/kotlin/vn/antiscam/core/security/
├── model/
│   ├── RiskReport.kt               # RiskLevel, SignalCategory, TriggeredSignal, RiskReport
│   ├── ScanTextRequest.kt          # Input text + sender metadata (Sprint 1)
│   └── PackageAuditInput.kt        # Package name, installer, permissions, SHA-256 certs (Sprint 2)
├── analyzer/
│   ├── UrlAnalyzer.kt              # Punycode, Levenshtein typosquatting, TLD, .apk URL (Sprint 1)
│   ├── TextPsychologyAnalyzer.kt   # 10 tín hiệu thao túng tâm lý (Sprint 1)
│   ├── VnScenarioMatcher.kt        # 8 kịch bản lừa đảo đặc thù VN (Sprint 1)
│   └── PackageSecurityAuditor.kt   # Ma trận quyền Banking Trojan & SHA-256 Registry (Sprint 2)
├── registry/
│   └── OfficialVnAppsRegistry.kt   # Danh bạ ứng dụng chính chủ VN & whitelist domain (Sprint 2)
├── crypto/
│   └── RulepackVerifier.kt         # Xác thực chữ ký số Ed25519 cho rulepack.json (Sprint 5 - v1.1)
└── engine/
    ├── RiskScoreAggregator.kt      # Công thức 0-100: group caps, synergy bonus, hard overrides
    └── ExplainabilityFormatter.kt  # Chuyển Signal IDs -> 4 câu hỏi cốt lõi tiếng Việt (Sprint 1)
```

### 2.2. Module `:core-data` (`vn.antiscam.core.data`)
```text
core-data/src/main/kotlin/vn/antiscam/core/data/
├── local/
│   ├── AntiScamDatabase.kt         # Room DB (version 1, exportSchema = false)
│   ├── entity/
│   │   ├── AlertHistoryEntity.kt   # Lịch sử sự kiện bị gắn cờ (>= CAUTION)
│   │   └── TrustRuleEntity.kt      # Whitelist/Blacklist URL, SĐT, Package (Sprint 3)
│   └── dao/
│       ├── AlertHistoryDao.kt
│       └── TrustRuleDao.kt         # (Sprint 3)
├── preferences/
│   └── SecurityPreferencesDataStore.kt  # Onboarding, SĐT người thân, Salted PIN hash
├── security/
│   └── PinHasher.kt                # PBKDF2WithHmacSHA256 + SecureRandom salt 16-byte
└── repository/
    └── PrivacyVaultRepository.kt   # Quản lý lịch sử, whitelist/blacklist & Wipe All Data (Sprint 3)
```

### 2.3. Module `:app` (`vn.antiscam.android`)
```text
app/src/main/kotlin/vn/antiscam/android/
├── MainActivity.kt                 # Single-Activity Compose host + xử lý Intent ACTION_SEND
├── ui/
│   ├── theme/                      # WCAG AAA Color Tokens & Elderly Typography (>= 20sp)
│   ├── navigation/                 # Compose Navigation routes cho 6 màn hình chính
│   ├── home/                       # HomeScreen trạng thái bảo vệ & 4 nút chính chữ to
│   ├── onboarding/                 # Onboarding 4 bước + thiết lập PIN & SĐT người thân (Sprint 1)
│   ├── scanner/                    # Kiểm tra tin nhắn/link thủ công & RiskReportCard (Sprint 1)
│   ├── guardian/                   # Danh sách app rủi ro & hướng dẫn thu hồi quyền (Sprint 2)
│   ├── alert/                      # FullScreenAlertActivity + TTS + One-Tap Rescue (Sprint 3)
│   ├── privacy/                    # Lịch sử (khóa PIN), Whitelist/Blacklist, Wipe Data (Sprint 3)
│   ├── education/                  # Mô phỏng 20 tình huống & Quiz offline (Sprint 5 - v1.1)
│   └── family/                     # Ghép đôi QR/6 số & Cảnh báo Opt-in (Sprint 6 - v2.0)
├── service/
│   ├── ScamNotificationListener.kt # NotificationListenerService RAM-only + cooldown 5p (Sprint 1)
│   ├── ProtectionForegroundService.kt # specialUse FGS giữ ApkDownloadWatcher (Sprint 2)
│   ├── ApkDownloadWatcher.kt       # MediaStore/FileObserver quét .apk trước khi cài (Sprint 2)
│   └── VoiceAlertPlayer.kt         # Android TextToSpeech tiếng Việt + audio fallback (Sprint 3)
└── receiver/
    ├── BootReceiver.kt             # Khởi động lại ForegroundService sau reboot (Sprint 2)
    └── PackageAddedReceiver.kt     # Quét ngay app vừa cài qua ACTION_PACKAGE_ADDED (Sprint 2)
```

---

## 3. Luồng dữ liệu đầu cuối (End-to-End Data Flows)

### 3.1. Luồng A: Quét Tin nhắn / Link (Dán tay, Share Sheet & Notification RAM-only)

```mermaid
sequenceDiagram
    actor User as Bố mẹ / Người dùng
    participant OS as Android Notification / Share
    participant App as :app (Listener / ScannerVM)
    participant Sec as :core-security (RiskScoreAggregator)
    participant Data as :core-data (Room DB)
    participant Alert as Module 3 (Alert & TTS)

    OS->>App: Văn bản / Notification extras (trên RAM)
    App->>App: Kiểm tra Cooldown 5p & độ dài <= 4000 ký tự
    App->>Sec: AnalyzeText(text, whitelist, blacklist)
    Sec-->>App: RiskReport(score, level, 4-question explanations)
    alt level == SAFE (0..24)
        App->>App: Hủy tham chiếu RAM ngay — KHÔNG ghi đĩa
    else level >= CAUTION (25..100)
        App->>Data: Lưu tóm tắt cảnh báo vào AlertHistoryEntity
        alt level == CRITICAL (75..100)
            App->>Alert: Bung FullScreenAlertActivity (<= 2s) + đọc TTS VN
        else CAUTION / HIGH
            App->>User: Hiện thẻ RiskReportCard / Thông báo ưu tiên
        end
    end
```

### 3.2. Luồng B: Giám sát APK tải về & Ứng dụng mới cài (Module 2)

```mermaid
flowchart LR
    DL["Tệp .apk mới tải về\n(Downloads / Zalo)"] --> WATCH["ApkDownloadWatcher\n(trong specialUse FGS)"]
    PKG_ADD["App vừa cài xong\n(ACTION_PACKAGE_ADDED)"] --> RCV["PackageAddedReceiver"]
    WATCH -->|getPackageArchiveInfo| MAP["Chuyển thành PackageAuditInput"]
    RCV -->|InstallSourceInfo + SigningInfo SHA-256| MAP
    MAP --> AUDIT[":core-security\nPackageSecurityAuditor\n(Permission Matrix + Registry)"]
    AUDIT -->|Score >= 75 CRITICAL| RESCUE["FullScreenAlertActivity + TTS\nNút mở thẳng App Info / Gỡ cài đặt"]
    AUDIT -->|Score 25..74| LIST["Cập nhật màn hình\nKiểm tra ứng dụng trên máy"]
```

### 3.3. Luồng C: Điểm mở rộng cho `v1.1` và `v2.0` (Extension Points)

- **Extension `v1.1` — Rulepack ký số Ed25519**:
  - `WorkManager` (chỉ chạy khi người dùng bật Opt-in) tải `rulepack.json` + `rulepack.json.sig` về thư mục tạm.
  - `RulepackVerifier` trong `:core-security` xác thực chữ ký bằng **Ed25519 Public Key** nhúng sẵn; hợp lệ mới nạp vào engine, sai dù 1 byte thì loại bỏ và giữ bản mặc định.
- **Extension `v2.0` — Family Guardian Opt-in**:
  - Khi máy bố mẹ đồng ý liên kết qua QR/mã 6 số (hết hạn 5 phút) và bật quyền chia sẻ cảnh báo, `:app` chỉ đóng gói **metadata rủi ro tối giản** (`riskLevel`, `scenarioTitle`, `timestamp` — không chứa nguyên văn tin nhắn mặc định) để gửi tới máy con.

---

## 4. Quyết định Kiến trúc Trọng yếu (Architecture Decision Records — ADR)

| ADR | Quyết định | Lý do kỹ thuật & Bảo mật |
|---|---|---|
| **ADR-01** | Tách `:core-security` thành Pure Kotlin JVM (0 Android import) | Chạy Unit Test hàng loạt trên JVM trong `< 50ms`, đạt coverage `>= 80%`, dễ kiểm toán logic chấm điểm rủi ro. |
| **ADR-02** | Cấm `INTERNET` ở `v1.0` | Chứng minh tuyệt đối không rò rỉ dữ liệu người dùng, vượt qua rào cản tâm lý e ngại app theo dõi tin nhắn. |
| **ADR-03** | Dùng `NotificationListenerService` (RAM-only) thay vì `READ_SMS` & `AccessibilityService` | `READ_SMS` bị Google Play hạn chế gắt gao; `AccessibilityService` quá rủi ro. `NotificationListenerService` phủ được cả SMS lẫn Zalo mà không lưu tin sạch xuống đĩa. |
| **ADR-04** | Dùng `Intent.ACTION_DIAL` thay vì `ACTION_CALL` | Không cần xin quyền `CALL_PHONE`; mở sẵn bàn phím với SĐT con cái để bố mẹ chủ động bấm nút gọi. |
| **ADR-05** | Tắt `android:allowBackup="false"` & hash PIN bằng `PBKDF2WithHmacSHA256` | Ngăn trích xuất dữ liệu lịch sử cảnh báo hoặc SĐT qua ADB Backup/Cloud Backup và bảo vệ PIN trước tấn công đọc file DataStore. |
