# PROJECT_RULES.md — Bộ luật Kỹ thuật & Bảo mật Dự án

Tài liệu này là hiến chương kỹ thuật bắt buộc cho **Solo Developer** và **AI Coding Agents** trong suốt vòng đời phát triển **Offline VN Anti-Scam** (`v1.0` -> `v1.1` -> `v2.0`). Mọi thay đổi mã nguồn trái với tài liệu này đều không được phép merge.

---

## 1. Tech Stack & Ràng buộc SDK

| Thành phần | Quy chuẩn bắt buộc |
|---|---|
| **Ngôn ngữ** | Kotlin 100% (không viết Java mới trừ khi bắt buộc bởi API hệ thống hiếm gặp) |
| **UI Framework** | Jetpack Compose + Material 3 (Single-Activity Architecture) |
| **Android SDK** | `minSdk = 26` (Android 8.0), `compileSdk = 35`, `targetSdk = 35` (Android 15) |
| **Kiến trúc Module** | Multi-module Clean Architecture: `:core-security`, `:core-data`, `:app` |
| **Lưu trữ cục bộ** | Room Database (lịch sử cảnh báo, whitelist/blacklist), Preferences DataStore (cấu hình, PIN hash) |
| **Kiểm thử** | JUnit 5, MockK, Kotlin Coroutines Test (Compose UI Test cho màn hình trọng yếu) |
| **Code Quality** | Ktlint / Detekt (chạy tự động trong CI từ Sprint 0.2) |

### Quy tắc ranh giới Module
1. **`:core-security` phải là Pure Kotlin JVM module**:
   - **TUYỆT ĐỐI KHÔNG** import `android.*`, `androidx.*`, `Context`, hoặc `Log` trong `:core-security`.
   - Mọi bộ phân tích (`UrlAnalyzer`, `TextPsychologyAnalyzer`, `VnScenarioMatcher`, `RiskScoreAggregator`, logic đối chiếu `PackageAuditInput` và `OfficialVnAppsRegistry`) phải nhận input thuần Kotlin và chạy Unit Test trên JVM trong vài mili-giây.
2. **`:core-data`**: Quản lý Room entities/DAOs, DataStore, repository implementations và cơ chế Wipe All Data. Không chứa UI logic.
3. **`:app`**: Chứa Compose UI, ViewModel, Android Services/Receivers (`NotificationListenerService`, `ForegroundService`, `PackageAddedReceiver`, `FileObserver`/MediaStore watcher) và chuyển đổi dữ liệu Android (`PackageInfo`, `SigningInfo`) thành model thuần cho `:core-security`.

---

## 2. Chính sách Quyền Android theo từng Mốc phát hành

Nguyên tắc tối thượng: **Least Privilege & Google Play Policy Compliance**.

### 2.1. Các quyền BỊ CẤM TUYỆT ĐỐI ở `v1.0`
- `android.permission.INTERNET` — **Cấm ở v1.0** để bảo chứng kỹ thuật 100% offline.
- `android.permission.ACCESS_NETWORK_STATE` — Không cần thiết ở v1.0.
- `android.permission.BIND_ACCESSIBILITY_SERVICE` — **Cấm vĩnh viễn** trên mọi phiên bản (nguy cơ lạm dụng cao và dễ bị Play Store từ chối).
- `android.permission.CALL_PHONE` — **Cấm**. Mọi thao tác gọi người thân/tổng đài phải dùng `Intent(Intent.ACTION_DIAL)` để mở sẵn bàn phím cho người dùng tự bấm gọi.
- `android.permission.READ_SMS`, `RECEIVE_SMS`, `SEND_SMS` — **Cấm ở v1.0 và v1.1**. (Chỉ riêng `v2.0` mới được cân nhắc fallback `SEND_SMS` khẩn cấp nếu người dùng bật Opt-in tường minh).
- `android.permission.READ_CONTACTS`, `READ_CALL_LOG`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — **Cấm**.

