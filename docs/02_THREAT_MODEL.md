# 02 — Mô hình Đe dọa & Thiết kế Quyền riêng tư (Threat Model)

- **Dự án**: Offline VN Anti-Scam (`v1.0` -> `v1.1` -> `v2.0`)
- **Phương pháp luận**: Trust Boundary Analysis + Attack Trees (kịch bản lừa đảo Việt Nam) + STRIDE
- **Tham chiếu**: [01_PRD_AND_SCOPE.md](01_PRD_AND_SCOPE.md), [04_DETECTION_SPEC.md](04_DETECTION_SPEC.md), [PROJECT_RULES.md](../PROJECT_RULES.md)

---

## 1. Tài sản cần bảo vệ (Assets) & Biên tin cậy (Trust Boundaries)

### 1.1. Danh mục tài sản trọng yếu
| Mã tài sản | Tài sản | Mức độ nhạy cảm | Hậu quả nếu bị xâm phạm |
|---|---|---|---|
| **A1** | Tài khoản ngân hàng, OTP và sinh trắc học của nạn nhân | **Cực kỳ cao** | Mất toàn bộ tiền trong tài khoản thông qua Banking Trojan hoặc lừa chuyển khoản. |
| **A2** | Nội dung tin nhắn SMS/Zalo/Thông báo của người dùng | **Cao** | Rò rỉ đời tư cá nhân, vi phạm niềm tin nếu ứng dụng ghi log hoặc đẩy ra ngoài. |
| **A3** | Tính toàn vẹn của Bộ quy tắc phát hiện (`rulepack.json`) | **Cao** | Kẻ tấn công thay đổi whitelist/tắt rule để lọt qua lớp phát hiện (`v1.1+`). |
| **A4** | Mã PIN 4 số, SĐT người thân & Trạng thái bảo vệ của app | **Trung bình – Cao** | Bị tắt lớp bảo vệ, sửa SĐT cứu hộ hoặc xóa dấu vết cảnh báo. |
| **A5** | Kênh ghép đôi & Metadata cảnh báo gia đình (`v2.0`) | **Cao** | Giả mạo người thân liên kết trái phép hoặc lộ thông tin nhạy cảm qua relay. |

### 1.2. Sơ đồ Biên tin cậy (Trust Boundaries)

```mermaid
flowchart LR
    subgraph Untrusted["Vùng Không Tin Cậy (External / Untrusted Inputs)"]
        EXT_MSG["Thông báo SMS / Zalo / Share Text"]
        EXT_APK["Tệp .apk tải từ Chrome / Zalo"]
        EXT_CDN["GitHub Releases / CDN Rulepack (v1.1+)"]
        EXT_RELAY["Relay / FCM Gia đình (v2.0)"]
    end

    subgraph TB1["Biên tin cậy 1: Android OS Sandbox & Permissions"]
        NLS["NotificationListenerService\n(RAM-only)"]
        WATCH["ApkDownloadWatcher &\nPackageAddedReceiver"]
        PKG["PackageManager\n(InstallSourceInfo / SigningInfo)"]
    end

    subgraph TB2["Biên tin cậy 2: :core-security (Pure Kotlin Engine)"]
        ENGINE["URL + Psychology + VN Scenario\n+ APK Matrix + SHA-256 Verifier"]
        ED25519["Ed25519 Signature Verifier (v1.1)"]
    end

    subgraph TB3["Biên tin cậy 3: App Private Storage (:core-data)"]
        DB["Room DB (Flagged Alerts,\nWhitelist/Blacklist)"]
        DS["DataStore (Salted PIN Hash,\nSĐT người thân)"]
    end

    EXT_MSG -->|Sanitized String| NLS --> ENGINE
    EXT_APK -->|File / Archive Info| WATCH --> ENGINE
    PKG -->|Read-only Metadata| ENGINE
    EXT_CDN -.->|HTTPS + Verify Sig| ED25519 -.-> ENGINE
    ENGINE -->|Chỉ lưu khi Risk >= CAUTION| DB
    ENGINE <-->|Đọc cấu hình| DS
    ENGINE -.->|Metadata tối giản Opt-in| EXT_RELAY
```

---

## 2. Tác nhân đe dọa & Giả định kẻ tấn công (Threat Actors)

