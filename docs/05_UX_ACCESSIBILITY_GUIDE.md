# 05 — Hướng dẫn Thiết kế UX & Khả năng Tiếp cận (Elderly-First Accessibility Guide)

- **Đối tượng mục tiêu**: Người lớn tuổi (55–75 tuổi) sử dụng điện thoại Android tầm trung, thường bật cỡ chữ hệ thống `1.3x–1.5x`.
- **Nguyên tắc cốt lõi**: **Rõ ràng hơn thông minh — Chậm mà chắc — Không thuật ngữ CNTT**.
- **Tham chiếu**: [PROJECT_RULES.md](../PROJECT_RULES.md#4-quy-t%E1%BA%AFc-ux--accessibility-%C6%B0u-ti%C3%AAn-ng%C6%B0%E1%BB%9Di-l%E1%BB%9Bn-tu%E1%BB%95i), [01_PRD_AND_SCOPE.md](01_PRD_AND_SCOPE.md)

---

## 1. Hệ thống Thiết kế Chuẩn Tiếp cận (Design System Tokens)

### 1.1. Thang Chữ (Typography Scale)
Mọi màn hình chính của bố mẹ phải chịu được `fontScale = 1.5f` (và không vỡ layout ở `2.0f`) bằng cách dùng layout co giãn (`Column`, `Modifier.verticalScroll`, không cố định chiều cao card theo `dp`).

| Role | Cỡ chữ tối thiểu | Line Height | Trọng lượng | Ứng dụng |
|---|---|---|---|---|
| `displayTitle` | **28sp** | 36sp | Bold (700) | Tiêu đề Cảnh báo Đỏ (`NGUY HIỂM!`), trạng thái Home |
| `headline` | **24sp** | 32sp | Bold (700) | Tiêu đề màn hình, tên câu hỏi trong `RiskReport` |
| `bodyPrimary` | **20sp** | 28sp | Normal / Medium | Toàn bộ nội dung giải thích, hướng dẫn từng bước |
| `buttonLabel` | **20sp** | 24sp | SemiBold (600) | Nhãn nút bấm lớn (`KIỂM TRA NGAY`, `GỌI NGƯỜI THÂN`) |
| `captionSupport` | **16sp** | 22sp | Medium (500) | Nhãn phụ tối thiểu (không được nhỏ hơn `16sp` ở màn hình bố mẹ) |

### 1.2. Bảng màu Tương phản Cao (WCAG AAA `>= 7:1`)

| Trạng thái | Màu nền (Surface) | Màu chữ / Icon (OnSurface) | Tỷ lệ tương phản mục tiêu | Ý nghĩa |
|---|---|---|---|---|
| **SAFE (An toàn)** | `#FFFFFF` / `#E8F5E9` | `#0D3B16` (Xanh đậm) | `>= 10:1` | Máy đang được bảo vệ / Nội dung an toàn |
| **CAUTION (Cần chú ý)** | `#FFF8E1` | `#4E2A00` (Nâu hổ phách đậm) | `>= 9:1` | Có dấu hiệu lạ, cần kiểm chứng lại |
| **HIGH (Rủi ro cao)** | `#FFF0E5` | `#6E1F00` (Cam cháy đậm) | `>= 8:1` | Rất giống kịch bản lừa đảo, không làm theo |
| **CRITICAL (Nguy hiểm)** | `#B71C1C` (Đỏ thẫm) | `#FFFFFF` (Trắng tinh) | `>= 7.5:1` | Cảnh báo toàn màn hình + TTS tiếng Việt |
| **Nền chính (Neutral)** | `#FFFFFF` / `#F5F7FA` | `#111827` (Đen than) | `>= 15:1` | Văn bản đọc hàng ngày, dễ nhìn ngoài trời |

### 1.3. Chuẩn Vùng chạm & Tương tác An toàn
- **Vùng chạm tối thiểu**: `48dp x 48dp` cho mọi icon/nút phụ.
- **Nút hành động chính**: Chiều cao tối thiểu **`56dp`**, kéo rộng hết chiều ngang (`fillMaxWidth()`), khoảng cách giữa các nút `>= 12dp` để tránh chạm nhầm.
- **Nút Cứu hộ khẩn cấp (`GỌI NGƯỜI THÂN`)**: Chiều cao **`64dp`–`72dp`**, màu nổi bật kèm biểu tượng điện thoại lớn.
- **Chống tắt nhầm Cảnh báo Đỏ**: Nút đóng trên `FullScreenAlertActivity` yêu cầu **nhấn giữ liên tục 3 giây** (hiển thị vòng tiến trình rõ ràng: *"Giữ 3 giây để đóng nếu bạn chắc chắn an toàn"*).

---

## 2. Từ điển Ngôn ngữ Đời thường (Cấm thuật ngữ IT)

| Thuật ngữ kỹ thuật (Cấm dùng trên UI bố mẹ) | Cách diễn đạt thuần Việt bắt buộc trên UI |
|---|---|
| *Phishing URL / Typosquatting* | *Đường link lạ giả mạo trang web chính thức* |
| *Punycode / Homograph* | *Link dùng ký tự đánh lừa mắt nhìn giống web thật* |
| *Sideloading APK* | *Ứng dụng cài từ bên ngoài (Zalo/trình duyệt), không qua Google Play* |
| *Accessibility Service* | *Quyền điều khiển màn hình & bấm nút thay bạn* |
| *System Alert Window / Overlay* | *Quyền vẽ đè lên ứng dụng ngân hàng để che màn hình* |
| *SHA-256 Certificate Mismatch* | *Ứng dụng giả danh (chữ ký gốc không khớp cơ quan thật)* |
| *Notification Listener* | *Quyền đọc lướt thông báo để cảnh báo sớm (không lưu tin sạch)* |
| *Wipe All Data* | *Xóa sạch toàn bộ dữ liệu đã lưu trên máy* |

---

## 3. Wireframe 6 Màn hình Cốt lõi

### Màn hình 1: Onboarding 4 Bước (Dành cho Người con thiết lập)
```text
+------------------------------------------+
|  THIẾT LẬP BẢO VỆ CHO GIA ĐÌNH (Bước 2/4)|
|  [======------------]                    |
+------------------------------------------+
|  Bật đọc lướt thông báo tin nhắn         |
|                                          |
|  - Chỉ kiểm tra tạm trên bộ nhớ máy      |
|  - Tin nhắn bình thường KHÔNG bị lưu lại |
|  - Tự động cập nhật ngay khi quay lại    |
|                                          |
|  Trạng thái hiện tại: [ ĐÃ BẬT ✓ ]       |
|                                          |
|  [     MỞ CÀI ĐẶT CẤP QUYỀN (56dp)     ] |
|                                          |
|  Bước 3: Nhập SĐT người thân tin cậy     |
|  Bước 4: Đặt mã PIN 4 số khóa Cài đặt    |
|                                          |
|  [          TIẾP TỤC (56dp)            ] |
+------------------------------------------+
```
- **Ghi chú kỹ thuật**: Tự động kiểm tra lại trạng thái quyền trong `onResume()`. Không dùng `CALL_PHONE`; lưu SĐT để điền sẵn vào `ACTION_DIAL`.

### Màn hình 2: Home Chữ To & Trạng thái Bảo vệ (Màn hình chính của Bố mẹ)
```text
+------------------------------------------+
|  LÁ CHẮN GIA ĐÌNH              [Cài đặt🔒]|
+------------------------------------------+
|  +------------------------------------+  |
|  |  [✓]  ĐIỆN THOẠI ĐANG ĐƯỢC BẢO VỆ  |  |
|  |       Hoạt động 100% không cần mạng|  |
|  +------------------------------------+  |
|                                          |
|  [ 🔍 KIỂM TRA TIN NHẮN / ĐƯỜNG LINK ]   |  (56dp+, Nền xanh đậm)
|                                          |
|  [ 🛡️ KIỂM TRA ỨNG DỤNG TRÊN MÁY     ]   |  (56dp+)
|                                          |
|  [ 🆘 CỨU HỘ KHẨN CẤP & CẨM NANG     ]   |  (56dp+, Viền đỏ nổi bật)
|                                          |
|  [ 🔊 TẬP DƯỢT CẢNH BÁO ĐỂ LÀM QUEN  ]   |  (56dp+, Module 6)
+------------------------------------------+
```

### Màn hình 3: Kiểm tra Tin nhắn / Link & Báo cáo Giải thích Rủi ro (`RiskReport`)
```text
+------------------------------------------+
|  ← Quay lại    KIỂM TRA TIN NHẮN / LINK  |
+------------------------------------------+
|  Dán tin nhắn hoặc đường link vào đây:   |
|  +------------------------------------+  |
|  | "VNeID chưa kích hoạt mức 2, vào   |  |
|  |  vneid-gov.vn tải file cài đặt..." |  |
|  +------------------------------------+  |
|  [ 📋 DÁN TỪ BỘ NHỚ ]  [ 🔍 KIỂM TRA ]   |
|------------------------------------------|
|  KẾT QUẢ: [ ⚠️ NGUY HIỂM CAO - 92/100 ]  |
|                                          |
|  1. Vì sao đáng ngờ?                     |
|     • Link giả mạo (.vn sai cấu trúc)    |
|     • Giục tải file .apk ngoài GooglePlay|
|  2. Nguy hiểm gì?                        |
|     Kẻ gian có thể đọc OTP & rút tiền.   |
|  3. Làm gì tiếp?                         |
|     KHÔNG bấm link, KHÔNG tải file.      |
|  4. Nhờ ai?                              |
|     [ 📞 GỌI NGƯỜI THÂN KIỂM TRA (64dp) ]|
+------------------------------------------+
```

### Màn hình 4: Kiểm tra Ứng dụng trên máy & Thu hồi Quyền (Module 2)
```text
+------------------------------------------+
|  ← Quay lại    ỨNG DỤNG TRÊN MÁY         |
+------------------------------------------+
|  [ ĐỎ: NGUY HIỂM (1) ]  [ CẦN CHÚ Ý (2) ]|
|                                          |
|  +------------------------------------+  |
|  | ⚠️ VNeID Cập Nhật (Từ ngoài CH Play)|  |
|  | • Sai chữ ký ứng dụng nhà nước thật|  |
|  | • Đang xin quyền điều khiển màn hình|  |
|  |                                    |  |
|  | [ HƯỚNG DẪN TẮT QUYỀN & GỠ NGAY ]  |  |  (Mở thẳng App Info)
|  +------------------------------------+  |
|                                          |
|  +------------------------------------+  |
|  | ✓ Vietcombank (Từ Google Play)     |  |
|  |   Đúng chữ ký chính chủ            |  |
|  +------------------------------------+  |
+------------------------------------------+
```

### Màn hình 5: Cảnh báo Đỏ Toàn màn hình (`CRITICAL`) + TTS Tiếng Việt (Module 3)
```text
+==========================================+
|  NỀN ĐỎ THẪM (#B71C1C) — CHỮ TRẮNG LỚN   |
|                                          |
|          🚨 DỪNG LẠI NGAY! 🚨            |
|     CẢNH BÁO NGUY CƠ LỪA ĐẢO RẤT CAO     |
|                                          |
|  🔊 Đang đọc cảnh báo bằng tiếng Việt... |
|     [ 🔇 Tắt tiếng đọc ]                 |
|                                          |
|  Lý do:                                  |
|  • Ứng dụng tải từ Zalo giả danh VNeID   |
|  • Xin quyền đọc tin nhắn ngân hàng      |
|                                          |
|  [ 📞 GỌI NGAY CHO NGƯỜI THÂN (72dp) ]   |  (Màu trắng/xanh tương phản cao)
|                                          |
|  [ 🗑️ MỞ TRANG GỠ ỨNG DỤNG NÀY (56dp) ]  |
|                                          |
|  ( Nhấn giữ 3 giây để đóng cảnh báo )    |
+==========================================+
```

### Màn hình 6: Cứu hộ Khẩn cấp & Trung tâm Quyền riêng tư (Modules 3 & 6)
```text
+------------------------------------------+
|  ← Quay lại    CỨU HỘ & QUYỀN RIÊNG TƯ   |
+------------------------------------------+
|  CỨU HỘ NHANH KHI LỠ LÀM THEO:           |
|  [ 📞 Gọi Con/Cháu ]  [ ✈️ Tắt Wi-Fi/Mạng]|
|  • Đã cài file lạ? -> Tắt mạng & gỡ app  |
|  • Đã lộ OTP/Chuyển tiền? -> Gọi khóa thẻ|
|    (VCB: 1900545413 | BIDV: 19009247 ...) |
|------------------------------------------|
|  QUYỀN RIÊNG TƯ (Mở khóa bằng PIN 🔒)    |
|  • Dữ liệu lưu: Chỉ lịch sử cảnh báo     |
|  • Tin nhắn sạch: Không bao giờ lưu      |
|  [ 📜 Xem lịch sử ] [ ✓ DS Tin cậy/Chặn ]|
|  [ 🗑️ XÓA TOÀN BỘ DỮ LIỆU (Wipe Data) ]  |
+------------------------------------------+
```

---

## 4. Checklist Kiểm tra UI trước khi Merge (Definition of Done cho UI)
1. Đã bật giả lập Font Size **1.5x** trong Android Settings và kiểm tra không bị cắt chữ (`ellipsis` bất đắc dĩ) ở các nút hành động chính.
2. Không có câu thông báo nào chứa từ khóa IT tiếng Anh khó hiểu đối với người lớn tuổi.
3. Nút gọi người thân sử dụng `Intent.ACTION_DIAL`, không tự động gọi trực tiếp.
4. Màn hình Lịch sử cảnh báo, Danh sách tin cậy/chặn và Xóa toàn bộ dữ liệu đều được khóa sau màn hình nhập PIN 4 số.
