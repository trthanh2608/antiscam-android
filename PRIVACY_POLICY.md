# Chính sách Quyền riêng tư / Privacy Policy — Offline VN Anti-Scam

- **Tên ứng dụng / App Name**: Offline VN Anti-Scam — Lá chắn số cho gia đình Việt
- **Mã gói / Package Name**: `vn.antiscam.android`
- **Phiên bản áp dụng / Applies to**: `v1.1.0` (`versionCode = 2`) — *(bản `v1.0` hoàn toàn không có quyền `INTERNET`)*
- **Ngày hiệu lực / Effective Date**: `20/12/2026` (`2026-12-20`)
- **Liên hệ nhà phát triển / Developer Contact**: https://github.com/trthanh2608/antiscam-android/issues

> **Tóm tắt 1 câu / One-line Summary**: Bản `v1.1.0` vẫn xử lý tin nhắn, thông báo và ứng dụng **100% cục bộ trên thiết bị**; quyền `INTERNET` (tùy chọn, **mặc định TẮT**) chỉ dùng để tải **một chiều** tệp quy tắc tĩnh đã ký số **Ed25519**, **tuyệt đối không gửi bất kỳ dữ liệu cá nhân hay telemetry nào**.

---

## Phần 1 — Tiếng Việt

### 1. Cam kết 100% Offline & Không theo dõi (`Zero Telemetry`)
**Offline VN Anti-Scam (v1.0)** được thiết kế theo nguyên tắc **Privacy-by-Design** dành cho người dùng và gia đình Việt Nam (đặc biệt là người lớn tuổi):
- Ứng dụng **không khai báo quyền `INTERNET`** trong `AndroidManifest.xml` nên về mặt kỹ thuật không thể gửi dữ liệu ra khỏi thiết bị.
- **Không** tích hợp SDK quảng cáo, phân tích hành vi (analytics), crash reporter gửi về máy chủ hoặc bất kỳ bên thứ ba nào.
- **Không** yêu cầu đăng ký tài khoản, số điện thoại hay email.

### 2. Dữ liệu được xử lý trên thiết bị
Mọi thao tác phân tích đều diễn ra **cục bộ ngay trên điện thoại của bạn**:

| Loại dữ liệu | Cách xử lý | Nơi lưu trữ | Thời gian lưu |
|---|---|---|---|
| Nội dung tin nhắn dán hoặc chia sẻ qua Share Sheet | Phân tích tức thì trên bộ nhớ RAM để chấm điểm rủi ro lừa đảo | **Không lưu** nội dung sạch; chỉ lưu tóm tắt sự kiện nếu bị gắn cờ rủi ro | Cho đến khi người dùng tự xóa |
| Thông báo SMS / Zalo / ứng dụng chat (khi người dùng bật quyền `Notification Listener`) | Quét **RAM-only** theo cơ chế băm SHA-256 chống lặp thông báo trong 5 phút | **Không bao giờ** ghi tin nhắn sạch xuống ổ đĩa | Hủy ngay sau khi quét |
| Siêu dữ liệu ứng dụng & tệp `.apk` tải về (`packageName`, tên hiển thị, quyền khai báo, nguồn cài, chữ ký số SHA-256) | Đối chiếu cục bộ với danh bạ ứng dụng chính chủ VN và ma trận quyền mã độc ngân hàng | Chỉ lưu kết quả cảnh báo rủi ro cục bộ | Cho đến khi người dùng tự xóa |
| Danh sách Tin cậy / Chặn (Whitelist / Blacklist), số điện thoại người thân | Do người dùng hoặc người nhà chủ động cấu hình | Room Database & Preferences DataStore (cục bộ, tắt sao lưu cloud) | Cho đến khi người dùng sửa hoặc xóa trắng |
| Mã PIN bảo vệ cài đặt (4 số) | Băm mật mã **PBKDF2-HMAC-SHA256** kèm muối ngẫu nhiên (`salt`) | DataStore cục bộ (`allowBackup="false"`) | Không bao giờ lưu mã PIN dạng rõ |

