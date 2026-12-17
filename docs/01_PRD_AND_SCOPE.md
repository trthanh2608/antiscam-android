# 01 — Tài liệu Yêu cầu Sản phẩm & Phạm vi (PRD & Scope)

- **Tên dự án**: Offline VN Anti-Scam (*Lá chắn số cho gia đình Việt*)
- **Phiên bản tài liệu**: 1.0 (Sprint 0 — Phần 0.1.1)
- **Mục tiêu phát hành**: `v1.0` (Core Offline) -> `v1.1` (Education & Signed Rulepack) -> `v2.0` (Family Guardian & OWASP MASVS Audit)

---

## 1. Tóm tắt điều hành & Bối cảnh bài toán

Người cao tuổi và người ít tiếp xúc công nghệ tại Việt Nam là mục tiêu hàng đầu của các đường dây lừa đảo trực tuyến. Kịch bản tấn công thường kết hợp **thao túng tâm lý qua cuộc gọi/Zalo/SMS** với **kỹ thuật phishing URL và cài đặt mã độc Android (`.apk`) giả mạo cơ quan nhà nước hoặc ngân hàng**.

Các ứng dụng bảo mật truyền thống thường gặp 3 rào cản với gia đình Việt:
1. Yêu cầu kết nối Internet liên tục hoặc đẩy dữ liệu nhạy cảm lên cloud (gây lo ngại quyền riêng tư).
2. Giao diện chữ nhỏ, chứa nhiều thuật ngữ tiếng Anh/CNTT khiến bố mẹ bối rối hoặc tự tắt ứng dụng.
3. Thiếu hiểu biết sâu về ngữ cảnh Việt Nam (VNeID, eTax, VssID, EVN, Công an khu vực, giọng điệu đe dọa đặc trưng).

**Giải pháp**: Xây dựng ứng dụng Android chạy **100% offline ở phiên bản cốt lõi `v1.0`**, giải thích rủi ro bằng ngôn ngữ đời thường (trả lời đủ 4 câu hỏi cốt lõi), đọc cảnh báo bằng giọng nói tiếng Việt và tích hợp nút cứu hộ tức thì.

---

## 2. Chân dung người dùng (User Personas)

### Persona 1: Người lớn tuổi / Bố mẹ (Protected Primary User)
- **Đặc điểm**: Tuổi 55–75, sử dụng điện thoại Android tầm trung (Samsung, Xiaomi, Oppo), thị lực suy giảm, hay bật cỡ chữ hệ thống `1.3x–1.5x`, dễ hoảng sợ khi bị dọa liên quan đến pháp luật, cắt điện hoặc mất tiền.
- **Nhu cầu**:
  - Không cần cấu hình phức tạp; chỉ cần app chạy thầm lặng bảo vệ.
  - Khi gặp tin nhắn/file lạ, có nút to để dán kiểm tra hoặc tự động bật cảnh báo đỏ + giọng đọc tiếng Việt rõ ràng.
  - Khi hoảng loạn, bấm 1 nút là gọi được ngay cho con cái hoặc xem được hướng dẫn xử lý từng bước.

### Persona 2: Người con / Người thiết lập (Caregiver & Admin)
- **Đặc điểm**: Tuổi 25–45, cài đặt ứng dụng giúp bố mẹ vào cuối tuần hoặc dịp về quê.
- **Nhu cầu**:
  - Quy trình Onboarding nhanh gọn trong 4 bước: cấp quyền, nhập SĐT người thân, đặt mã PIN 4 số khóa phần Cài đặt để bố mẹ không vô tình tắt lớp bảo vệ.
  - Tin tưởng tuyệt đối rằng ứng dụng không đọc lén tin nhắn gửi về server lạ.
  - (Ở `v2.0`) Muốn nhận được thông báo kịp thời khi máy bố mẹ xuất hiện cảnh báo nguy hiểm cao, nhưng vẫn tôn trọng sự riêng tư của bố mẹ.