### 2.2. Các quyền nhạy cảm ĐƯỢC PHÉP ở `v1.0` (kèm điều kiện bắt buộc)
1. `BIND_NOTIFICATION_LISTENER_SERVICE` (Module 1):
   - Chỉ lọc thông báo từ gói tin nhắn/OTT phổ biến (SMS mặc định, Zalo, Messenger/Telegram nếu bật).
   - **Xử lý RAM-only**: Thông báo sạch **không bao giờ** được ghi xuống Room/DataStore/File/Logcat.
   - Áp dụng cooldown tối thiểu **5 phút** cho cùng một nguồn/nội dung để tránh spam cảnh báo.
2. `SYSTEM_ALERT_WINDOW` & `USE_FULL_SCREEN_INTENT` (Module 3):
   - Chỉ kích hoạt khi điểm rủi ro đạt mức `CRITICAL` (`>= 75`).
   - Phải có luồng hướng dẫn cấp quyền rõ ràng trong Onboarding và video giải trình 45s cho Google Play.
3. `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` (Module 2):
   - Bắt buộc khai báo `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" ... />` chuẩn Android 14/15.
   - Phải tối ưu tiêu thụ pin nền `< 3%/ngày` và hiển thị thông báo thường trực rõ ràng cho người dùng.
4. `QUERY_ALL_PACKAGES` (Module 2):
   - Chỉ sử dụng để kiểm tra nguồn cài đặt (`InstallSourceInfo`), tổ hợp quyền nguy hiểm và chữ ký `SHA-256` của các ứng dụng trên máy nhằm phát hiện app giả mạo/Banking Trojan.
   - Không thu thập, không xuất danh sách ứng dụng ra ngoài thiết bị.
5. `POST_NOTIFICATIONS` (Android 13+): Hiển thị trạng thái bảo vệ và cảnh báo mức `HIGH`.

### 2.3. Mở rộng có kiểm soát ở `v1.1` và `v2.0`
- **`v1.1`**: Được phép thêm `INTERNET` **chỉ** để `WorkManager` tải 1 chiều tệp `rulepack.json` + chữ ký số từ nguồn tĩnh (GitHub Releases/CDN) khi người dùng bật tùy chọn cập nhật. **Cấm** gắn bất kỳ SDK Analytics/Crashlytics gửi dữ liệu hành vi hoặc nội dung tin nhắn về server.
- **`v2.0`**: Thêm `CAMERA` (chỉ để quét mã QR ghép đôi gia đình trong Module 4) và kênh relay cảnh báo Opt-in chỉ gửi metadata rủi ro tối giản (không gửi nguyên văn tin nhắn mặc định).

---

## 3. Quy tắc Bảo mật & Quyền riêng tư trong Code

1. **Zero Sensitive Logging**:
   - Cấm in nội dung SMS/Zalo, URL người dùng quét, SĐT người thân, mã PIN, hoặc danh sách app cá nhân ra `Log.d/i/w/e` hoặc `println`, kể cả trong build `debug`.
2. **Bảo vệ PIN & Cài đặt**:
   - Mã PIN 4 số (dùng để khóa trang Cài đặt và Lịch sử) phải được hash cục bộ bằng **PBKDF2WithHmacSHA256** (hoặc SHA-256 kèm salt ngẫu nhiên 16 byte theo chuẩn `SecureRandom`) lưu trong DataStore. **Không lưu plaintext PIN**.
   - Áp dụng giới hạn thử sai PIN (ví dụ: khóa tạm thời 30 giây sau 5 lần nhập sai liên tiếp).
3. **Chống rò rỉ dữ liệu OS**:
   - Đặt `android:allowBackup="false"` và cấu hình `dataExtractionRules` / `fullBackupContent` loại trừ toàn bộ Room DB và DataStore.
   - Đặt `android:exported="false"` mặc định cho mọi Activity/Service/Receiver không cần nhận Intent từ ngoài (trừ Launcher Activity và Share Sheet `ACTION_SEND` có kiểm soát).
   - Bắt buộc validate và sanitize mọi dữ liệu nhận từ `Intent.ACTION_SEND` (giới hạn độ dài input, xử lý an toàn ký tự điều khiển/Unicode dị thường).
4. **Build Release & Secrets**:
   - Bật `isMinifyEnabled = true` và `isShrinkResources = true` (R8/ProGuard) cho build `release`.
   - **TUYỆT ĐỐI KHÔNG** commit `*.jks`, `*.keystore`, `keystore.properties`, `local.properties`, `google-services.json` hoặc private key Ed25519 lên Git.

---