### 3. Quyền Android được sử dụng & Lý do
Bản `v1.0` chỉ xin các quyền thiết yếu cho tính năng bảo vệ:
- **`POST_NOTIFICATIONS`**: Hiển thị cảnh báo rủi ro lừa đảo và thông báo trạng thái bảo vệ nền.
- **`QUERY_ALL_PACKAGES`**: Quét ứng dụng đã cài và tệp `.apk` tải ngoài Google Play để phát hiện ứng dụng giả mạo VNeID/ngân hàng/EVN và tổ hợp quyền Banking Trojan (`Accessibility` + `Overlay` + `Read SMS`).
- **`FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE`**: Duy trì dịch vụ bảo vệ ngoại tuyến theo thời gian thực để theo dõi tệp `.apk` mới tải về và ứng dụng mới cài đặt.
- **`RECEIVE_BOOT_COMPLETED`**: Tự động khôi phục dịch vụ bảo vệ sau khi thiết bị khởi động lại.
- **`USE_FULL_SCREEN_INTENT`**: Bật màn hình cảnh báo đỏ chữ to kèm giọng đọc tiếng Việt (TTS) khi phát hiện mối đe dọa mức `CRITICAL`.
- **`BIND_NOTIFICATION_LISTENER_SERVICE`** *(tùy chọn, người dùng tự bật)*: Đọc nội dung thông báo SMS/Zalo trên RAM để cảnh báo tin nhắn lừa đảo mà không cần xin quyền `READ_SMS`.

- **`INTERNET` *(mới từ `v1.1.0` — Opt-in, mặc định TẮT)***: Chỉ dùng để tải **một chiều** (HTTP GET thuần HTTPS) tệp danh sách tên miền/quy tắc tĩnh `rulepack.json` kèm chữ ký số **Ed25519** khi người dùng chủ động bật trong Cài đặt. Không gửi ID thiết bị, cookie, lịch sử quét hay bất kỳ dữ liệu cá nhân nào.

**Các quyền bị nghiêm cấm và KHÔNG tồn tại trong `v1.1.0`**:
- `android.permission.BIND_ACCESSIBILITY_SERVICE` *(Không dùng quyền Trợ năng)*
- `android.permission.CALL_PHONE` *(Chỉ dùng `ACTION_DIAL` mở trình quay số để người dùng tự bấm gọi)*
- `android.permission.READ_SMS` *(Không đọc trực tiếp hộp thư SMS)*

### 4. Quyền kiểm soát & Xóa toàn bộ dữ liệu
- Ứng dụng tắt sao lưu đám mây (`android:allowBackup="false"`).
- Người dùng có thể vào **Trung tâm Quyền riêng tư (Privacy Center)** và chọn **Xóa sạch dữ liệu (`Wipe All Data`)** bất kỳ lúc nào (xác nhận bằng mã PIN) để xóa toàn bộ lịch sử cảnh báo, danh sách Tin cậy/Chặn và thiết lập về trạng thái ban đầu.

### 5. Quyền riêng tư của trẻ em
Ứng dụng không thu thập dữ liệu cá nhân từ bất kỳ người dùng nào, bao gồm cả trẻ em dưới 13 tuổi.

### 6. Minh bạch về lộ trình nâng cấp tương lai
- **`v1.1` (dự kiến)**: Có thể bổ sung tùy chọn tải **một chiều** tệp quy tắc nhận diện (`rulepack.json`) đã ký số **Ed25519** để cập nhật kịch bản lừa đảo mới mà không gửi telemetry hay nội dung cá nhân.
- **`v2.0` (dự kiến)**: Có thể bổ sung tính năng liên kết gia đình (`Family Guardian`) theo cơ chế **Opt-in** rõ ràng, chỉ chia sẻ tóm tắt mức rủi ro khi người dùng chủ động đồng ý.
- Mọi thay đổi quyền hoặc chính sách ở phiên bản mới sẽ được cập nhật rõ ràng trong tài liệu này trước khi phát hành.

---

## Part 2 — English

