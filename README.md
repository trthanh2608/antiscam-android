# Offline VN Anti-Scam — Lá chắn số cho gia đình Việt

> **Ứng dụng Android bảo vệ người dùng (đặc biệt là người lớn tuổi) trước các kịch bản lừa đảo trực tuyến tại Việt Nam — kiến trúc Offline-first, không theo dõi người dùng, giải thích rủi ro rõ ràng bằng tiếng Việt.**

[![Release Target](https://img.shields.io/badge/Version-v2.0.0%20(6%20Modules)-2F5597)](#l%E1%BB%99-tr%C3%ACnh-ph%C3%A1t-h%C3%A0nh-3-m%E1%BB%91c)
[![Platform](https://img.shields.io/badge/Android-API%2026%E2%80%9335-3DDC84?logo=android&logoColor=white)](#c%C3%B4ng-ngh%E1%BB%87--c%E1%BA%A5u-tr%C3%BAc-d%E1%BB%B1-%C3%A1n)
[![Architecture](https://img.shields.io/badge/Architecture-Clean%20Multi--Module-5383EC)](#ki%E1%BA%BFn-tr%C3%BAc-6-module)
[![Privacy](https://img.shields.io/badge/Privacy-Zero%20Telemetry-success)](#cam-k%E1%BA%BFt-offline-first--quy%E1%BB%81n-ri%C3%AAng-t%C6%B0)

---

## 1. Tầm nhìn & Bài toán thực tế

Tại Việt Nam, nạn lừa đảo qua mạng nhắm vào người lớn tuổi và gia đình đang diễn biến phức tạp với các chuỗi tấn công phổ biến:

- **Giả danh Công an / Viện Kiểm sát / Tòa án**: Dọa liên quan án ma túy/rửa tiền, ép gọi video và cài app **VNeID giả** để "cập nhật định danh mức 2".
- **Giả danh Điện lực (EVN) / Thuế (eTax) / BHXH (VssID)**: Dọa cắt điện, truy thu thuế, mất quyền lợi BHYT trong vài giờ nếu không bấm link hoặc cài tệp `.apk`.
- **Banking Trojan & Chiếm quyền điều khiển**: Dụ nạn nhân tải `.apk` từ Chrome/Zalo, xin quyền `Accessibility` + `Overlay` + `Read SMS` để đọc trộm OTP, che màn hình và tự động chuyển tiền.
- **Lừa đảo Shipper / Trúng thưởng / Việc nhẹ lương cao**: Dùng tên miền giả mạo (typosquatting, punycode) hoặc link rút gọn để chiếm đoạt tài khoản và tiền.

**Offline VN Anti-Scam** được thiết kế như một lá chắn cài trên máy bố mẹ (do người con thiết lập ban đầu), giúp phát hiện sớm dấu hiệu lừa đảo ngay cả khi mất mạng hoặc kẻ gian cô lập nạn nhân — **không đẩy tin nhắn cá nhân lên server**.

---

## 2. Cam kết Offline-First & Quyền riêng tư

- **Bản v1.0 hoàn toàn không có quyền `INTERNET`**: Ứng dụng không thể gửi bất kỳ dữ liệu nào ra ngoài thiết bị.
- **Không dùng `AccessibilityService`**: Loại bỏ hoàn toàn rủi ro lạm dụng quyền trợ năng gây mất an toàn hoặc bị từ chối trên Google Play.
- **Quét thông báo trên RAM (RAM-only)**: Tin nhắn SMS/Zalo sạch được phân tích tức thì trong bộ nhớ và **không bao giờ lưu xuống ổ đĩa**. Chỉ sự kiện bị gắn cờ rủi ro mới được lưu cục bộ (có thể xóa trắng 1 chạm).
- **Minh bạch khi mở rộng**:
  - `v1.1`: Thêm tùy chọn tải 1 chiều bộ quy tắc mới (`rulepack.json`) có xác thực chữ ký số **Ed25519**, không gửi telemetry.
  - `v2.0`: Tính năng liên kết gia đình (`Family Guardian`) chỉ gửi tóm tắt mức rủi ro khi có sự đồng ý rõ ràng (**Opt-in**), mặc định không lộ nguyên văn tin nhắn.

---

## 3. Kiến trúc 6 Module

Hệ thống được tách thành các module Gradle rõ ràng để cô lập logic bảo mật thuần Kotlin (`:core-security`), tầng lưu trữ cục bộ (`:core-data`) và giao diện thân thiện với người lớn tuổi (`:app`).

```mermaid
flowchart TD
    subgraph Sources["Nguồn đầu vào trên thiết bị"]
        S1["Tin nhắn dán / Share Sheet"]
        S2["Thông báo SMS / Zalo (RAM-only)"]
        S3["Tệp .apk tải về & App mới cài"]
    end

    subgraph CoreSec[":core-security (Pure Kotlin JVM)"]
        M1["Module 1: Scam Detection Engine\n(URL + Kịch bản VN + Tâm lý)"]
        M2["Module 2: APK & Permission Guardian\n(Sideload + Quyền + SHA-256 Registry)"]
        SCORE["Explainable Risk Scorer (0–100)\nTrả lời 4 câu hỏi cốt lõi"]
    end

    subgraph CoreData[":core-data (Room & DataStore)"]
        M6["Module 6: Privacy Vault & Signed Rulepack\n(Lịch sử cục bộ, Whitelist/Blacklist, Wipe Data, Ed25519)"]
    end

    subgraph AppUI[":app (Jetpack Compose Material 3)"]
        M3["Module 3: Alert & Rescue\n(Cảnh báo đỏ + TTS VN + One-Tap Rescue)"]
        M5["Module 5: Scam Education (v1.1)\n(20 tình huống giả lập & Quiz)"]
        M4["Module 4: Family Guardian (v2.0)\n(Ghép đôi QR/6 số & Cảnh báo Opt-in)"]
    end

    S1 --> M1
    S2 --> M1
    S3 --> M2
    M1 --> SCORE
    M2 --> SCORE
    M6 -->|Rulepack & Danh sách Tin cậy/Chặn| SCORE
    SCORE -->|Lưu sự kiện nghi ngờ| M6
    SCORE -->|Điểm rủi ro + Giải thích| M3
    M3 -.->|Cảnh báo Opt-in (v2.0)| M4
    M6 -.->|Bộ tình huống| M5
```

### Tóm tắt 6 Module chức năng

| Module | Tên gọi | Vai trò chính | Mốc phát hành |
|---|---|---|---|
| **Module 1** | Scam Detection Engine & Onboarding | Phân tích URL, kịch bản lừa đảo VN, thao túng tâm lý; quét dán/Share/thông báo RAM-only; Onboarding 4 bước + PIN 4 số | `v1.0` |
| **Module 2** | APK & Permission Guardian | Quét tệp `.apk` trước khi cài, kiểm tra nguồn sideload, ma trận quyền Banking Trojan, đối chiếu chữ ký SHA-256 ứng dụng chính chủ VN | `v1.0` |
| **Module 3** | Alert & Rescue | Cảnh báo toàn màn hình chữ to, giọng đọc TTS tiếng Việt, One-Tap Rescue (`ACTION_DIAL` gọi người thân), cẩm nang xử lý sự cố | `v1.0` |
| **Module 6** | Privacy Vault & Rulepack | Lịch sử cảnh báo cục bộ, Whitelist/Blacklist, Xóa sạch dữ liệu (Wipe Data); nâng cấp cập nhật `rulepack.json` ký số Ed25519 | `v1.0` (Core) / `v1.1` (Signed Sync) |
| **Module 5** | Scam Education | 20 tình huống giả lập chat/SMS, Quiz trắc nghiệm chữ to có đọc giọng nói, thư viện mẹo phòng tránh dễ hiểu | `v1.1` |
| **Module 4** | Family Guardian | Ghép đôi máy bố mẹ — con cái qua QR/mã 6 số hết hạn sau 5 phút, gửi cảnh báo tối giản Opt-in, hủy liên kết 1 chạm | `v2.0` |

---

## 4. Lộ trình phát hành 3 mốc

| Phiên bản | Phạm vi Module | Trọng tâm kỹ thuật & Bảo mật |
|---|---|---|
| **v1.0 (Tuần 1–10)** | Modules **1, 2, 3** & **6-Core** | Thuần offline (không quyền `INTERNET`), hardening chạy ngầm 48h trên máy OEM (Samsung/Xiaomi/Oppo), Unit Test coverage `>= 80%`, Closed Testing 14 ngày & xuất bản CH Play. |
| **v1.1 (Tuần 11–12)** | Bổ sung **Module 5** & **Module 6 Nâng cao** | Giáo dục nhận diện lừa đảo 100% offline; cập nhật rulepack 1 chiều xác thực chữ ký số **Ed25519** (Supply-chain Integrity, Zero-telemetry). |
| **v2.0 (Tuần 13–14)** | Bổ sung **Module 4** & **Security Audit** | Ghép đôi gia đình chuẩn Privacy-by-Design (Data Minimization, Explicit Consent) và tự kiểm toán toàn dự án theo **OWASP MASVS**. |

---

## 5. Công nghệ & Cấu trúc dự án

- **Ngôn ngữ**: Kotlin 100%
- **UI**: Jetpack Compose + Material 3 (tối ưu cho người lớn tuổi: chữ chính `>= 20sp`, hỗ trợ phóng to `1.5x`, tương phản WCAG AAA)
- **Kiến trúc**: Clean Architecture + Offline-first (`:core-security`, `:core-data`, `:app`)
- **Lưu trữ**: Room Database + Preferences DataStore (cục bộ trên thiết bị, tắt `allowBackup`)
- **Bảo mật & Mật mã**: `PackageManager` (`InstallSourceInfo`, `SigningInfo` SHA-256), `PBKDF2-HMAC-SHA256` hash PIN cục bộ, `Ed25519` cho rulepack (`v1.1`)
- **Kiểm thử & CI**: JUnit 5, JUnit 4, MockK, JaCoCo (`>= 80%` line coverage gate), GitHub Actions (`ktlintCheck`, `:core-security:jacocoTestCoverageVerification`, `testDebugUnitTest`, `assembleDebug`)
- **SDK Target**: `minSdk = 26` (Android 8.0) | `targetSdk = 35` (Android 15)

### Chỉ số Kỹ thuật & Bảo mật Đã Kiểm chứng (`v2.0.0` — Full 6 Modules)

| Hạng mục | Chỉ số thực đo | Cổng mục tiêu | Trạng thái |
|---|---|---|---|
| **Unit Tests toàn dự án** | **122 / 122 PASS** (`:core-security`: 89, `:core-data`: 4, `:app`: 29) | `>= 60` (`:core-security`) | **PASS** |
| **JaCoCo (`:core-security`)** | **96.91% LINE** (`1848/1907`), **76.97% BRANCH** (`752/977`) | `>= 80%` LINE | **PASS** |
| **Benchmark 60 mẫu VN** | **Recall 92.5%** (`37/40`), **FP 0.0%** (`0/20`), **0.67 ms** TB | Recall `>= 90%`, FP `<= 5%` | **PASS** |
| **Release `.aab` (R8/ProGuard)** | **3.67 MB** (`3,849,806` bytes); unsigned `.apk`: **1.53 MB** | `< 15 MB` | **PASS** |
| **Quyền cấm (`v2.0.0`)** | **0** (`BIND_ACCESSIBILITY_SERVICE`, `CALL_PHONE`, `READ_SMS`, `SEND_SMS`, `CAMERA`) | `0` | **PASS** |
| **Quyền mạng (`v2.0.0`)** | `INTERNET` chỉ cho **Ed25519 rulepack (Opt-in)** & **AES-256-GCM Family Alert (Opt-in)** | Zero telemetry | **PASS** |
| **Rò rỉ log trong `src/main`** | **0** lời gọi `android.util.Log` / `println(` | `0` | **PASS** |

### Điểm nhấn Kỹ thuật Bảo mật (Portfolio Highlights)
- **Tách lõi bảo mật thuần Kotlin JVM (`:core-security`)**: Kiểm thử độc lập, zero Android SDK dependency, chạy nhanh `0.67 ms`/tin nhắn và bao phủ dòng `96.91%`.
- **Phòng thủ chiều sâu trước mã độc & giả mạo**: Đối chiếu homoglyph/punycode (`URL-03`), tổ hợp quyền Banking Trojan (`APK-08`), giả danh 23 app chính chủ VN (`IMP-01..05`) kèm hỗ trợ ghim chứng thư SHA-256 (`IMP-02`).
- **Applied Cryptography thực chiến**: **PBKDF2-HMAC-SHA256** (PIN), **RFC 8032 Ed25519** (xác thực rulepack chống sửa 1 byte & downgrade), **AES-256-GCM** (mã hóa đầu cuối cảnh báo gia đình), mã ghép đôi 6 số/QR 5 phút dùng 1 lần.
- **Privacy-by-Design thực chất**: Cấm `AccessibilityService` / `READ_SMS` / `CALL_PHONE` / `SEND_SMS` / `CAMERA`, quét thông báo RAM-only, tắt `allowBackup`, xóa trắng dữ liệu 1 chạm xác nhận bằng PIN.

---

## 6. Danh mục tài liệu dự án

### Toàn bộ tài liệu đã hoàn thiện (Sprint 0–6 — `v2.0.0`)
- [PROJECT_RULES.md](PROJECT_RULES.md) — Bộ luật kỹ thuật, quy tắc bảo mật, quyền Android được phép/bị cấm, chuẩn Accessibility & quy trình Git/CI.
- [SECURITY.md](SECURITY.md) — Chính sách báo cáo lỗ hổng bảo mật, cam kết kiến trúc và giới hạn kỹ thuật trung thực.
- [CHANGELOG.md](CHANGELOG.md) — Nhật ký thay đổi đầy đủ từ `v0.1.0` đến `v2.0.0`.
- [docs/01_PRD_AND_SCOPE.md](docs/01_PRD_AND_SCOPE.md) — Đặc tả yêu cầu sản phẩm (PRD), 3 chân dung người dùng, phạm vi `v1.0 / v1.1 / v2.0` và ma trận lưu trữ dữ liệu Privacy-by-Design.
- [docs/02_THREAT_MODEL.md](docs/02_THREAT_MODEL.md) — Mô hình đe dọa (STRIDE + Attack Tree 4 kịch bản lừa đảo VN), biên tin cậy và giới hạn kỹ thuật trung thực.
- [docs/03_ARCHITECTURE.md](docs/03_ARCHITECTURE.md) — Kiến trúc Clean Architecture đa module (`:core-security`, `:core-data`, `:app`), luồng dữ liệu & ADR.
- [docs/04_DETECTION_SPEC.md](docs/04_DETECTION_SPEC.md) — Đặc tả Detection Engine với 44 dấu hiệu có trọng số, công thức điểm rủi ro `0–100`, danh bạ ứng dụng chính chủ VN (SHA-256) và chuẩn `RiskReport`.
- [docs/05_UX_ACCESSIBILITY_GUIDE.md](docs/05_UX_ACCESSIBILITY_GUIDE.md) — Hướng dẫn thiết kế UI/UX cho người lớn tuổi (`>= 20sp`, WCAG AAA) & wireframe 6 màn hình cốt lõi.
- [docs/06_TEST_PLAN_OEM.md](docs/06_TEST_PLAN_OEM.md) — Ma trận kiểm thử tự động, benchmark 60 mẫu, bảng test APK/Trojan và quy trình hardening 48h trên máy OEM (`PENDING_REAL_DEVICE_RUN`).
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md) — Chính sách quyền riêng tư song ngữ Việt–Anh (`v2.0.0`, sẵn sàng host GitHub Pages).
- [docs/07_PLAY_STORE_COMPLIANCE.md](docs/07_PLAY_STORE_COMPLIANCE.md) — Hồ sơ nộp Google Play Closed Testing: Data Safety, giải trình 4 quyền nhạy cảm, kịch bản video 45s, store listing VN/EN và hướng dẫn ký keystore.
- [docs/07B_CLOSED_TESTING_AND_LAUNCH.md](docs/07B_CLOSED_TESTING_AND_LAUNCH.md) — Nhật ký vận hành Closed Testing 14 ngày (`PENDING_CLOSED_TESTING_START`), quy trình vá `v1.0.1`, bản nháp đơn xin Production và bài viết seeding cộng đồng.
- [docs/08_OWASP_MASVS_AUDIT.md](docs/08_OWASP_MASVS_AUDIT.md) — Báo cáo tự kiểm toán bảo mật **OWASP MASVS v2** (7 nhóm kiểm tra, lộ trình `v2.1` và checklist 2 máy thật `PENDING_TWO_DEVICE_RUN`).
- [docs/09_CASE_STUDY_PORTFOLIO.md](docs/09_CASE_STUDY_PORTFOLIO.md) — Case Study kỹ thuật tổng kết 6 module phục vụ CV Android / Mobile Security Engineer.

---

## 7. Build & Kiểm thử

```powershell
# Kiểm tra style (Ktlint), Unit Test, cổng JaCoCo (>= 80% LINE) và build Debug APK
.\gradlew.bat ktlintCheck :core-security:test :core-security:jacocoTestCoverageVerification testDebugUnitTest assembleDebug --no-daemon --console=plain

# Đóng gói bản Release .aab bật R8/ProGuard (3.67 MB ở bản v2.0.0, tự ký nếu có keystore.properties hoặc biến môi trường)
.\gradlew.bat bundleRelease assembleRelease --no-daemon --console=plain
```

> Xem hướng dẫn tạo `upload-keystore.jks` ngoài repo tại [docs/07_PLAY_STORE_COMPLIANCE.md](docs/07_PLAY_STORE_COMPLIANCE.md).

---

## 8. Ảnh chụp màn hình & Demo (`PENDING_SCREENSHOT_CAPTURE`)

Ảnh chụp màn hình thực tế & GIF demo sẽ được bổ sung sau khi chạy bản dựng trên Emulator / thiết bị Android:
- Màn hình Home chữ to & Trạng thái bảo vệ an toàn
- Quét tin nhắn VNeID / Công an giả mạo với giải thích 4 câu hỏi cốt lõi
- App Guardian phát hiện tệp `.apk` sideload giả mạo / tổ hợp quyền Banking Trojan
- Màn hình Cảnh báo đỏ toàn màn hình + giọng đọc TTS tiếng Việt & giữ 3s tắt
- Màn hình Cứu hộ 1 chạm (`ACTION_DIAL`) & Cẩm nang xử lý sự cố
- Trung tâm Quyền riêng tư (Lịch sử cảnh báo, Whitelist/Blacklist, Xóa sạch dữ liệu)