1. **Tổ chức lừa đảo qua mạng tại Việt Nam (Social Engineering + Malware Operators)**:
   - Sở hữu kịch bản tâm lý bài bản (giả Công an, VNeID, EVN, Thuế, Ngân hàng).
   - Có khả năng tạo hàng loạt tên miền giả (typosquatting, punycode, TLD giá rẻ `.top/.xyz/.click`) và phát tán tệp `.apk` chứa Banking Trojan qua Zalo/Telegram/Chrome.
2. **Kẻ tấn công chuỗi cung ứng / MITM mạng công cộng (`v1.1+`)**:
   - Có thể chèn hoặc giả mạo tệp `rulepack.json` nếu người dùng kết nối Wi-Fi công cộng không an toàn hoặc kho lưu trữ bị xâm phạm.
3. **Người lạ hoặc tác nhân vật lý tiếp cận máy bố mẹ (`v1.0–v2.0`)**:
   - Kẻ gian hướng dẫn bố mẹ qua điện thoại cách tắt thông báo, gỡ app bảo vệ, hoặc cố gắng ghép đôi trái phép vào Module 4 (`v2.0`).
4. **Giới hạn giả định**: Kẻ tấn công **không** có quyền `root` trên thiết bị nạn nhân trước khi cài mã độc; mục tiêu chính của chúng là lừa nạn nhân tự tay cấp quyền nguy hiểm (Sideload + `Accessibility` + `Overlay`).

---

## 3. Attack Trees — Chuỗi tấn công lừa đảo phổ biến tại Việt Nam

### 3.1. Attack Tree 1: Giả danh Công an / Viện Kiểm sát + VNeID giả (Nguy hiểm nhất)

```mermaid
flowchart TD
    ROOT["Mục tiêu: Chiếm đoạt tiền ngân hàng nạn nhân"] --> A["Bước 1: Tạo hoảng loạn & Cô lập"]
    A --> A1["Gọi điện giả danh Công an dọa liên quan án rửa tiền/ma túy"]
    A --> A2["Ép giữ bí mật, không báo người thân, chuyển sang Zalo"]
    ROOT --> B["Bước 2: Điều hướng cài App VNeID giả"]
    B --> B1["Gửi link giả: vneid-gov.vn / dichvucong-vn.top"]
    B --> B2["Gửi trực tiếp tệp VNeID_capnhat.apk qua Zalo/Chrome"]
    ROOT --> C["Bước 3: Chiếm quyền & Rút tiền"]
    C --> C1["Dụ bật 'Cài đặt ứng dụng không rõ nguồn gốc'"]
    C --> C2["Xin quyền Accessibility + Overlay + Read SMS"]
    C --> C3["Che màn hình đen (Overlay), đọc OTP/mật khẩu & tự chuyển khoản"]
```

**Điểm chặn của hệ thống**:
- **Module 1** bắt link giả (`URL-01`, `URL-06`), kịch bản Công an/VNeID (`SCN-01`, `SCN-02`) và tín hiệu ép bí mật/đe dọa (`PSY-02`, `PSY-04`).
- **Module 2** bắt tệp `.apk` vừa tải về trước khi cài (`APK-02`, `IMP-05`) hoặc khi vừa cài xong (`APK-01`, `APK-08`, `IMP-01`).
- **Module 3** bung Cảnh báo Đỏ + giọng đọc tiếng Việt cắt ngang trạng thái hoảng loạn (`<= 2 giây`) và hiện nút lớn gọi con cái.

### 3.2. Attack Tree 2: Giả danh Điện lực (EVN) / Thuế (eTax) / BHXH (VssID)

```mermaid
flowchart TD
    R2["Mục tiêu: Ép chuyển tiền hoặc cài Trojan qua hóa đơn giả"] --> D1["Gửi SMS/Zalo báo nợ tiền điện/thuế, dọa cắt trong 2 giờ"]
    D1 --> D2["Kèm link rút gọn hoặc tên miền giả evn-cskh.top / etax-vn.xyz"]
    D2 --> P1["Nhánh A: Web Phishing thu thập tài khoản + OTP + Sinh trắc học"]
    D2 --> P2["Nhánh B: Tải eTax_update.apk giả danh cơ quan nhà nước"]
    P2 --> P3["Đối chiếu SHA-256 sai lệch -> Module 2 gắn cờ CRITICAL"]
```

### 3.3. Attack Tree 3: Banking Trojan & Sideloaded APK

