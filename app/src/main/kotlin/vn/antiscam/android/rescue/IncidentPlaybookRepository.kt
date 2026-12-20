package vn.antiscam.android.rescue

enum class IncidentScenarioId {
    INSTALLED_APK,
    LEAKED_OTP,
    TRANSFERRED_MONEY,
    SCANNED_FACE
}

data class IncidentPlaybook(
    val id: IncidentScenarioId,
    val title: String,
    val shortPrompt: String,
    val steps: List<String>
)

data class EmergencyHotline(
    val name: String,
    val phoneNumber: String,
    val description: String,
    val isPoliceOrAuthority: Boolean = false
)

/**
 * Offline incident response playbooks and verified Vietnamese emergency / bank lock hotlines.
 * Pure Kotlin so it can be unit-tested on the JVM without Android dependencies.
 */
object IncidentPlaybookRepository {

    val PLAYBOOKS: List<IncidentPlaybook> = listOf(
        IncidentPlaybook(
            id = IncidentScenarioId.INSTALLED_APK,
            title = "Đã lỡ cài tệp .apk lạ",
            shortPrompt = "Ví dụ: vừa tải VNeID giả, eTax giả, app từ Zalo/Chrome",
            steps = listOf(
                "Bấm nút 'Mở Chế độ máy bay' hoặc tắt ngay Wi-Fi / 4G để cắt kết nối kẻ gian.",
                "Bấm nút 'Mở danh sách ứng dụng để gỡ' và gỡ bỏ ngay ứng dụng vừa cài.",
                "Không mở ứng dụng ngân hàng trên máy này cho đến khi gỡ sạch app lạ.",
                "Dùng một điện thoại khác gọi người thân hoặc ngân hàng kiểm tra số dư."
            )
        ),
        IncidentPlaybook(
            id = IncidentScenarioId.LEAKED_OTP,
            title = "Đã lỡ đọc / nhập mã OTP",
            shortPrompt = "Ví dụ: vừa cung cấp mã 6 số hoặc mật khẩu cho người lạ",
            steps = listOf(
                "Gọi ngay tổng đài ngân hàng bên dưới để yêu cầu KHÓA THẺ / KHÓA TÀI KHOẢN.",
                "Ngắt cuộc gọi với kẻ gian và tuyệt đối không đọc thêm bất kỳ mã nào.",
                "Nhờ con cháu hỗ trợ đổi mật khẩu ứng dụng ngân hàng trên thiết bị an toàn.",
                "Kiểm tra lại lịch sử biến động số dư và lưu bằng chứng tin nhắn."
            )
        ),
        IncidentPlaybook(
            id = IncidentScenarioId.TRANSFERRED_MONEY,
            title = "Đã lỡ chuyển tiền",
            shortPrompt = "Ví dụ: đã chuyển khoản xác minh, nộp phí, chuyển cọc",
            steps = listOf(
                "Gọi ngay tổng đài ngân hàng báo giao dịch nghi ngờ lừa đảo để hỗ trợ tra soát.",
                "Chụp màn hình biên lai chuyển tiền, số tài khoản nhận và đoạn chat Zalo/SMS.",
                "Gọi người thân báo tình huống để đi cùng trình báo Công an phường/xã gần nhất.",
                "Tuyệt đối KHÔNG chuyển thêm tiền 'phí thu hồi' cho người lạ tự xưng luật sư."
            )
        ),
        IncidentPlaybook(
            id = IncidentScenarioId.SCANNED_FACE,
            title = "Đã lỡ quét khuôn mặt / gửi CCCD",
            shortPrompt = "Ví dụ: quay video khuôn mặt, chụp 2 mặt CCCD gửi qua link lạ",
            steps = listOf(
                "Bật Chế độ máy bay ngay nếu vừa làm theo trong ứng dụng tải ngoài.",
                "Gọi ngân hàng báo lộ ảnh CCCD / khuôn mặt để tạm khóa xác thực.",
                "Nhờ người thân đổi mật khẩu ngân hàng, VNeID và ứng dụng email quan trọng.",
                "Lưu lại số điện thoại, đường link và trình báo Công an phường/xã để được ghi nhận."
            )
        )
    )

    val AUTHORITY_HOTLINES: List<EmergencyHotline> = listOf(
        EmergencyHotline(
            name = "Công an khẩn cấp",
            phoneNumber = "113",
            description = "Báo tin khẩn cấp 24/7 khi bị đe dọa hoặc gặp sự cố nghiêm trọng.",
            isPoliceOrAuthority = true
        ),
        EmergencyHotline(
            name = "Phản ánh lừa đảo (Bộ TT&TT)",
            phoneNumber = "156",
            description = "Đầu số miễn phí phản ánh cuộc gọi rác, tin nhắn giả mạo lừa đảo.",
            isPoliceOrAuthority = true
        )
    )

    val BANK_HOTLINES: List<EmergencyHotline> = listOf(
        EmergencyHotline("Vietcombank", "1900545413", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("BIDV", "19009247", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("VietinBank", "1900558868", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("Agribank", "1900558818", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("Techcombank", "1800588822", "Miễn phí cuộc gọi — hỗ trợ 24/7"),
        EmergencyHotline("MB Bank", "1900545426", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("ACB", "1900545486", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("VPBank", "1900545415", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("TPBank", "1900585885", "Hỗ trợ khóa thẻ & tài khoản 24/7"),
        EmergencyHotline("Sacombank", "1800585888", "Miễn phí cuộc gọi — hỗ trợ 24/7")
    )
}
