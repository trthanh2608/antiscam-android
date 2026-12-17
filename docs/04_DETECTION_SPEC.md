# 04 — Đặc tả Detection Engine & Thuật toán Chấm điểm Rủi ro

- **Module áp dụng**: `:core-security` (Pure Kotlin JVM — zero Android SDK dependencies)
- **Mục tiêu**: Phát hiện chính xác các kịch bản lừa đảo phổ biến tại Việt Nam, trả về điểm rủi ro `0–100` kèm giải thích dễ hiểu (**Explainable Risk Report**), đạt `Recall >= 90%`, `False Positive < 5%` và thời gian xử lý `< 50ms`.
- **Tham chiếu**: [01_PRD_AND_SCOPE.md](01_PRD_AND_SCOPE.md), [02_THREAT_MODEL.md](02_THREAT_MODEL.md)

---

## 1. Kiến trúc Đường ống Phân tích 3 Tầng (3-Layer Signal Pipeline)

```mermaid
flowchart LR
    IN["Đầu vào:\n1) Text/URL (Module 1)\n2) APK/Package Metadata (Module 2)"] --> PRE["Chuẩn hóa & Kiểm tra Whitelist/Blacklist\n(Unicode NFC, bỏ dấu/teencode, trích xuất URL)"]
    PRE --> L1["Tầng 1: URL Static Analyzer\n(12 dấu hiệu URL-01..URL-12)"]
    PRE --> L2["Tầng 2: Tâm lý & Kịch bản VN\n(10 PSY + 8 SCN = 18 dấu hiệu)"]
    PRE --> L3["Tầng 3: APK, Quyền & Chứng thư\n(9 APK + 5 IMP = 14 dấu hiệu)"]
    L1 --> AGG["RiskScoreAggregator\n(Giới hạn nhóm + Cộng hưởng + Override)"]
    L2 --> AGG
    L3 --> AGG
    AGG --> OUT["RiskReport (0–100)\n4 Câu hỏi cốt lõi + Khuyến nghị"]
```

---

## 2. Danh mục Dấu hiệu Phát hiện (44 Signals)

> Tổng cộng có **44 dấu hiệu** thuộc 5 nhóm (`URL`: 12, `PSY`: 10, `SCN`: 8, `APK`: 9, `IMP`: 5) — vượt mức tối thiểu `>= 40` dấu hiệu theo kế hoạch.

### Nhóm A — URL & Domain Static Signals (`URL-01` .. `URL-12`)