### Persona 3: Kỹ sư bảo mật / Nhà tuyển dụng (Technical Reviewer)
- **Đặc điểm**: Đánh giá năng lực Android Security, Threat Modeling, Malware Analysis và Software Engineering thông qua mã nguồn GitHub và sản phẩm thật trên CH Play.
- **Nhu cầu**:
  - Kiến trúc Clean Multi-module tách biệt rõ `:core-security`, Unit Test coverage cao, Threat Model bài bản (STRIDE + Attack Tree), xác thực chữ ký SHA-256 ứng dụng, Ed25519 Rulepack (`v1.1`) và kiểm toán OWASP MASVS (`v2.0`).

---

## 3. Yêu cầu chức năng theo 6 Module

### Module 1: Scam Detection Engine & Onboarding (`v1.0`)
- **FR-1.1 (URL Static Analyzer)**: Bóc tách URL từ văn bản; chuẩn hóa Punycode/IDN; phát hiện typosquatting/homograph nhắm vào tên miền chính chủ VN (`vneid.gov.vn`, `dichvucong.gov.vn`, `evn.com.vn`, ngân hàng lớn); nhận diện IP trần, TLD rủi ro cao, link rút gọn và link tải `.apk` trực tiếp.
- **FR-1.2 (VN Scenario & Psychology Analyzer)**: Phát hiện từ khóa/mẫu câu theo 8 kịch bản lừa đảo VN và 10 tín hiệu thao túng tâm lý (khẩn cấp, đe dọa pháp lý, cô lập bí mật, xin OTP/sinh trắc học/chia sẻ màn hình).
- **FR-1.3 (Explainable Risk Report)**: Tính điểm `0–100`, phân mức (`SAFE`, `CAUTION`, `HIGH`, `CRITICAL`) và trả lời đủ **4 câu hỏi cốt lõi**:
  1. *Vì sao đáng ngờ?*
  2. *Nguy hiểm gì?*
  3. *Làm gì tiếp?*
  4. *Nhờ ai?*
- **FR-1.4 (3 kênh quét đầu vào)**:
  - Dán trực tiếp văn bản/link vào màn hình Kiểm tra.
  - Chia sẻ từ Zalo/Chrome/SMS qua Android Share Sheet (`ACTION_SEND`).
  - Quét thụ động thông báo đến từ SMS/Zalo qua `NotificationListenerService` (chỉ chạy trên RAM, kèm cooldown 5 phút).
- **FR-1.5 (Onboarding & PIN Lock)**: Luồng 4 bước cho người con cấp quyền (cập nhật trạng thái tức thì khi `onResume`), nhập SĐT người thân và thiết lập PIN 4 số hash cục bộ khóa phần Cài đặt/Lịch sử.

### Module 2: APK & Permission Guardian (`v1.0`)
- **FR-2.1 (Audit nguồn cài đặt)**: Truy vấn `PackageManager` (`InstallSourceInfo` API 26–35) để phân biệt ứng dụng cài từ Google Play/App Store hãng vs cài ngoài (Sideload từ Chrome, Zalo, Trình quản lý tệp, ADB).
- **FR-2.2 (Ma trận quyền Banking Trojan)**: Đánh giá rủi ro tổ hợp quyền nguy hiểm: `BIND_ACCESSIBILITY_SERVICE`, `SYSTEM_ALERT_WINDOW`, `READ_SMS`/`RECEIVE_SMS`, `REQUEST_INSTALL_PACKAGES`, `BIND_DEVICE_ADMIN`.
- **FR-2.3 (Official VN App Registry & SHA-256)**: So khớp tên hiển thị/package với danh bạ ứng dụng chính chủ VN (`VNeID`, `VssID`, `eTax Mobile`, `EVN`, 15 ngân hàng lớn) và chữ ký số chứng thư `SHA-256` (`SigningInfo`). Gắn cờ `CRITICAL` ngay khi phát hiện giả mạo tên hoặc sai chữ ký.
- **FR-2.4 (Giám sát Realtime)**:
  - `ProtectionForegroundService` (`specialUse`) + `BootReceiver` tự khởi động lại sau khi tắt mở máy.
  - `ApkDownloadWatcher` (MediaStore/`FileObserver`) quét trước quyền và chứng thư bên trong tệp `.apk` vừa tải về bằng `getPackageArchiveInfo` trong `<= 2 giây`.
  - `PackageAddedReceiver` (`ACTION_PACKAGE_ADDED`) tự quét ngay khi có app mới cài đặt.
