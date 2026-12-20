# Vận hành Closed Testing 14 Ngày & Chuẩn bị Xuất bản Production `v1.0` (Tasks `4.2.1` & `4.2.2`)

> **Trạng thái hiện tại**: `PENDING_CLOSED_TESTING_START` — toàn bộ tài liệu vận hành, mẫu phản hồi tester, quy trình vá lỗi `v1.0.1`, bản nháp đơn xin Production và bài viết giới thiệu cộng đồng đã sẵn sàng trong repo. Các số liệu kiểm thử thực tế (số tester, crash-free %, đánh giá) **chưa được điền** cho tới khi hoàn tất 14 ngày chạy thật trên Google Play Console — tuyệt đối không bịa số liệu.

---

## 1. Nhật ký Closed Testing 14 Ngày (Task `4.2.1`)

- **Mục tiêu Google Play**: Tối thiểu **12 tester** opt-in và hoạt động liên tục **14 ngày** *(khuyến nghị mời 15–20 người để dự phòng)*.
- **Tiêu chí kỹ thuật**: Crash-free `>= 99%`, không còn lỗi blocking trên Samsung/Xiaomi/Oppo, hoàn tất tối thiểu 1 bản vá `v1.0.1` trong tuần thứ 2.
- **Điều kiện bắt đầu**: Hoàn tất ký `upload-keystore.jks` + tải `app-release.aab` (`3.10 MB`, `versionCode = 1`, `versionName = 1.0.0-rc1`) + bật GitHub Pages cho [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) theo [07_PLAY_STORE_COMPLIANCE.md](07_PLAY_STORE_COMPLIANCE.md).

### 1.1. Bảng Theo dõi 14 Ngày

| Ngày | Ngày dương lịch | Tester opt-in | Tester active | Hãng máy (Samsung / Xiaomi / Oppo / Khác) | Crash-free | Báo giả (FP) | Phản hồi / Ghi chú | Trạng thái |
|---:|---|---:|---:|---|---:|---:|---|---|
| 1 | TBD | TBD | TBD | TBD | TBD | TBD | Gửi link mời opt-in + hướng dẫn Onboarding | `PENDING_CLOSED_TESTING_START` |
| 2 | TBD | TBD | TBD | TBD | TBD | TBD | Kiểm tra cài đặt & bật Notification Listener | `PENDING_CLOSED_TESTING_START` |
| 3 | TBD | TBD | TBD | TBD | TBD | TBD | Thu thập ảnh màn hình Pin 48h cho [06_TEST_PLAN_OEM.md](06_TEST_PLAN_OEM.md) | `PENDING_CLOSED_TESTING_START` |
| 4 | TBD | TBD | TBD | TBD | TBD | TBD | Rà soát tin nhắn ngân hàng/EVN bị báo giả (nếu có) | `PENDING_CLOSED_TESTING_START` |
| 5 | TBD | TBD | TBD | TBD | TBD | TBD | Rà soát độ trễ quét `.apk` & TTS tiếng Việt | `PENDING_CLOSED_TESTING_START` |
| 6 | TBD | TBD | TBD | TBD | TBD | TBD | Kiểm tra hiển thị chữ to `1.5x` trên máy người thân | `PENDING_CLOSED_TESTING_START` |
| 7 | TBD | TBD | TBD | TBD | TBD | TBD | Tổng kết tuần 1 → chốt danh sách sửa cho `v1.0.1` | `PENDING_CLOSED_TESTING_START` |
| 8 | TBD | TBD | TBD | TBD | TBD | TBD | Vá lỗi & bổ sung mẫu FP vào `ScamBenchmark60Test` | `PENDING_CLOSED_TESTING_START` |
| 9 | TBD | TBD | TBD | TBD | TBD | TBD | Build & đẩy bản vá **`v1.0.1` (`versionCode = 2`)** | `PENDING_CLOSED_TESTING_START` |
| 10 | TBD | TBD | TBD | TBD | TBD | TBD | Nhắc tester cập nhật lên `v1.0.1` | `PENDING_CLOSED_TESTING_START` |
| 11 | TBD | TBD | TBD | TBD | TBD | TBD | Theo dõi stability sau bản vá `v1.0.1` | `PENDING_CLOSED_TESTING_START` |
| 12 | TBD | TBD | TBD | TBD | TBD | TBD | Kiểm tra lần cuối Data Safety & quyền Play Console | `PENDING_CLOSED_TESTING_START` |
| 13 | TBD | TBD | TBD | TBD | TBD | TBD | Tổng hợp bằng chứng sửa lỗi & thống kê 14 ngày | `PENDING_CLOSED_TESTING_START` |
| 14 | TBD | TBD | TBD | TBD | TBD | TBD | Hoàn tất 14 ngày → nộp đơn xin **Production `v1.0`** | `PENDING_CLOSED_TESTING_START` |