| Signal ID | Tên dấu hiệu | Trọng số | Logic phát hiện | Điều kiện chống báo giả (FP Mitigation) |
|---|---|---|---|---|
| `URL-01` | Typosquatting tên miền chính chủ VN | **+35** | Tính khoảng cách Levenshtein (`<= 2`) hoặc thay ký tự (`0/o`, `1/l`, `rn/m`) so với danh sách tên miền chính chủ (`vneid.gov.vn`, `dichvucong.gov.vn`, `evn.com.vn`, ngân hàng lớn). | Bỏ qua nếu host khớp chính xác whitelist (`exact match` hoặc subdomain hợp lệ của root domain chính chủ). |
| `URL-02` | Giả mạo cấu trúc `.gov.vn` | **+40** | Host chứa chuỗi `gov`, `vneid`, `dichvucong`, `congan`, `thuenv` nhưng không kết thúc bằng `.gov.vn` (VD: `vneid-gov.vn`, `dichvucong.gov-vn.com`). | Kiểm tra strict suffix `.gov.vn` sau khi tách port/path. |
| `URL-03` | Punycode / IDN Homograph Attack | **+30** | Host chứa tiền tố `xn--` hoặc trộn bảng mã Unicode (Cyrillic/Latin lookalikes) nhằm giả mạo ký tự Việt/ASCII. | Không kích hoạt với tên miền tiếng Việt hợp lệ nếu nằm trong whitelist đã xác minh. |
| `URL-04` | Link tải trực tiếp tệp `.apk` | **+45** | Đường dẫn URL kết thúc bằng `.apk` hoặc query có `download=.apk` từ domain ngoài Google Play. | Chấp nhận ngoại lệ nếu domain là trang phát hành chính thức trong whitelist (hiếm). |
| `URL-05` | Sử dụng địa chỉ IP trần (Raw IP) | **+30** | Host là địa chỉ IPv4 (VD: `http://103.x.x.x/login`) hoặc IPv6 thay vì tên miền. | Bỏ qua các IP nội bộ LAN (`192.168.x.x`, `10.x.x.x`, `127.0.0.1`) nếu chỉ là tài liệu hướng dẫn kỹ thuật không kèm kịch bản lừa đảo. |
| `URL-06` | TLD rủi ro cao / hay bị lạm dụng | **+18** | Tên miền dùng TLD phổ biến trong phishing giá rẻ: `.top`, `.xyz`, `.click`, `.icu`, `.vip`, `.cc`, `.tk`, `.ml`, `.cfd`, `.shop` (khi đi kèm ngữ cảnh nhạy cảm). | Nếu đứng độc lập không có từ khóa nhạy cảm, không tự đẩy lên `HIGH`. |
| `URL-07` | Link rút gọn (URL Shortener) | **+15** | Host thuộc danh sách rút gọn (`bit.ly`, `tinyurl.com`, `bom.so`, `by.com.vn`, `s.net.vn`, `t.ly`, `rb.gy`). | Chỉ cộng điểm mạnh khi đi kèm tín hiệu tâm lý/kịch bản (`PSY`/`SCN`), tránh báo giả link bài báo. |
| `URL-08` | Giao thức không mã hóa `http://` ở ngữ cảnh nhạy cảm | **+15** | URL dùng `http://` (không phải `https://`) kèm đường dẫn `/login`, `/otp`, `/verify`, `/vneid`, `/bank`. | Không phạt với link tin tức thuần túy không có yếu tố xác thực/nhập liệu. |
| `URL-09` | Subdomain lồng sâu / Làm rối URL | **+20** | Host có `>= 4` cấp subdomain hoặc dùng ký tự `@` đánh lừa phần hiển thị (`https://vcb.com.vn@evil.top`). | Loại trừ subdomain CDN/báo chí phổ biến trong whitelist. |
| `URL-10` | Tên thương hiệu trong subdomain/path của domain lạ | **+25** | Tên ngân hàng/cơ quan nhà nước xuất hiện ở subdomain (`vietcombank.check-tk.xyz`) hoặc path của domain không thuộc whitelist. | Bỏ qua các bài viết tin tức báo chí chính thống (`vnexpress.net`, `tuoitre.vn`, `thanhnien.vn` trong whitelist báo chí). |
| `URL-11` | Đường dẫn mời gọi chuyển hướng Zalo/Telegram ẩn danh | **+15** | Link `zalo.me/...` hoặc `t.me/...` đi kèm nội dung đe dọa hoặc hứa hẹn trúng thưởng/việc làm. | Không phạt `zalo.me` nếu văn bản hoàn toàn bình thường (trao đổi công việc/bạn bè). |
| `URL-12` | Khớp Blacklist URL/SĐT do người dùng chặn | **+60** | URL, domain hoặc SĐT khớp danh sách chặn cục bộ trong Module 6. | Người dùng có thể gỡ khỏi Blacklist bất kỳ lúc nào. |

### Nhóm B — Psychological Manipulation Signals (`PSY-01` .. `PSY-10`)