```mermaid
flowchart TD
    R3["Mục tiêu: Kiểm soát thiết bị từ xa qua APK độc hại"] --> S1["Phân phối APK ngoài CH Play (Chrome / Zalo / File Manager)"]
    S1 --> S2["Yêu cầu tổ hợp quyền nguy hiểm"]
    S2 --> Q1["BIND_ACCESSIBILITY_SERVICE (tự bấm chuyển tiền)"]
    S2 --> Q2["SYSTEM_ALERT_WINDOW (tạo màn hình giả/che thao tác)"]
    S2 --> Q3["READ_SMS / RECEIVE_SMS (đánh cắp OTP)"]
    S2 --> Q4["BIND_DEVICE_ADMIN (chống gỡ cài đặt)"]
    S1 --> S3["Giả mạo tên app/icon ngân hàng hoặc dùng package tương đồng"]
```

### 3.4. Attack Tree 4: Phishing Ngân hàng / Shipper / Trúng thưởng

```mermaid
flowchart TD
    R4["Mục tiêu: Chiếm đoạt thông tin đăng nhập, thẻ & tiền cọc"] --> K1["Tin nhắn giả Shipper báo giao hàng lỗi / thu phí nhỏ 10k-20k"]
    R4 --> K2["Tin nhắn giả Ngân hàng báo khóa thẻ / cập nhật sinh trắc học"]
    R4 --> K3["Tin nhắn trúng thưởng / Việc nhẹ lương cao qua Telegram/Zalo"]
    K1 --> L1["Dùng URL rút gọn (bit.ly, bom.so), Punycode (xn--), hoặc IP trần"]
    K2 --> L1
    K3 --> L1
    L1 --> L2["Chuyển hướng tới form nhập mật khẩu, CVV, OTP hoặc tải app"]
```

---

## 4. Phân tích STRIDE (Bảo vệ Người dùng & Bảo vệ chính Ứng dụng)

| Hạng mục STRIDE | Mối đe dọa cụ thể | Biện pháp giảm thiểu trong thiết kế | Module / Mốc |
|---|---|---|---|
| **S — Spoofing** *(Giả mạo)* | - Kẻ gian giả mạo tên/icon VNeID, EVN, Ngân hàng.<br>- Kẻ tấn công giả mạo máy người thân khi ghép đôi gia đình. | - Đối chiếu `packageName` + chứng thư ký số **SHA-256** (`SigningInfo`) với `OfficialVnAppsRegistry`.<br>- Ghép đôi bằng QR/mã 6 số dùng 1 lần hết hạn sau 5 phút + xác nhận vật lý trên máy bố mẹ. | Module 2 (`v1.0`)<br>Module 4 (`v2.0`) |
| **T — Tampering** *(Sửa đổi trái phép)* | - Sửa đổi `rulepack.json` trên đường truyền hoặc trong lưu trữ để vô hiệu hóa rule phát hiện.<br>- Xóa/sửa whitelist để bỏ qua app độc hại. | - Xác thực chữ ký số **Ed25519** bằng public key nhúng cứng trong app; từ chối ngay nếu sai lệch dù 1 byte.<br>- Khóa Whitelist/Blacklist và Cài đặt bằng **PIN 4 số** (Salted Hash). | Module 6 (`v1.1`)<br>Module 1/6 (`v1.0`) |
| **R — Repudiation** *(Chối bỏ)* | - Người dùng/người thân không biết vì sao app cảnh báo hoặc app đã lưu dữ liệu gì. | - Mọi cảnh báo đều tạo `RiskReport` giải thích rõ signal ID đã kích hoạt.<br>- Trung tâm Quyền riêng tư hiển thị minh bạch nhật ký cục bộ và chính sách lưu trữ. | Module 1 (`v1.0`)<br>Module 6 (`v1.0`) |
| **I — Information Disclosure** *(Lộ lọt thông tin)* | - Lộ nội dung SMS/Zalo qua Logcat, Android Cloud Backup, hoặc gửi về server.<br>- Lộ mã PIN plaintext trong SharedPreferences.<br>- Lộ nguyên văn tin nhắn qua Family Relay (`v2.0`). | - **v1.0 không có quyền `INTERNET`**.<br>- Thông báo sạch xử lý **RAM-only**.<br>- `allowBackup=false`, cấm log PII, hash PIN bằng PBKDF2/SHA-256 + salt.<br>- Module 4 mặc định chỉ gửi metadata tóm tắt mức rủi ro khi Opt-in. | Toàn dự án (`v1.0+`)<br>Module 4 (`v2.0`) |
| **D — Denial of Service** *(Từ chối dịch vụ)* | - Hệ điều hành OEM (Xiaomi/Oppo/Samsung) giết `ForegroundService` do tối ưu pin.<br>- Kẻ gian spam thông báo hoặc lừa nạn nhân bấm tắt cảnh báo.<br>- Flood đầu vào văn bản cực dài vào regex gây treo app (ReDoS). | - Dùng `FOREGROUND_SERVICE_SPECIAL_USE` + `BootReceiver` + hướng dẫn bật Auto-start theo hãng máy.<br>- Cooldown 5 phút cho thông báo trùng; nút tắt cảnh báo đỏ phải **nhấn giữ 3 giây**.<br>- Giới hạn độ dài text đầu vào (ví dụ tối đa 4.000 ký tự) & tránh backtracking regex phức tạp. | Module 2 (`v1.0`)<br>Module 3 (`v1.0`)<br>Module 1 (`v1.0`) |
| **E — Elevation of Privilege** *(Leo thang đặc quyền)* | - Malware lợi dụng app đã cài để leo thang qua `Accessibility` / `Device Admin`.<br>- Lợi dụng `Intent.ACTION_SEND` hoặc exported components của chính app Anti-Scam. | - Phát hiện sớm tổ hợp quyền Trojan (`APK-08`) và mở thẳng trang thu hồi quyền.<br>- Đặt `android:exported="false"` mặc định cho components nội bộ; sanitize dữ liệu `ACTION_SEND`. | Module 2 (`v1.0`)<br>App Hardening (`v1.0`) |