### 1. 100% Offline-First & Zero Telemetry Commitment
**Offline VN Anti-Scam (v1.0)** is engineered under strict **Privacy-by-Design** principles for Vietnamese families and seniors:
- The app **does NOT declare the `INTERNET` permission** in `AndroidManifest.xml`, making it technically impossible to transmit user data off the device.
- **No** advertising SDKs, **no** analytics, **no** remote crash reporting, and **no** third-party data-collecting libraries.
- **No** account registration, phone number, or email required.

### 2. Local On-Device Data Processing
All detection and risk scoring execute strictly on your device:

| Data Type | Purpose & Processing | Storage | Retention |
|---|---|---|---|
| Pasted or Share-Sheet text | Analyzed instantly in memory for Vietnamese scam signals | Benign text is **never stored**; only flagged risk events are saved locally | Until manually deleted by the user |
| SMS / Zalo / chat notifications *(optional `Notification Listener`)* | **RAM-only** scanning with a 5-minute SHA-256 deduplication hash | Benign notifications are **never written to disk** | Discarded immediately after analysis |
| App & `.apk` metadata (`packageName`, label, declared permissions, install source, SHA-256 certificate digest) | Checked locally against the official VN apps registry and Banking Trojan permission matrix | Only flagged alert summaries are saved locally | Until manually deleted by the user |
| Trust/Block rules (Whitelist/Blacklist) & emergency contact phone number | User-configured protection preferences | Local Room Database & Preferences DataStore (`allowBackup="false"`) | Until modified or wiped by the user |
| 4-digit settings PIN | Hashed with **PBKDF2-HMAC-SHA256** and a random salt | Local DataStore (`allowBackup="false"`) | Plaintext PIN is never stored |

### 3. Android Permissions & Justification
`v1.0` declares only the minimum permissions necessary for offline anti-scam protection:
- **`POST_NOTIFICATIONS`**: Delivers scam risk alerts and foreground protection status notifications.
- **`QUERY_ALL_PACKAGES`**: Inspects installed apps and sideloaded `.apk` files to detect impersonated government/banking apps (e.g., fake VNeID, EVN, banks) and Banking Trojan permission combinations (`Accessibility` + `Overlay` + `Read SMS`).
- **`FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE`**: Keeps real-time offline monitoring active for downloaded `.apk` files and newly installed packages.
- **`RECEIVE_BOOT_COMPLETED`**: Restores offline protection automatically after device reboot.
- **`USE_FULL_SCREEN_INTENT`**: Launches a high-visibility red alert screen with Vietnamese Text-to-Speech (TTS) for `CRITICAL` threats.
- **`BIND_NOTIFICATION_LISTENER_SERVICE`** *(optional, user-enabled)*: Scans incoming chat/SMS notifications strictly in RAM without requesting `READ_SMS`.

- **`INTERNET` *(added in `v1.1.0` — Opt-in, OFF by default)***: Used exclusively for **one-way HTTPS GET** downloads of static **Ed25519-signed** `rulepack.json` files when manually enabled in Settings. Sends zero device identifiers, cookies, scan history, or personal data.

**Strictly Forbidden & Absent in `v1.1.0`**:
- `android.permission.BIND_ACCESSIBILITY_SERVICE` *(No Accessibility Service)*
- `android.permission.CALL_PHONE` *(Uses `ACTION_DIAL` only so users confirm calls manually)*
- `android.permission.READ_SMS` *(No direct SMS inbox reading)*

### 4. User Controls & Data Deletion
- Cloud backup is explicitly disabled (`android:allowBackup="false"`).
- Users can open **Privacy Center** and tap **Wipe All Data** at any time (PIN-protected) to permanently clear local alert history, custom rules, and preferences.

### 5. Children's Privacy
The app collects zero personal information from any user, including children under 13.

### 6. Future Versions Transparency
- **`v1.1` (planned)**: May add optional one-way downloads of **Ed25519-signed** scam rulepacks (`rulepack.json`) with zero telemetry or personal data upload.
- **`v2.0` (planned)**: May introduce optional **Opt-in** Family Guardian alerts sharing only minimal risk summaries with explicit user consent.
- Any permission or data-handling change in future versions will be disclosed here prior to release.

### 7. Contact
For privacy questions or security reports, please open an issue at:
https://github.com/trthanh2608/antiscam-android/issues