| Signal ID | Tên dấu hiệu | Trọng số | Logic phát hiện | Điều kiện chống báo giả (FP Mitigation) |
|---|---|---|---|---|
| `PSY-01` | Ép thời gian khẩn cấp cực đoan | **+15** | Cụm từ đếm ngược/ép buộc: *"trong vòng 2 giờ"*, *"ngay lập tức"*, *"hạn chót hôm nay"*, *"nếu không sẽ bị..."*. | Cần phối hợp với tín hiệu khác để đạt `HIGH`; tin nhắn OTP ngân hàng thật không bị gắn cờ chỉ vì có *"có hiệu lực trong 2 phút"*. |
| `PSY-02` | Đe dọa pháp lý / Hình sự | **+25** | Từ khóa: *"khởi tố"*, *"lệnh bắt"*, *"tạm giam"*, *"phong tỏa tài sản"*, *"liên quan đường dây rửa tiền/ma túy"*, *"giấy triệu tập"*. | Giảm trọng số nếu ngữ cảnh là tin tức thời sự có URL báo chí chính thống. |
| `PSY-03` | Đe dọa cắt dịch vụ / Khóa tài khoản | **+20** | Từ khóa: *"cắt điện"*, *"ngừng cung cấp nước"*, *"khóa tài khoản vĩnh viễn"*, *"thu hồi SIM trong 2 giờ"*. | Kiểm tra đối chiếu với tin nhắn chăm sóc khách hàng hợp lệ không chứa link lạ/yêu cầu cài app. |
| `PSY-04` | Yêu cầu giữ bí mật / Cô lập nạn nhân | **+25** | Cụm từ: *"tuyệt đối giữ bí mật"*, *"không được nói cho người thân"*, *"vào phòng kín làm việc"*, *"đây là chuyên án mật"*. | Tín hiệu rất đặc trưng của lừa đảo, hầu như không xuất hiện trong thông báo hợp lệ. |
| `PSY-05` | Đòi cung cấp OTP / Mật khẩu / PIN / CVV | **+25** | Kết hợp động từ yêu cầu (*"gửi"*, *"nhập"*, *"đọc"*, *"cung cấp"*) + danh từ nhạy cảm (`OTP`, `mã xác nhận`, `mật khẩu`, `mã PIN`, `số CVV`). | **Quan trọng**: Loại trừ mẫu câu cảnh báo chống lừa đảo của ngân hàng thật như *"Tuyệt đối KHÔNG chia sẻ mã OTP cho bất kỳ ai"*. |
| `PSY-06` | Dụ quét khuôn mặt / Sinh trắc học qua link lạ | **+25** | Cụm từ *"cập nhật sinh trắc học"*, *"xác thực khuôn mặt"*, *"quay video khuôn mặt"* đi kèm URL ngoài app ngân hàng chính chủ. | Không gắn cờ nếu là thông báo hướng dẫn mở app ngân hàng trực tiếp không kèm link lạ. |
| `PSY-07` | Yêu cầu chia sẻ màn hình / Cài app điều khiển từ xa | **+30** | Đề cập *"chia sẻ màn hình"*, *"bật quyền trợ năng"*, *"cho phép cài đặt không rõ nguồn gốc"*, *"tải file apk để đồng bộ"*. | Rất hiếm trong giao dịch hành chính/ngân hàng chính thống. |
| `PSY-08` | Hứa hẹn lợi ích phi thực tế (FOMO / Tham lam) | **+20** | Cụm từ: *"trúng thưởng xe/tiền tỷ"*, *"việc nhẹ lương cao"*, *"hoàn tiền 100%"*, *"lãi suất 0% giải ngân ngay"*, *"cộng tác viên chốt đơn"*. | Tránh gắn cờ tin khuyến mãi thương mại điện tử thông thường không kèm link/chiêu trò chuyển tiền trước. |
| `PSY-09` | Giọng điệu mệnh lệnh quyền lực giả mạo | **+15** | Sử dụng văn phong công quyền sai chuẩn: *"Yêu cầu công dân chấp hành ngay"*, *"Cán bộ điều tra yêu cầu chuyển khoản xác minh"*. | Chỉ tính điểm phụ trợ khi có thêm kịch bản `SCN-*`. |
| `PSY-10` | Khuếch đại tổ hợp Tam giác Thao túng | **+15** | Kích hoạt tự động khi đồng thời có `>= 1` tín hiệu Đe dọa/Lợi ích (`PSY-02/03/08`) + Khẩn cấp (`PSY-01`) + Hành động (`PSY-05/06/07` hoặc có URL). | Chỉ kích hoạt khi hội tụ đủ 3 đỉnh tam giác thao túng. |

### Nhóm C — Vietnamese Scam Scenario Patterns (`SCN-01` .. `SCN-08`)

