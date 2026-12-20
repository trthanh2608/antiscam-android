# Báo cáo Tự kiểm toán Bảo mật — OWASP MASVS v2 (`v2.0.0`)

- **Ứng dụng**: Offline VN Anti-Scam (`vn.antiscam.android`)
- **Phiên bản kiểm toán**: `v2.0.0` (`versionCode = 3`)
- **Chuẩn đối chiếu**: **OWASP MASVS v2.0** (Storage, Crypto, Auth, Network, Platform, Code, Resilience)
- **Phạm vi**: Static code audit + Automated tests (**122/122 PASS**, JaCoCo **96.91% LINE**) + R8 release build (`3.67 MB` `.aab`). Kiểm thử động trên 2 máy vật lý được đánh dấu trung thực là `PENDING_TWO_DEVICE_RUN`.

---

## 1. Bảng Đánh giá theo 7 Nhóm OWASP MASVS v2

### 1.1. MASVS-STORAGE (Lưu trữ Dữ liệu Cục bộ)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **STORAGE-1** | Không lưu thông tin nhạy cảm không cần thiết | `ScamNotificationListener` quét **RAM-only** (SHA-256 cooldown 5 phút); tin nhắn sạch không bao giờ ghi xuống ổ đĩa. `FamilyAlertSummary` loại bỏ hoàn toàn nguyên văn SMS/Zalo. | **PASS** |
| **STORAGE-2** | Không rò rỉ dữ liệu qua Backup / Logcat | `android:allowBackup="false"`, `dataExtractionRules`/`fullBackupContent` được khai báo; **`0`** lời gọi `android.util.Log` / `println(` trong `src/main`; ProGuard strip `Log.*` ở bản release. | **PASS** |
| **STORAGE-2b** | Mã hóa khóa chia sẻ nghỉ trong Room DB | Hiện `FamilyGuardianEntity.sharedSecretBase64` lưu trong Room nội bộ (`app filesDir`, private sandbox). **Khuyến nghị nâng cấp `v2.1`**: bọc khóa bằng **Android Keystore** hoặc **SQLCipher**. | **GAP (Tracked → `v2.1`)** |
| **STORAGE-3** | Cho phép người dùng xóa toàn bộ dữ liệu | `PrivacyVaultRepository.wipeAllData()` xóa sạch 4 bảng Room (`alert_history`, `trusted_apps`, `custom_rules`, `family_guardians`) + DataStore + hủy WorkManager sync + xóa `rulepack_active.json`. | **PASS** |

### 1.2. MASVS-CRYPTO (Mật mã học Ứng dụng)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **CRYPTO-1** | Sử dụng thuật toán mật mã hiện đại, không tự chế | PIN: **PBKDF2-HMAC-SHA256** + salt ngẫu nhiên (`PinHasher`); Rulepack: **RFC 8032 Ed25519** (`net.i2p.crypto:eddsa:0.3.0`); Family relay: **AES-256-GCM** (`AES/GCM/NoPadding`, random 12-byte IV, 128-bit auth tag). | **PASS** |
| **CRYPTO-2** | Quản lý khóa an toàn, fail-closed | Private key Ed25519 giữ ngoài repo (`tools/sign_rulepack.py`); `PINNED_PUBLIC_KEY_BASE64` để rỗng fail-closed cho tới khi sinh cặp khóa production thật; `.gitignore` chặn `*.jks`, `*.keystore`, `keystore.properties`, `*.pyc`. | **PASS (chờ keygen prod)** |
| **CRYPTO-3** | Xác thực dữ liệu trước khi sử dụng (chống tamper/downgrade) | `Ed25519RulepackVerifier` kiểm tra chữ ký **trước khi parse JSON**, từ chối sửa 1 byte & hạ cấp phiên bản; `FamilyAlertPayloadBuilder` dùng AEAD AES-256-GCM từ chối sửa 1 byte ciphertext. | **PASS** |

### 1.3. MASVS-AUTH (Xác thực & Ghép đôi)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **AUTH-1** | Bảo vệ cài đặt nhạy cảm và thao tác xóa dữ liệu | `PinLockScreen` & hộp thoại xác nhận Wipe All Data trong `PrivacyCenterScreen` yêu cầu mã PIN 4 số (so sánh qua `PinHasher.verifyPin`). | **PASS** |
| **AUTH-2** | Giao thức ghép đôi thiết bị an toàn | `FamilyPairingProtocol`: mã 6 số + khóa 256-bit từ `SecureRandom`, **TTL 5 phút**, **dùng 1 lần (`consumed`)**, so sánh constant-time (`MessageDigest.isEqual`), tối đa **3** người thân, cần xác nhận vật lý trên máy bố mẹ. | **PASS** |

### 1.4. MASVS-NETWORK (Truyền tải Mạng)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **NETWORK-1** | Mã hóa toàn bộ lưu lượng mạng (TLS/HTTPS) | Cả `HttpsRulepackFetcher` lẫn `HttpsFamilyRelayClient` đều từ chối URL không bắt đầu bằng `https://` **trước khi mở kết nối**. | **PASS** |
| **NETWORK-2** | Tối thiểu hóa dữ liệu mạng & Zero telemetry | Không có analytics/ad/crash SDK. `RulepackFetcher` chỉ HTTP GET tĩnh (mặc định TẮT, giới hạn 256 KB). `FamilyAlertDispatcher` mặc định TẮT, chỉ gửi envelope AES-256-GCM. | **PASS** |

