# Case Study Kỹ thuật — Offline VN Anti-Scam (`v2.0.0`)

> **Mục tiêu Portfolio**: Dự án Android & Mobile Security end-to-end giải quyết bài toán lừa đảo trực tuyến nhắm vào người lớn tuổi tại Việt Nam — kết hợp **Clean Multi-Module Architecture**, **Static APK/Banking Trojan Analysis**, **Applied Cryptography (`PBKDF2`, `Ed25519`, `AES-256-GCM`)**, **Privacy-by-Design** và **Accessibility cho người lớn tuổi**.

---

## 1. Bối cảnh & Bài toán

Tại Việt Nam, 4 kịch bản lừa đảo thiệt hại lớn nhất nhắm vào người dùng lớn tuổi gồm:
1. Giả danh Công an / Viện kiểm sát / VNeID ép cài tệp `.apk` giả ngoài Google Play.
2. Giả danh Điện lực (EVN) / Thuế (eTax) / BHXH (VssID) dọa cắt dịch vụ trong vài giờ.
3. Banking Trojan xin tổ hợp quyền nguy hiểm (`Accessibility` + `Overlay` + `READ_SMS`) để đọc trộm OTP và chiếm màn hình.
4. Giả danh người thân đổi số vay tiền gấp / shipper thu phí / việc nhẹ lương cao.

**Ràng buộc thiết kế cốt lõi**: Phần lớn ứng dụng bảo mật đòi hỏi gửi SMS lên cloud hoặc xin quyền `AccessibilityService` — tự tạo rủi ro quyền riêng tư mới. Dự án này chọn hướng **Local-first & Least Privilege**: phát hiện ngay trên máy, không telemetry, không `AccessibilityService`, không `READ_SMS`, không `CALL_PHONE`, không `SEND_SMS`, không `CAMERA`.

---

## 2. Kiến trúc Hệ thống 6 Module (Clean Multi-Module)

| Module Gradle | Trách nhiệm chính | Điểm nhấn kỹ thuật |
|---|---|---|
| `:core-security` *(Pure Kotlin JVM)* | Module 1 (Scam Engine), Module 2 (APK Guardian), Ed25519 Verifier, Family Pairing & AES-256-GCM | Zero Android SDK deps, JUnit 5, JaCoCo gate `>= 80%` (**96.91% LINE** thực đo) |
| `:core-data` *(Room + DataStore)* | Module 6-Core (Privacy Vault), lịch sử cảnh báo, Whitelist/Blacklist, Trusted Apps, Family Guardians, tiến độ Quiz | `allowBackup="false"`, PIN băm **PBKDF2-HMAC-SHA256**, **Wipe All Data** 1 chạm |
| `:app` *(Compose Material 3)* | Module 3 (Alert & Rescue), Module 5 (Scam Education), Module 4 (Family Guardian UI) | Chữ `>= 20sp`, tương phản cao, TTS `vi-VN` + fallback `ToneGenerator`, R8/ProGuard |

---

## 3. Phân tích Chuyên sâu 3 Trụ cột Bảo mật

### 3.1. Detection Engine 44 Tín hiệu (`:core-security`)
- **Phân tích URL (`URL-01..12`)**: Punycode/IDN & homoglyph Cyrillic/Greek (`URL-03` được kiểm tra trước whitelist để chặn bypass `vnеid.gov.vn`), typosquatting Levenshtein, `.apk` trực tiếp, IP công khai (loại trừ LAN nội bộ), đuôi tên miền rủi ro cao, link rút gọn, `user@evil.top`.
- **Tâm lý thao túng (`PSY-01..10`)**: Phát hiện tam giác thao túng (đe dọa + thúc ép gấp + đòi thao tác/OTP/cài file), có bộ lọc chống báo giả cho tin OTP ngân hàng thật và báo chí chính thống.
- **8 kịch bản VN (`SCN-01..08`)**: Giả Công an, VNeID, EVN, Thuế/BHXH, Ngân hàng, Shipper, Việc nhẹ/Trúng thưởng, Người thân đổi số.
- **Chấm điểm có giải thích**: Group cap + Cross-layer synergy (`+15`) + Hard override (`IMP-02 >= 90`, `APK-08 >= 85`, `URL-12 >= 75`), trả lời rõ 4 câu hỏi tiếng Việt đời thường không dùng thuật ngữ IT.
- **Benchmark 60 mẫu VN**: **Recall = 92.5% (37/40)**, **False Positive = 0.0% (0/20)**, **AvgLatency = 0.67 ms**.