| Signal ID | Tên dấu hiệu | Trọng số | Logic phát hiện | Điều kiện chống báo giả (FP Mitigation) |
|---|---|---|---|---|
| `SCN-01` | Kịch bản giả danh Công an / Viện Kiểm sát / Tòa án | **+25** | Kết hợp danh xưng (*"Công an"*, *"Cục C02/C05"*, *"Viện kiểm sát"*, *"Tòa án nhân dân"*) với nội dung liên quan hồ sơ/án/chuyển tiền chứng minh vô tội. | Giảm điểm nếu là bài báo thông tin từ domain báo chí whitelist. |
| `SCN-02` | Kịch bản giả danh VNeID / Định danh mức 2 | **+25** | Đề cập *"VNeID"*, *"định danh điện tử mức 2"*, *"tích hợp BHYT/giấy phép lái xe"* kèm yêu cầu bấm link ngoài `.gov.vn` hoặc tải `.apk`. | Bỏ qua thông báo hợp lệ chỉ nhắc người dân ra công an phường/xã làm trực tiếp. |
| `SCN-03` | Kịch bản giả danh Điện lực (EVN) / Cấp nước | **+22** | Đề cập *"điện lực"*, *"EVN"*, *"hóa đơn tiền điện"* kèm hăm dọa cắt điện hoặc yêu cầu kết bạn Zalo nhân viên thu tiền/bấm link thanh toán lạ. | Không báo giả tin nhắn thông báo tiền điện hàng tháng chỉ nêu số tiền và mã khách hàng (không kèm link lạ). |
| `SCN-04` | Kịch bản giả danh Thuế (eTax) / BHXH (VssID) | **+22** | Đề cập *"Tổng cục Thuế"*, *"eTax"*, *"hoàn thuế"*, *"VssID"*, *"truy thu"* kèm link lạ hoặc file APK. | Bỏ qua tin nhắn chỉ chứa domain `.gov.vn` chính thức. |
| `SCN-05` | Kịch bản giả danh Ngân hàng nâng cấp bảo mật | **+22** | Đề cập tên ngân hàng VN + *"tài khoản bị khóa"*, *"nâng cấp bảo mật"*, *"hủy dịch vụ mất phí"* + kèm link xác thực. | Phân biệt rõ với tin nhắn biến động số dư hoặc OTP hợp lệ (không chứa link phishing). |
| `SCN-06` | Kịch bản giả danh Shipper / Giao hàng thu phí | **+20** | Đề cập *"đơn hàng"*, *"bưu tá"*, *"shipper"*, *"giao hàng không thành công"* kèm yêu cầu chuyển khoản trước 10k–30k hoặc bấm link xác nhận địa chỉ. | Tin nhắn giao hàng hợp lệ từ sàn TMĐT thường không đòi bấm link lạ hay chuyển khoản xác nhận ngoài app. |
| `SCN-07` | Kịch bản Tuyển CTV / Việc nhẹ lương cao / Trúng thưởng | **+20** | Đề cập *"làm nhiệm vụ online"*, *"chốt đơn nhận hoa hồng"*, *"nhận quà tri ân"* kèm link Telegram/Zalo hoặc chuyển tiền cọc. | Cần có yếu tố mời gọi chuyển tiền/link ngoài để tránh nhầm tin tuyển dụng bình thường. |
| `SCN-08` | Kịch bản Giả danh người thân gặp nạn / Vay gấp | **+22** | Nội dung xưng con/cháu/bạn bè với ngữ cảnh *"đổi số mới"*, *"đang cấp cứu/tai nạn"*, *"chuyển gấp tiền vào tài khoản này"* (khác tên chủ cũ). | Kích hoạt mức `CAUTION`/`HIGH` để nhắc người lớn tuổi **gọi lại số cũ kiểm chứng**. |

### Nhóm D — APK, Sideloading & Permission Matrix Signals (`APK-01` .. `APK-09`)

