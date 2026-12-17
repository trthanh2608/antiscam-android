# Security Policy — Chính sách Bảo mật (Offline VN Anti-Scam)

## Supported Versions / Phiên bản được hỗ trợ

| Version | Target Milestone | Security Support |
|---|---|---|
| `v1.0.x` | Offline Core (Modules 1, 2, 3, 6-Core) | Active development (Sprint 0–4) |
| `v1.1.x` | Education & Ed25519 Signed Rulepack | Planned (Sprint 5) |
| `v2.0.x` | Family Guardian & OWASP MASVS Audit | Planned (Sprint 6) |

---

## Reporting a Vulnerability / Báo cáo Lỗ hổng Bảo mật

Nếu bạn phát hiện lỗ hổng bảo mật trong mã nguồn hoặc quy tắc phát hiện của **Offline VN Anti-Scam**, vui lòng **KHÔNG** mở GitHub Issue công khai cho các lỗ hổng có thể bị khai thác ngay (như vượt qua bộ lọc URL/APK hoặc lỗi xác thực chữ ký).

Vui lòng báo cáo riêng tư qua:
- **GitHub Security Advisories** (tab **Security -> Advisories -> Report a vulnerability** trên repository `trthanh2608/antiscam-android`).

### Quy trình phản hồi
1. Xác nhận đã tiếp nhận báo cáo trong vòng **48 giờ**.
2. Đánh giá mức độ nghiêm trọng và xác nhận tái hiện trong vòng **5 ngày làm việc**.
3. Phát hành bản vá trên `main` và ghi nhận công khai sau khi bản vá được phát hành (nếu người báo cáo đồng ý).

---

## Security Architecture Guarantees / Cam kết Kiến trúc Bảo mật

1. **Zero Network in `v1.0`**: `app/src/main/AndroidManifest.xml` ở bản `v1.0` tuyệt đối không khai báo `android.permission.INTERNET`, được kiểm tra tự động qua `ManifestComplianceTest` và GitHub Actions CI.
2. **No `AccessibilityService`**: Ứng dụng không sử dụng `BIND_ACCESSIBILITY_SERVICE` ở mọi phiên bản.
3. **RAM-Only Notification Analysis**: Thông báo SMS/Zalo sạch được phân tích trong bộ nhớ tạm và hủy ngay sau khi đánh giá, không ghi xuống Room/DataStore/Logcat.
4. **Local Credential Protection**: Mã PIN 4 số của người thiết lập được băm bằng `PBKDF2WithHmacSHA256` kèm salt ngẫu nhiên 16 byte; tắt hoàn toàn Android backup (`android:allowBackup="false"`).

---

## Honest Technical Limitations / Giới hạn Kỹ thuật Trung thực

Chi tiết xem tại [docs/02_THREAT_MODEL.md](docs/02_THREAT_MODEL.md):
- Không giải mã/đọc tin nhắn đầu cuối nếu người dùng tắt thông báo hoặc đọc trực tiếp bên trong ứng dụng chat.
- Không chặn hoặc ghi âm cuộc gọi thoại lừa đảo thuần túy không kèm đường link hoặc tệp `.apk`.
- Không tự động gỡ ứng dụng mã độc khi chưa có xác nhận của người dùng theo mô hình Android Sandbox không root.