- **FR-2.5 (Hướng dẫn thu hồi quyền & Gỡ cài đặt)**: Phân nhóm app (Nguy hiểm / Cần chú ý / Tin cậy), giải thích từng quyền bằng tiếng Việt dễ hiểu, nút 1 chạm mở thẳng trang App Info / Accessibility Settings / Gỡ cài đặt của hệ thống.

### Module 3: Alert & Rescue (`v1.0`)
- **FR-3.1 (Cảnh báo toàn màn hình & TTS tiếng Việt)**: Khi phát hiện rủi ro `CRITICAL` (`>= 75`), bung `FullScreenAlertActivity` trong `<= 2 giây`, tự động đọc cảnh báo tiếng Việt qua `TextToSpeech` (có file âm thanh fallback offline).
- **FR-3.2 (Chống tắt nhầm)**: Nút đóng cảnh báo yêu cầu **nhấn giữ liên tục 3 giây**; dừng TTS ngay khi người dùng tương tác nút hành động.
- **FR-3.3 (One-Tap Rescue)**: Nút lớn `GỌI NGƯỜI THÂN` dùng `Intent.ACTION_DIAL` điền sẵn SĐT đã cài; nút mở nhanh Cài đặt mạng/Chế độ máy bay và mở danh sách app vừa cài để gỡ.
- **FR-3.4 (Cẩm nang sự cố)**: Checklist xử lý khẩn cấp dễ hiểu cho 4 tình huống thực tế (*Đã cài APK lạ*, *Đã lỡ đọc OTP*, *Đã chuyển tiền*, *Đã quét khuôn mặt*), kèm danh bạ tổng đài khóa thẻ ngân hàng phổ biến và đường dây nóng công an.

### Module 4: Family Guardian (`v2.0`)
- **FR-4.1 (Ghép đôi an toàn)**: Tạo/quét mã QR hoặc mã 6 số dùng 1 lần, tự hết hạn sau 5 phút; quản lý tối đa 3 người thân tin cậy; hỗ trợ nút `Hủy liên kết` 1 chạm.
- **FR-4.2 (Cảnh báo Opt-in & Tối giản dữ liệu)**: Mặc định **không gửi nội dung tin nhắn gốc**; chỉ gửi tóm tắt mức rủi ro + loại kịch bản khi máy bố mẹ đồng ý tường minh; có tùy chọn SMS khẩn cấp fallback nếu mất mạng.

### Module 5: Scam Education (`v1.1`)
- **FR-5.1 (Mô phỏng & Quiz offline)**: Bộ 20 tình huống chat/SMS giả lập chạy 100% offline; hiển thị dạng hội thoại trực quan với 2 lựa chọn lớn *"Tin thật"* / *"Lừa đảo"*; giải thích 2–3 dấu hiệu nhận biết ngay trên tin nhắn và hỗ trợ đọc giọng nói TTS.
- **FR-5.2 (Thư viện mẹo an toàn)**: Cẩm nang ngắn gọn (tối đa 3 gạch đầu dòng/tình huống, không thuật ngữ IT).