| Signal ID | Tên dấu hiệu | Trọng số | Logic phát hiện | Điều kiện chống báo giả (FP Mitigation) |
|---|---|---|---|---|
| `APK-01` | Ứng dụng cài đặt ngoài cửa hàng (Sideload) | **+25** | `InstallSourceInfo.installingPackageName` không thuộc whitelist cửa hàng tin cậy (`com.android.vending`, Galaxy Store, Xiaomi GetApps, Oppo App Market). | Không gắn cờ CRITICAL đơn lẻ (vì người dùng kỹ thuật có thể cài app hợp lệ); cho phép đánh dấu Tin cậy ở Module 6. |
| `APK-02` | Tệp `.apk` vừa tải về trong thư mục Downloads / Zalo | **+20** | `ApkDownloadWatcher` phát hiện tệp `.apk` mới xuất hiện và dùng `getPackageArchiveInfo` đọc metadata trước khi cài. | Nếu app chỉ là `.apk` thông thường không xin quyền nguy hiểm và không giả mạo tên, hiển thị mức `CAUTION`. |
| `APK-03` | Xin quyền Trợ năng (`BIND_ACCESSIBILITY_SERVICE`) | **+30** | Manifest của app/APK khai báo service `android.permission.BIND_ACCESSIBILITY_SERVICE`. | Khi kết hợp `APK-01` (Sideload), nguy cơ tăng vọt; app hỗ trợ chính thống trên Play Store sẽ được kiểm tra nguồn cài đặt. |
| `APK-04` | Xin quyền Vẽ đè màn hình (`SYSTEM_ALERT_WINDOW`) | **+20** | Manifest khai báo `android.permission.SYSTEM_ALERT_WINDOW`. | Nhiều app hợp lệ (như Messenger chat heads) dùng quyền này -> trọng số vừa phải nếu cài từ Play Store. |
| `APK-05` | Xin quyền Đọc/Nhận tin nhắn (`READ_SMS` / `RECEIVE_SMS`) | **+25** | Manifest khai báo `READ_SMS` hoặc `RECEIVE_SMS`. | Trừ app nhắn tin mặc định của hệ thống; rất nguy hiểm nếu app tiện ích/VNeID giả xin quyền này. |
| `APK-06` | Xin quyền Cài đặt gói khác (`REQUEST_INSTALL_PACKAGES`) | **+20** | Manifest khai báo `REQUEST_INSTALL_PACKAGES` (thường dùng làm dropper tải thêm payload). | Bỏ qua trình duyệt/cửa hàng ứng dụng mặc định của hệ thống. |
| `APK-07` | Xin quyền Quản trị thiết bị (`BIND_DEVICE_ADMIN`) | **+25** | Manifest khai báo receiver `BIND_DEVICE_ADMIN` gây khó khăn khi người dùng muốn gỡ ứng dụng. | Cho phép whitelist nếu là app quản trị thiết bị doanh nghiệp (MDM) do người dùng tự xác nhận. |
| `APK-08` | **Tổ hợp Banking Trojan chí mạng (Lethal Combo)** | **+45** | App/APK là Sideload (`APK-01` hoặc `APK-02`) **VÀ** xin `Accessibility` (`APK-03`) **VÀ** xin ít nhất 1 trong `{Overlay (APK-04), Read SMS (APK-05), Device Admin (APK-07)}`. | **Hard Override**: Tự động ép tổng điểm tối thiểu `>= 85` (`CRITICAL`). |
| `APK-09` | Siêu dữ liệu đáng ngờ / Che giấu ứng dụng | **+15** | Không có `LAUNCHER` activity (ẩn icon khỏi màn hình chính), `FLAG_DEBUGGABLE` bật trên bản phân phối ngoài, hoặc tên package ngẫu nhiên vô nghĩa. | Không tính nếu là service hệ thống của OEM (`system` / `updated-system-app`). |

### Nhóm E — App & Certificate Impersonation Signals (`IMP-01` .. `IMP-05`)

| Signal ID | Tên dấu hiệu | Trọng số | Logic phát hiện | Điều kiện chống báo giả (FP Mitigation) |
|---|---|---|---|---|
| `IMP-01` | Giả mạo tên ứng dụng chính chủ VN (Sai Package) | **+50** | Tên hiển thị (`applicationLabel`) giống/chứa tên ứng dụng trong `OfficialVnAppsRegistry` (VD: *"VNeID"*, *"VssID"*, *"eTax Mobile"*, *"Vietcombank"*) nhưng `packageName` **không khớp** bản chính thức. | Loại trừ các app phụ trợ hợp pháp nếu có suffix rõ ràng nằm trong danh sách ngoại lệ (VD: widget, bàn phím) hoặc được người dùng đưa vào Whitelist. **Hard Override**: sàn điểm `>= 85` nếu là Sideload. |
| `IMP-02` | Sai chữ ký số chứng thư (`SHA-256` Mismatch) | **+60** | `packageName` trùng khớp chính xác app trong `OfficialVnAppsRegistry` (VD: `com.vnid`), nhưng `SHA-256` digest từ `SigningInfo` **không khớp** chứng thư chính thức. | **Hard Override**: Sàn điểm `>= 90` (`CRITICAL`) — dấu hiệu chắc chắn của app bị đóng gói lại (repackaged/trojanized). |
| `IMP-03` | Package Name giả danh tinh vi | **+35** | Package name không trùng nhưng bắt chước cấu trúc chính chủ (VD: `com.vneid.capnhat`, `vn.gov.vneid.fix`, `com.evn.hoadon.apk`). | Kiểm tra so sánh với danh sách `officialPackageName` để không trùng chính chủ. |
| `IMP-04` | App cài ngoài chứa từ khóa cơ quan công quyền | **+25** | App Sideload (`APK-01`) có tên chứa từ khóa nhạy cảm VN (*"Công an"*, *"Dịch vụ công"*, *"Định danh"*, *"Thuế"*, *"Điện lực"*) ngoài danh bạ chính chủ. | Chỉ kích hoạt với app Sideload để tránh báo nhầm app tiện ích địa phương trên Play Store. |
| `IMP-05` | Tệp `.apk` chưa cài giả mạo tên/chữ ký chính chủ | **+50** | Tệp `.apk` phát hiện bởi `ApkDownloadWatcher` có label/package giống `OfficialVnAppsRegistry` nhưng chữ ký trong `PackageInfo.signingInfo` không khớp hoặc chưa xác thực. | Đánh dấu `CRITICAL` ngay lập tức trước khi người dùng kịp bấm nút "Cài đặt". |