### 1.2. Mẫu Tin nhắn Mời Tester & Thu thập Phản hồi (Zalo / Messenger)

```text
Mình đang thử nghiệm app Android miễn phí "Lá chắn chống lừa đảo VN" (Offline VN Anti-Scam)
giúp cảnh báo tin nhắn, đường link và tệp .apk giả mạo (VNeID/EVN/ngân hàng) cho người lớn tuổi.

Cam kết bảo mật:
- Bản v1.0 KHÔNG có quyền INTERNET (100% offline, không gửi tin nhắn đi đâu).
- Không quảng cáo, không theo dõi người dùng.

Cách tham gia test (14 ngày trên Google Play):
1. Bấm link tham gia Closed Testing: [DÁN_LINK_OPT_IN_PLAY_CONSOLE]
2. Cài app, hoàn tất 4 bước thiết lập (khuyến nghị thử trên máy Samsung / Xiaomi / Oppo).
3. Dùng thử: dán tin nhắn lạ vào Scanner, bấm "Thử cảnh báo giả" trên Home, kiểm tra tab App Guardian.

Nếu gặp lỗi hoặc báo giả (tin nhắn thật bị cảnh báo), bạn gửi giúp mình 4 thông tin:
- Hãng máy & phiên bản Android (vd: Xiaomi HyperOS / Android 14)
- Tình huống gặp lỗi (màn hình nào / thao tác gì)
- Có bị tắt ngầm sau khi để qua đêm hoặc sau khi khởi động lại máy không?
- Nếu là báo giả: mô tả ngắn nội dung tin nhắn (KHÔNG gửi thông tin cá nhân/mã OTP).
```

### 1.3. Quy trình Vá lỗi & Phát hành Bản `v1.0.1` (Hotfix SOP)

1. **Phân loại phản hồi**:
   - **P0 (Crash / ANR / Lỗi chặn dùng)**: Sửa ngay trong 24h.
   - **P1 (Báo giả trên tin nhắn/app thật)**: Thêm mẫu ẩn danh (đã bỏ PII) vào `ScamBenchmark60Test.kt` hoặc test tương ứng trong `:core-security`.
   - **P2 (UX / Chữ nhỏ / Cắt dòng `1.5x`)**: Tinh chỉnh Compose UI, đảm bảo chạm `>= 48dp`.
2. **Tăng phiên bản** trong [app/build.gradle.kts](../app/build.gradle.kts):
   - `versionCode = 2`
   - `versionName = "1.0.1"`
3. **Cổng kiểm chứng bắt buộc trước khi upload**:
   ```powershell
   .\gradlew.bat ktlintCheck :core-security:test :core-security:jacocoTestCoverageVerification testDebugUnitTest bundleRelease --no-daemon --console=plain
   ```
   - Đảm bảo `FP = 0.0%` trên mẫu hợp lệ, Line coverage `:core-security >= 80%`, `app-release.aab < 15 MB`.
4. **Cập nhật [CHANGELOG.md](../CHANGELOG.md)** mục `[1.0.1]` và đẩy `.aab` mới lên track Closed Testing.

---

## 2. Bản nháp Đơn xin Quyền Production trên Google Play (Task `4.2.2`)

> **Lưu ý**: Thay toàn bộ chỗ `[FILL_AFTER_14_DAYS]` bằng số liệu thật từ Play Console sau khi kết thúc 14 ngày Closed Testing.

### 2.1. About your closed test
- **How did you recruit users for your closed test?**
  > We recruited `[FILL_AFTER_14_DAYS: e.g. 16]` volunteer testers from friends, family members (including senior users), and Vietnamese Android developer communities who actively use Samsung, Xiaomi, and Oppo devices in Vietnam.
- **How easy was it to recruit testers?**
  > `[FILL_AFTER_14_DAYS: honest note about recruitment experience]`.
- **Describe the engagement you received from testers during your closed test.**
  > Over 14 consecutive days, `[FILL_AFTER_14_DAYS]` testers remained opted in and tested core offline protection flows: pasting/sharing SMS text in the Scanner, inspecting installed apps and test APKs in App Guardian, triggering the Vietnamese TTS practice alert, adjusting font scaling to `1.5x`, and reviewing battery usage under real OEM background policies.

### 2.2. About your app
- **Who is the intended audience of your app?**
  > Vietnamese families and seniors who frequently receive phishing SMS messages, fake government/utility notices (VNeID, EVN, tax/social insurance), and sideloaded Banking Trojan `.apk` files.