### Module 6: Privacy Vault & Signed Rulepack (`v1.0` Core + `v1.1` Sync)
- **FR-6.1 (Nhật ký & Danh sách quản lý — `v1.0`)**: Lưu cục bộ lịch sử các cảnh báo (khóa sau PIN 4 số), lọc theo loại (Tin nhắn / URL / APK); quản lý Blacklist (URL/SĐT đáng ngờ) và Whitelist (Ứng dụng/Tên miền tin cậy).
- **FR-6.2 (Minh bạch dữ liệu & Wipe All Data — `v1.0`)**: Trung tâm Quyền riêng tư hiển thị rõ dữ liệu đang lưu trên máy; nút `Xóa toàn bộ dữ liệu` (yêu cầu nhập PIN) xóa sạch Room DB và DataStore về trạng thái mới cài; nút `Tập dượt cảnh báo` để bố mẹ làm quen và hướng dẫn bật Auto-start theo từng hãng máy (Samsung/Xiaomi/Oppo).
- **FR-6.3 (Cập nhật Rulepack ký số Ed25519 — `v1.1`)**: Cơ chế tải 1 chiều `rulepack.json` qua `WorkManager` (chỉ chạy khi người dùng bật), kiểm tra chữ ký số **Ed25519** bằng public key nhúng sẵn trong app; từ chối 100% file bị sửa dù chỉ 1 byte và fallback về bộ quy tắc mặc định nếu lỗi.

---

## 4. Ma trận Phân tách Phạm vi 3 Mốc phát hành

| Thành phần / Tính năng | `v1.0` (W1–W10) | `v1.1` (W11–W12) | `v2.0` (W13–W14) |
|---|---|---|---|
| **Module 1**: Detection Engine + Quét tay/Share/Notification + Onboarding PIN | **IN SCOPE** | Bảo trì & tinh chỉnh rule | Bảo trì |
| **Module 2**: Sideload + Permission Matrix + SHA-256 Registry + APK Watcher | **IN SCOPE** | Mở rộng danh bạ app VN | Bảo trì |
| **Module 3**: Full-screen Red Alert + TTS VN + One-Tap Rescue + Playbook | **IN SCOPE** | Tinh chỉnh UX | Bảo trì |
| **Module 6 Core**: Lịch sử cục bộ + Whitelist/Blacklist + Wipe Data + Tập dượt | **IN SCOPE** | Bảo trì | Bảo trì |
| Quyền `INTERNET` | **OUT OF SCOPE (CẤM)** | Chỉ sync 1 chiều Rulepack | Sync Rulepack + Opt-in Relay |
| **Module 5**: 20 tình huống giả lập + Quiz + Cẩm nang | **OUT OF SCOPE** | **IN SCOPE** | Bảo trì |
| **Module 6 Nâng cao**: Cập nhật `rulepack.json` ký số Ed25519 | **OUT OF SCOPE** | **IN SCOPE** | Bảo trì |
| **Module 4**: Ghép đôi QR/6 số + Cảnh báo gia đình Opt-in | **OUT OF SCOPE** | **OUT OF SCOPE** | **IN SCOPE** |
| Báo cáo tự kiểm toán OWASP MASVS (`08_OWASP_MASVS_AUDIT.md`) | Chuẩn bị nền | Áp dụng crypto check | **IN SCOPE** |

### Các mục Ngoài phạm vi vĩnh viễn (Non-Goals)
- Không chặn cuộc gọi thoại hoặc ghi âm cuộc gọi (hạn chế API Android & chính sách Google Play).
- Không dùng `AccessibilityService` để đọc nội dung màn hình ứng dụng khác hoặc tự động bấm gỡ app thay người dùng.
- Không xây dựng hệ thống tài khoản đăng nhập (Email/Password/OAuth) hay cloud database lưu trữ nội dung tin nhắn người dùng.

---

## 5. Nguyên tắc Privacy-by-Design & Ma trận Lưu trữ Dữ liệu