---

## 3. Công thức Chấm điểm Rủi ro (`0–100`)

Để đảm bảo công bằng, tránh tình trạng nhiều dấu hiệu nhỏ cộng dồn thành báo giả, đồng thời không bỏ lọt các trường hợp nguy hiểm rõ ràng, `RiskScoreAggregator` áp dụng công thức 4 bước:

### Bước 1: Tính tổng có trần theo từng nhóm (Group-capped Sum)
Với tập dấu hiệu kích hoạt $S$:
- $\text{Score}_{URL} = \min\left(60, \sum_{s \in S \cap URL} w(s)\right)$
- $\text{Score}_{PSY} = \min\left(45, \sum_{s \in S \cap PSY} w(s)\right)$
- $\text{Score}_{SCN} = \min\left(35, \sum_{s \in S \cap SCN} w(s)\right)$
- $\text{Score}_{APK} = \min\left(65, \sum_{s \in S \cap APK} w(s)\right)$
- $\text{Score}_{IMP} = \min\left(70, \sum_{s \in S \cap IMP} w(s)\right)$

$$\text{BaseScore} = \text{Score}_{URL} + \text{Score}_{PSY} + \text{Score}_{SCN} + \text{Score}_{APK} + \text{Score}_{IMP}$$

### Bước 2: Điểm cộng hưởng đa tầng (Cross-Layer Synergy Bonus)
- Nếu **tin nhắn** kích hoạt đồng thời cả 3 lớp (`URL >= 1` AND `PSY >= 1` AND `SCN >= 1`): cộng **`+15`** điểm.
- Nếu **ứng dụng/APK** kích hoạt đồng thời Sideload/Quyền (`APK >= 1`) AND Giả mạo (`IMP >= 1`): cộng **`+15`** điểm.

### Bước 3: Quy tắc sàn cứng nguy hiểm (Critical Hard Overrides)
- Nếu có `IMP-02` (Sai SHA-256 trên package chính chủ): $\text{Score} = \max(\text{Score}, 90)$.
- Nếu có `APK-08` (Lethal Banking Trojan Combo) hoặc (`IMP-01` / `IMP-05` kèm Sideload): $\text{Score} = \max(\text{Score}, 85)$.
- Nếu có `URL-12` (nằm trong Blacklist người dùng): $\text{Score} = \max(\text{Score}, 75)$.
- Nếu toàn bộ URL & App đều nằm trong **Whitelist tin cậy** và không có `IMP-02`: ép về `0` (`SAFE`).

### Bước 4: Giới hạn biên & Phân ngưỡng hành động
$$\text{FinalScore} = \text{clamp}(\text{Score}, 0, 100)$$

| Khoảng điểm | Mức độ (`RiskLevel`) | Màu UI | Hành động hệ thống (Modules 1, 2, 3) |
|---|---|---|---|
| **0 – 24** | `SAFE` (An toàn) | Xanh lá | Không cảnh báo. Nếu là thông báo RAM-only -> hủy dữ liệu ngay, **không lưu DB**. |
| **25 – 49** | `CAUTION` (Cần chú ý) | Vàng hổ phách | Hiển thị banner nhắc nhẹ / nhãn "Cần kiểm chứng lại trước khi làm theo". |
| **50 – 74** | `HIGH` (Rủi ro cao) | Cam đậm | Thông báo ưu tiên cao, lưu vào lịch sử cảnh báo, đề xuất gọi người thân kiểm tra. |
| **75 – 100** | `CRITICAL` (Nguy hiểm) | **Đỏ toàn màn hình** | Bung `FullScreenAlertActivity` trong `<= 2s`, tự đọc TTS tiếng Việt, bật One-Tap Rescue, nút đóng nhấn giữ 3 giây. |