- **How does your app provide value to users?**
  > It runs 100% offline with zero `INTERNET` permission in `v1.0`, explains risks in plain Vietnamese answering four core questions, detects Banking Trojan permission combos and impersonated official apps, and provides one-tap `ACTION_DIAL` family rescue with Vietnamese voice alerts.

### 2.3. Production readiness
- **What changes did you make to your app based on what you learned during your closed test?**
  > Based on tester feedback collected in Week 1, we shipped `v1.0.1` (`versionCode = 2`) addressing `[FILL_AFTER_14_DAYS: list real crash/FP/UX fixes made]`. All detection changes were verified by our automated test suite (`>= 94` unit tests and `>= 80%` JaCoCo line coverage in `:core-security`).
- **How did you decide your app is ready for production?**
  > Closed Testing met Google Play's 14-day continuity requirement with `[FILL_AFTER_14_DAYS]` active testers, `[FILL_AFTER_14_DAYS]%` crash-free rate, R8 release bundle size well under 15 MB (`3.10 MB`), and complete Data Safety / Privacy Policy alignment.

---

## 3. Bản nháp Bài Giới thiệu Cộng đồng & Portfolio (Task `4.2.2`)

### 3.1. Bài đăng Kỹ thuật (LinkedIn / Viblo / Group Android VN)

```text
🛡️ Offline VN Anti-Scam (v1.0) — Lá chắn chống lừa đảo 100% offline cho gia đình Việt

Mình vừa hoàn thiện bản v1.0-rc1 của dự án Android mã nguồn mở giúp bảo vệ người lớn tuổi
trước các chiêu trò lừa đảo phổ biến tại Việt Nam (giả danh Công an/VNeID, EVN, ngân hàng,
shipper và mã độc Banking Trojan dạng .apk).

Điểm kỹ thuật nổi bật:
• Zero INTERNET permission (v1.0): dữ liệu không bao giờ rời khỏi thiết bị.
• Zero AccessibilityService & zero READ_SMS: quét thông báo SMS/Zalo hoàn toàn trên RAM.
• Clean Multi-Module Architecture:
  - :core-security (Pure Kotlin JVM): 44 tín hiệu có trọng số (URL-01..12, PSY-01..10,
    SCN-01..08, APK-01..09, IMP-01..05), danh bạ 23 ứng dụng chính chủ VN.
  - :core-data (Room + DataStore): tắt allowBackup, băm PIN PBKDF2-HMAC-SHA256, Wipe Data 1 chạm.
  - :app (Jetpack Compose Material 3): chữ to >= 20sp, hỗ trợ phóng 1.5x, cảnh báo đỏ + TTS vi-VN.
• Chất lượng tự động hóa:
  - 94/94 unit test PASS (:core-security: 76 test, JaCoCo Line Coverage 98.92%, Branch 81.98%)
  - Benchmark 60 mẫu VN: Recall 92.5% (37/40), False Positive 0.0% (0/20), độ trễ TB 0.67ms
  - Release .aab bật R8/ProGuard chỉ 3.10 MB (mục tiêu < 15 MB)

Mã nguồn & tài liệu kiến trúc / STRIDE Threat Model / Privacy Policy:
https://github.com/trthanh2608/antiscam-android

Mình đang chuẩn bị mở Closed Testing 14 ngày trên Google Play — rất mong nhận góp ý kỹ thuật
từ anh em Android / Mobile Security Engineer!
```

### 3.2. Checklist Hoàn tất Task `4.2.1` & `4.2.2`

| Hạng mục | Nơi lưu / Thực hiện | Trạng thái |
|---|---|---|
| Nhật ký 14 ngày + mẫu mời tester + SOP vá `v1.0.1` | Tài liệu này (Mục 1) | **DONE** |
| Changelog các mốc `v0.1.0 → v1.0.0-rc1` | [CHANGELOG.md](../CHANGELOG.md) | **DONE** |
| Bản nháp đơn xin Production & bài seeding cộng đồng | Tài liệu này (Mục 2 & 3) | **DONE** |
| Nâng cấp `README.md` chuẩn Portfolio | [README.md](../README.md) | **DONE** |
| Chạy thật Closed Testing 14 ngày (`>= 12` tester) & phát hành `v1.0.1` | Google Play Console | `PENDING_CLOSED_TESTING_START` |
| Nộp duyệt Production `v1.0` & điền link CH Play công khai | Google Play Console | `PENDING_PLAY_CONSOLE_SUBMISSION` |
| Chụp ảnh màn hình thật / GIF demo cho `README.md` | Emulator / Máy thật | `PENDING_SCREENSHOT_CAPTURE` |