### 1.5. MASVS-PLATFORM (Tương tác Nền tảng Android)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **PLATFORM-1** | Nguyên tắc quyền tối thiểu (Least Privilege) | **`0`** quyền cấm: không có `BIND_ACCESSIBILITY_SERVICE`, `CALL_PHONE`, `READ_SMS`, `SEND_SMS`, `CAMERA`. Dùng `ACTION_DIAL` (gọi) và `ACTION_SENDTO` `smsto:` (SMS dự phòng) để người dùng tự xác nhận. | **PASS** |
| **PLATFORM-2** | Bảo vệ các component `exported` | `ScamNotificationListener` bảo vệ bởi `BIND_NOTIFICATION_LISTENER_SERVICE`; `ProtectionForegroundService` khai báo `exported="false"` + `specialUse`; `FullScreenAlertActivity` khai báo `exported="false"`; `ShareIntentExtractor` chỉ nhận `ACTION_SEND` `text/plain`. | **PASS** |

### 1.6. MASVS-CODE (Chất lượng Mã nguồn & Chuỗi cung ứng)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **CODE-1** | Kiểm thử tự động & độ bao phủ cao | **122/122** unit tests PASS (`:core-security`: 89, `:core-data`: 4, `:app`: 29); JaCoCo **96.91% LINE** (`>= 80%` gate). | **PASS** |
| **CODE-2** | Lint & kiểm tra tĩnh liên tục trên CI | `ktlintCheck`, `lintVitalRelease`, `ManifestComplianceTest`, và GitHub Actions CI đều PASS. | **PASS** |
| **CODE-3** | Tối thiểu hóa phụ thuộc reflection | Tự viết recursive-descent JSON parser (`ScamScenarioParser`, `RulepackJsonParser`), không kéo Gson/Jackson/reflection SDK nặng. | **PASS** |

### 1.7. MASVS-RESILIENCE (Khả năng Chống chịu)
| Mã kiểm tra | Yêu cầu | Bằng chứng thực tế | Trạng thái |
|---|---|---|---|
| **RESILIENCE-1** | Obfuscation & shrinking bản release | `isMinifyEnabled = true`, `isShrinkResources = true` (R8/ProGuard) — `app-release.aab` **`3.67 MB`**, unsigned `.apk` **`1.53 MB`**. | **PASS** |
| **RESILIENCE-2** | Phòng chống bypass phát hiện | Sửa lỗi homograph whitelist bypass trong `UrlAnalyzer` (`URL-03` chạy trước whitelist skip); `IMP-02` (sai chữ ký SHA-256) ghi đè cả cờ `isUserTrusted`. | **PASS** |

---

## 2. Lộ trình Cứng hóa Trung thực (`v2.1` Backlog)

| Ưu tiên | Hạng mục | Mô tả |
|---|---|---|
| **Cao** | Bọc khóa `sharedSecretBase64` bằng **Android Keystore / SQLCipher** | Ngăn trích xuất khóa ghép đôi nếu thiết bị đã bị root hoàn toàn. |
| **Cao** | Ghim `sha256CertDigests` thật cho 23 app VN & sinh cặp khóa **Ed25519** production | Thay thế giá trị rỗng fail-closed hiện tại bằng chứng thư trích từ `apksigner` / `tools/sign_rulepack.py`. |
| **Trung bình** | Rà soát `Room` migration tường minh thay vì `fallbackToDestructiveMigration()` | Bảo toàn lịch sử cảnh báo khi nâng cấp schema database ở các bản sau. |
| **Trung bình** | Network Security Config (`network_security_config.xml`) chặn cleartext toàn app | Bổ sung lớp chặn cấp OS song song với kiểm tra `https://` trong code. |

---

## 3. Checklist Kiểm thử Động trên 2 Thiết bị Thật (`PENDING_TWO_DEVICE_RUN`)

> Chưa có 2 máy Android vật lý kết nối trong môi trường dev/CI — giữ trạng thái trung thực `PENDING_TWO_DEVICE_RUN` để thực thi trước khi mở phát hành rộng `v2.0`.

| Bước kiểm thử | Kỳ vọng | Trạng thái |
|---|---|---|
| Tạo mã QR / 6 số trên máy bố mẹ → kiểm tra hết hạn sau 5 phút | Báo `Mã đã hết hạn 5 phút` | `PENDING_TWO_DEVICE_RUN` |
| Xác nhận ghép đôi mã 6 số lần 1 thành công, nhập lại lần 2 bị chặn | Báo `Mã này đã được sử dụng` | `PENDING_TWO_DEVICE_RUN` |
| Cố ghép thêm người thân thứ 4 | Chặn ở mức tối đa 3 người thân | `PENDING_TWO_DEVICE_RUN` |
| Bật Opt-in, tạo cảnh báo `CRITICAL` → kiểm tra payload HTTPS / SMS dự phòng | Không lộ nguyên văn SMS gốc; giải mã AES-256-GCM đúng | `PENDING_TWO_DEVICE_RUN` |
| Bấm **Hủy liên kết** 1 chạm & kiểm tra **Wipe All Data** | Xóa sạch bảng `family_guardians` và reset về Onboarding | `PENDING_TWO_DEVICE_RUN` |
| Kiểm tra pin nền 48h trên Samsung / Xiaomi / Oppo | Theo [06_TEST_PLAN_OEM.md](06_TEST_PLAN_OEM.md) | `PENDING_REAL_DEVICE_RUN` |