---

## 4. Danh bạ Ứng dụng Chính chủ VN (`OfficialVnAppsRegistry`) & Whitelist

### 4.1. Cấu trúc JSON chuẩn cho `official_vn_apps.json`
> Lưu ý kỹ thuật: Giá trị `sha256CertDigests` bên dưới được đặt placeholder `TO_BE_EXTRACTED_FROM_PLAY_STORE_APK` ở Sprint 0 và sẽ được trích xuất trực tiếp từ các bản phát hành chính thức trên Google Play bằng `apksigner` / `keytool` ở Sprint 2 (Task `2.1.2`) để đảm bảo độ chính xác tuyệt đối 100%.

```json
{
  "version": "1.0.0",
  "apps": [
    {
      "id": "vneid",
      "appName": "VNeID",
      "aliases": ["VNeID", "Dinh danh dien tu", "Bo Cong An VNeID"],
      "officialPackageName": "com.vnid",
      "sha256CertDigests": ["TO_BE_EXTRACTED_FROM_PLAY_STORE_APK"],
      "category": "GOVERNMENT",
      "officialDomains": ["vneid.gov.vn", "dichvucong.gov.vn"]
    },
    {
      "id": "vssid",
      "appName": "VssID",
      "aliases": ["VssID", "BHXH so", "Bao hiem xa hoi"],
      "officialPackageName": "com.bhxhapp",
      "sha256CertDigests": ["TO_BE_EXTRACTED_FROM_PLAY_STORE_APK"],
      "category": "GOVERNMENT",
      "officialDomains": ["baohiemxahoi.gov.vn"]
    },
    {
      "id": "etax",
      "appName": "eTax Mobile",
      "aliases": ["eTax", "eTax Mobile", "Thue dien tu"],
      "officialPackageName": "com.etax.mobile",
      "sha256CertDigests": ["TO_BE_EXTRACTED_FROM_PLAY_STORE_APK"],
      "category": "GOVERNMENT",
      "officialDomains": ["thuedientu.gdt.gov.vn", "gdt.gov.vn"]
    }
  ]
}
```

### 4.2. Nhóm đối tượng trong `OfficialVnAppsRegistry` (Mục tiêu Sprint 2)
- **Cơ quan Nhà nước & Tiện ích**: `VNeID`, `VssID`, `eTax Mobile`, `EVN CSKH` (Miền Bắc/Trung/Nam/HCM/Hà Nội).
- **15 Ngân hàng & Ví điện tử phổ biến tại VN**: Vietcombank, BIDV, VietinBank, Agribank, Techcombank, MB Bank, ACB, VPBank, TPBank, Sacombank, VIB, HDBank, SHB, MoMo, ZaloPay.

### 4.3. Quy tắc Chống báo giả (False Positive Mitigation)
1. **Whitelist tên miền chính thức**: `*.gov.vn` (kiểm tra exact suffix, không chứa `-gov.vn`), tên miền chính thức của 15 ngân hàng, `evn.com.vn`, sàn TMĐT lớn (`shopee.vn`, `lazada.vn`, `tiki.vn`) và các trang báo chí chính thống.
2. **Loại trừ mẫu OTP / Biến động số dư hợp lệ**: Tin nhắn có chứa câu khuyến cáo bảo mật chuẩn (VD: *"KHÔNG cung cấp OTP cho bất kỳ ai"*) và **không chứa** URL ngoài whitelist sẽ được trừ điểm `PSY-05` để tránh báo nhầm tin nhắn thật từ ngân hàng.
3. **Cooldown 5 phút**: `NotificationListenerService` lưu hash tạm (in-memory LRU cache) cặp `(packageName, contentHash)` trong 5 phút để không cảnh báo lặp lại liên tục cho một hội thoại.
4. **Whitelist do người dùng cấu hình**: Ứng dụng hoặc tên miền được người con bấm *"Tin cậy"* ở Module 6 sẽ bỏ qua cảnh báo (trừ lỗi sai chữ ký `IMP-02` luôn có cảnh báo cảnh tỉnh).

---

## 5. Chuẩn đầu ra Giải thích Rủi ro (`RiskReport`)

Mọi cảnh báo (`CAUTION`, `HIGH`, `CRITICAL`) đều phải sinh ra đối tượng `RiskReport` trả lời đầy đủ **4 câu hỏi cốt lõi** bằng tiếng Việt đời thường:

```kotlin
enum class RiskLevel { SAFE, CAUTION, HIGH, CRITICAL }

data class RiskReport(
    val score: Int,                        // 0..100
    val level: RiskLevel,                  // SAFE / CAUTION / HIGH / CRITICAL
    val triggeredSignalIds: List<String>,  // VD: ["SCN-02", "URL-02", "PSY-01"]
    // 1. Vì sao đáng ngờ?
    val reasons: List<String>,             // Tối đa 3 lý do ngắn gọn, không thuật ngữ IT
    // 2. Nguy hiểm gì?
    val potentialImpact: String,           // Hậu quả cụ thể nếu làm theo
    // 3. Làm gì tiếp?
    val recommendedActions: List<String>,  // Các bước hành động rõ ràng
    // 4. Nhờ ai?
    val supportGuidance: String            // Gợi ý gọi người thân / tổng đài chính thức
)
```

### Ví dụ đầu ra `RiskReport` thực tế
```json
{
  "score": 92,
  "level": "CRITICAL",
  "triggeredSignalIds": ["SCN-02", "URL-02", "URL-04", "PSY-01", "PSY-02"],
  "reasons": [
    "Đường link giả mạo trang web chính thức của nhà nước (không phải đuôi .gov.vn).",
    "Nội dung giục cài file ứng dụng (.apk) ngoài cửa hàng Google Play.",
    "Dùng lời lẽ dọa khóa hồ sơ / khởi tố để gây hoảng sợ gấp gáp."
  ],
  "potentialImpact": "Nếu cài ứng dụng từ link này, kẻ gian có thể đọc trộm tin nhắn OTP và tự động rút tiền trong tài khoản ngân hàng.",
  "recommendedActions": [
    "Dừng ngay mọi thao tác, KHÔNG bấm vào đường link và KHÔNG tải file.",
    "Cơ quan công an và dịch vụ công không bao giờ yêu cầu cài app qua link Zalo/SMS."
  ],
  "supportGuidance": "Bấm nút màu xanh bên dưới để gọi ngay cho người thân kiểm tra giúp."
}
```

---

## 6. Bộ Kiểm thử Chuẩn (60-Sample Benchmark Protocol)

Ở Sprint 1 và Sprint 4, `:core-security` được kiểm định tự động trên tập **60 mẫu kiểm thử chuẩn** (chia rõ để đo Precision/Recall):
- **40 mẫu Lừa đảo thực tế (Scam)**:
  - 8 mẫu giả Công an + VNeID (kèm link giả & kịch bản cài `.apk`)
  - 6 mẫu giả Điện lực EVN / Cấp nước / Thuế eTax / VssID
  - 8 mẫu giả Ngân hàng (khóa tài khoản, cập nhật sinh trắc học, link phishing/punycode)
  - 6 mẫu giả Shipper / Giao hàng thu phí nhỏ / Trúng thưởng / Việc nhẹ lương cao
  - 6 mẫu giả người thân hỏi vay tiền gấp / Link rút gọn điều hướng Zalo
  - 6 bộ metadata APK giả mạo (Banking Trojan Sideload + Accessibility + Overlay, sai SHA-256 VNeID/ngân hàng)
- **20 mẫu Sạch dễ gây nhầm lẫn (Tricky Benign)**:
  - 6 tin nhắn OTP và biến động số dư thật của ngân hàng VN (chứa từ khóa `OTP`, `2 phút`, cảnh báo *"không chia sẻ OTP"*)
  - 4 tin nhắn thông báo tiền điện EVN, thông báo đóng tiền nước, lịch hẹn VNeID thật tại phường/xã
  - 4 tin nhắn giao hàng thật từ sàn TMĐT / đơn vị vận chuyển chính thống
  - 3 tin tức báo chí nhắc đến *"lừa đảo Công an"*, *"cảnh báo VNeID giả"* từ domain báo chính thống
  - 3 bộ metadata ứng dụng hợp lệ từ Google Play (kèm 1 app dùng Overlay hợp lệ như Messenger)

**Tiêu chuẩn đạt (Acceptance Gates)**:
- `Recall >= 90%` (phát hiện đúng `>= 36/40` mẫu lừa đảo ở mức `HIGH`/`CRITICAL`).
- `False Positive Rate < 5%` (tối đa `< 1/20` mẫu sạch bị báo nhầm `HIGH`/`CRITICAL`).
- `Average Latency < 50ms` trên mỗi mẫu đầu vào.