### 3.2. Static APK & Banking Trojan Guardian (`Module 2`)
- **Nguồn cài đặt (`InstallSourceClassifier`)**: Phân biệt `PLAY_STORE`, `OEM_APP_STORE`, `SIDELOAD_BROWSER_OR_CHAT` (Zalo/Chrome), `SIDELOAD_ADB`, `SIDELOAD_UNKNOWN`.
- **Ma trận quyền mã độc (`APK-01..09`)**: Phát hiện tổ hợp chết người `APK-08` (sideload + `Accessibility` + `Overlay`/`READ_SMS`/`DeviceAdmin`), app ẩn icon hoặc obfuscated package name.
- **Chống giả mạo 23 app chính chủ VN (`IMP-01..05`)**: VNeID, VssID, eTax Mobile, 5 EVN CSKH, 15 ngân hàng/ví điện tử — đối chiếu tên hiển thị, lookalike package và **chữ ký số SHA-256** (`IMP-02`).

### 3.3. Applied Cryptography & Privacy Engineering (`v1.1 → v2.0`)
- **Authentication cục bộ**: Mã PIN 4 số băm **PBKDF2-HMAC-SHA256** + salt ngẫu nhiên.
- **Supply-Chain Integrity (`v1.1`)**: Bộ quy tắc `rulepack.json` chỉ nạp sau khi xác thực chữ ký **RFC 8032 Ed25519** trên raw bytes *trước khi parse JSON*, chống sửa đổi dù chỉ **1 byte** và chống hạ cấp phiên bản (`DowngradeRejected`), kèm CLI ký offline [sign_rulepack.py](../tools/sign_rulepack.py).
- **End-to-End Payload Protection (`v2.0`)**: Giao thức ghép đôi gia đình mã 6 số + QR (`SecureRandom`, TTL 5 phút, single-use, so sánh constant-time `MessageDigest.isEqual`, tối đa 3 người thân). Payload gửi qua relay chỉ chứa metadata tối giản (tuyệt đối không có nội dung SMS gốc) và được mã hóa **AES-256-GCM** (random 12-byte IV, 128-bit auth tag).

---

## 4. Số liệu Kỹ thuật Đã Kiểm chứng

| Hạng mục | Kết quả thực đo | Ghi chú |
|---|---|---|
| **Tổng số Unit Tests** | **122 / 122 PASS** | `:core-security`: **89**, `:core-data`: **4**, `:app`: **29** |
| **JaCoCo (`:core-security`)** | **96.91% LINE** (`1848/1907`) | Gate CI bắt buộc `>= 80%` LINE |
| **Benchmark 60 mẫu VN** | **Recall 92.5%**, **FP 0.0%**, **0.67 ms** | Đo trên JVM JDK 21 |
| **Quyền cấm trong Manifest** | **0** | Không có `Accessibility`, `CALL_PHONE`, `READ_SMS`, `SEND_SMS`, `CAMERA` |
| **Rò rỉ log trong `src/main`** | **0** | Đã strip thêm qua ProGuard ở bản release |
| **Tự kiểm toán OWASP MASVS v2** | [08_OWASP_MASVS_AUDIT.md](08_OWASP_MASVS_AUDIT.md) | Ghi rõ cả các mục cứng hóa lộ trình `v2.1` |

---

## 5. Bài học Thực chiến & Tradeoff Trung thực

1. **Whitelist bypass với homograph IDN**: Khi `IDN.toASCII("vnеid.gov.vn")` trả về `xn--vnid-81a.gov.vn`, kiểm tra `.endsWith(".gov.vn")` trước khi kiểm tra mixed-script đã vô tình bỏ qua `URL-03`. Sửa bằng cách chạy kiểm tra homograph trước bước whitelist skip.
2. **Fail-closed thay vì nhúng khóa/hash giả**: Cả danh sách `sha256CertDigests` của 23 app VN lẫn `PINNED_PUBLIC_KEY_BASE64` cho Ed25519 đều được để rỗng cho tới khi trích xuất từ nguồn thật/sinh cặp khóa offline thật — đảm bảo an toàn và trung thực kỹ thuật.
3. **Zero-dependency JSON parser cho R8**: Thay vì kéo thêm thư viện reflection nặng (Gson/Moshi), dự án tự viết parser recursive-descent gọn nhẹ trong `ScamScenarioParser` và `RulepackJsonParser`, chạy đồng nhất trên Android & JVM unit test.
4. **Hạn chế đã ghi nhận công khai**: Chưa chạy đo pin nền 48h trên phần cứng thật Samsung/Xiaomi/Oppo và kiểm thử ghép đôi 2 máy vật lý (`PENDING_REAL_DEVICE_RUN` / `PENDING_TWO_DEVICE_RUN`); lưu trữ `sharedSecretBase64` trong Room nên được nâng cấp bọc khóa **Android Keystore / SQLCipher** ở bản `v2.1`.