## 4. Quy tắc UX & Accessibility (Ưu tiên Người lớn tuổi)

Mọi màn hình thuộc luồng sử dụng hàng ngày của bố mẹ phải tuân thủ:
1. **Cỡ chữ**: Văn bản nội dung chính `>= 20sp`, tiêu đề `>= 24sp`, nhãn phụ tối thiểu `16sp`.
2. **Font Scaling**: Giao diện phải hiển thị trọn vẹn, không cắt chữ, không chồng nút khi hệ thống bật cỡ chữ **1.5x** (và kiểm tra tới 2.0x trên các màn hình chính).
3. **Tương phản & Vùng chạm**:
   - Tỷ lệ tương phản màu đạt chuẩn **WCAG AAA** (`>= 7:1` cho văn bản chính).
   - Vùng chạm tối thiểu `48dp x 48dp`; các nút hành động chính (Kiểm tra ngay, Gọi người thân, Đóng cảnh báo) cao tối thiểu `56dp`.
4. **Ngôn ngữ thuần Việt, không thuật ngữ IT**:
   - Không dùng các từ như *Phishing, Sideload, Punycode, Accessibility, SHA-256, Hash, Malware* trong UI cho bố mẹ.
   - Dùng cách diễn đạt trực diện: *"Đường link lạ giả mạo"*, *"Ứng dụng cài từ ngoài cửa hàng CH Play"*, *"Quyền đọc tin nhắn ngân hàng"*.
5. **Chống bấm nhầm khi hoảng loạn**:
   - Trên màn hình Cảnh báo Đỏ (`CRITICAL`), nút đóng cảnh báo yêu cầu **nhấn giữ 3 giây** để tránh người lớn tuổi bấm tắt nhầm theo lời xúi giục của kẻ gian.

---

## 5. Quy tắc Kiểm thử, Git & CI/CD

### 5.1. Ngưỡng chất lượng (Quality Gates)
- Coverage tầng `:core-security`: **`>= 80%`** line/branch coverage.
- Bộ benchmark chuẩn gồm 60 mẫu (40 mẫu lừa đảo VN + 20 mẫu tin nhắn/link sạch dễ nhầm): đạt **Recall `>= 90%`** và **False Positive `< 5%`**.
- Hiệu năng Detection Engine: thời gian phân tích `< 50ms` cho 1 tin nhắn/URL trên thiết bị tầm trung.
- Dung lượng gói cài đặt release (`.aab` / `.apk`): `< 15 MB`.

### 5.2. Quy ước Git & Nhãn phiên bản
- **Branch chính**: `main` luôn ở trạng thái build xanh. Phát triển tính năng mới trên nhánh `feat/<ten-ngan>` hoặc `fix/<ten-ngan>`.
- **Conventional Commits**:
  - `feat:` tính năng mới
  - `fix:` sửa lỗi
  - `sec:` cập nhật rule phát hiện, threat model, hardening bảo mật
  - `docs:` tài liệu
  - `test:` bổ sung/sửa unit test, instrumented test
  - `chore:` cấu hình Gradle, CI, dependency
- **Release & Milestone Tags (theo Sprint Plan)**:
  - `v0.2-module1` — Hoàn thành Sprint 1 (Module 1)
  - `v0.4-module2` — Hoàn thành Sprint 2 (Module 2)
  - `v0.8-v1-feature-complete` — Hoàn thành Sprint 3 (Module 3 + Module 6 Core)
  - `v1.0.0` — Phát hành Production v1.0 trên CH Play
  - `v1.1.0` — Phát hành v1.1 (Module 5 + Ed25519 Signed Rulepack)
  - `v2.0.0` — Phát hành v2.0 (Module 4 + OWASP MASVS Audit)

### 5.3. Quy định dành cho AI Coding Agents
- Không tự ý thêm thư viện nặng, SDK bên thứ ba có telemetry, hoặc quyền Android ngoài danh sách mục 2.
- Mọi thay đổi logic chấm điểm trong `:core-security` phải đi kèm Unit Test cho cả trường hợp dương tính (lừa đảo) và âm tính (tin nhắn hợp lệ tương đồng).
- Không sửa đổi hoặc xóa các chú thích/tài liệu hiện có không liên quan đến tác vụ đang thực hiện.