| Loại dữ liệu | Mốc | Vị trí xử lý / lưu trữ | Thời gian tồn tại & Kiểm soát |
|---|---|---|---|
| **Nội dung thông báo SMS/Zalo SẠCH** | v1.0+ | **Chỉ trên RAM** (xóa ngay sau khi hàm phân tích trả về `SAFE`) | **0 giây trên đĩa**. Không ghi DB, không ghi file, không ghi Logcat. |
| **Sự kiện CẢNH BÁO (tin nhắn/URL/APK bị gắn cờ)** | v1.0+ | **Room DB cục bộ** (chế độ private app storage, `allowBackup=false`) | Lưu đến khi người dùng xóa thủ công hoặc bấm `Wipe All Data`. |
| **Mã PIN 4 số** | v1.0+ | **Preferences DataStore cục bộ** dưới dạng **Salted PBKDF2/SHA-256 Hash** | Không bao giờ lưu plaintext; reset khi Wipe Data. |
| **SĐT người thân tin cậy** | v1.0+ | **Preferences DataStore cục bộ** | Chỉ dùng điền sẵn vào `ACTION_DIAL` (v1.0) hoặc SMS khẩn cấp Opt-in (v2.0). |
| **Whitelist / Blacklist cá nhân** | v1.0+ | **Room DB cục bộ** | Do người dùng/người con quản lý; xóa sạch khi Wipe Data. |
| **Metadata ứng dụng đã cài (`package`, nguồn, quyền, SHA-256)** | v1.0+ | **Quét trên RAM**, chỉ lưu kết quả phân tích cần thiết tại local | Không bao giờ gửi danh sách app lên mạng. |
| **Gói quy tắc (`rulepack.json` + chữ ký `.sig`)** | v1.1+ | **App Internal Files Directory** (ghi đè sau khi xác thực Ed25519 thành công) | Tải 1 chiều, không kèm User-Agent định danh hay Device ID. |
| **Thông tin ghép đôi & Tóm tắt cảnh báo gia đình** | v2.0 | **Local Keystore/DataStore** + truyền **Metadata tối giản/mã hóa** qua relay khi Opt-in | Không lưu lâu dài trên server; hủy liên kết xóa token ngay lập tức. |

---

## 6. Yêu cầu Phi chức năng (NFR)

1. **Hiệu năng phân tích**: Thời gian phân tích văn bản + URL trong `:core-security` `< 50ms` trên thiết bị Android tầm trung.
2. **Độ trễ cảnh báo thời gian thực**:
   - Phát hiện tệp `.apk` mới tải xuống trong `<= 2 giây`.
   - Kích hoạt màn hình Cảnh báo Đỏ + giọng đọc TTS trong `<= 2 giây` kể từ khi phát hiện mức `CRITICAL`.
3. **Tiêu thụ pin & Độ bền chạy nền**:
   - Tiêu thụ pin chạy nền `< 3%/ngày` trong thử nghiệm 48 giờ liên tục trên tối thiểu 2 hãng OEM phổ biến (Samsung/Xiaomi/Oppo).
   - Tự khôi phục sau reboot (`BootReceiver`) và không crash trên Android 14/15 (`specialUse` FGS).
4. **Dung lượng & Độ ổn định**:
   - Dung lượng cài đặt `.aab` / `.apk` release `< 15 MB`.
   - Tỷ lệ phiên không crash (`Crash-free rate`) `>= 99%` trong Closed Testing & Production.
5. **Khả năng tiếp cận (Accessibility)**: Tuân thủ 100% chuẩn người lớn tuổi tại [PROJECT_RULES.md](../PROJECT_RULES.md#4-quy-t%E1%BA%AFc-ux--accessibility-%C6%B0u-ti%C3%AAn-ng%C6%B0%E1%BB%9Di-l%E1%BB%9Bn-tu%E1%BB%95i).

---

## 7. Tiêu chí Nghiệm thu Tổng thể (Success Criteria)

- **Kỹ thuật**: Unit test `:core-security` đạt coverage `>= 80%`; bộ test 60 mẫu đạt **Recall `>= 90%`** và **False Positive `< 5%`**.
- **Chứng thực người dùng & Store**: Vượt qua 14 ngày Closed Testing trên Google Play Console với tối thiểu 12 tester hoạt động liên tục và phát hành thành công `v1.0`, `v1.1`, `v2.0`.
- **An toàn thông tin**: Hoàn tất kiểm toán nội bộ theo checklist OWASP MASVS (`v2.0`) với 0 lỗi rò rỉ dữ liệu nhạy cảm qua Logcat, Backup hoặc Storage không kiểm soát.