---

## 5. Kiểm soát Quyền riêng tư theo Module

- **Module 1**: Chỉ đọc `StatusBarNotification.notification.extras` (Title/Text) trên RAM khi gói gửi thuộc nhóm tin nhắn/OTT. Hủy tham chiếu ngay nếu điểm rủi ro `< 25` (`SAFE`).
- **Module 2**: Chỉ dùng `PackageManager` cục bộ; không hash toàn bộ file APK người dùng để gửi đi đâu.
- **Module 3**: Gọi người thân chỉ dùng `ACTION_DIAL`, không tự động thực hiện cuộc gọi ngầm (`CALL_PHONE`).
- **Module 6**: Nút `Wipe All Data` xóa toàn bộ bảng Room (`alert_history`, `blacklist`, `whitelist`) và xóa sạch Preferences DataStore.

---

## 6. Giới hạn Kỹ thuật Trung thực (Honest Security Limitations)

Để đảm bảo tính trung thực kỹ thuật cho người dùng và nhà tuyển dụng, ứng dụng **KHÔNG** tuyên bố bảo vệ tuyệt đối trong các trường hợp sau:

1. **Tin nhắn đầu cuối không hiện thông báo**: Nếu người dùng tắt thông báo Zalo/SMS hoặc đọc trực tiếp bên trong app đang mở, `NotificationListenerService` không thể thấy nội dung (cần người dùng dán thủ công hoặc bấm Chia sẻ vào app).
2. **Lừa đảo thuần túy qua cuộc gọi thoại**: Nếu kẻ gian chỉ gọi điện thoại thông thường mà không gửi link, không gửi tin nhắn và không yêu cầu cài `.apk`, ứng dụng không nghe lén hay chặn cuộc gọi được.
3. **Không tự động gỡ cài đặt mã độc**: Theo cơ chế sandbox của Android không root, một ứng dụng thông thường không thể âm thầm gỡ bỏ ứng dụng khác; Module 2 chỉ có thể phát hiện tức thì và mở thẳng màn hình xác nhận gỡ cài đặt của hệ thống để người dùng bấm xác nhận.
4. **Giới hạn của phát hiện tĩnh (Static Heuristic)**: Các đường link hoàn toàn mới sử dụng tên miền sạch chưa từng xuất hiện và không kèm từ khóa thao túng tâm lý có thể không đạt ngưỡng `CRITICAL` ở bản thuần offline; đây là lý do `v1.1` bổ sung cơ chế cập nhật `rulepack.json` ký số Ed25519.
