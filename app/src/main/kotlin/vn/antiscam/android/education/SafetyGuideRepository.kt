package vn.antiscam.android.education

/**
 * One concise, jargon-free safety guide card tailored for seniors and families.
 */
data class SafetyTipCard(
    val id: String,
    val category: EducationCategory,
    val title: String,
    val warningSign: String,
    val tips: List<String>,
    val rememberRule: String
)

/**
 * Offline library of 9 plain-Vietnamese scam prevention guides (3 bullets per scenario).
 */
object SafetyGuideRepository {

    private val guides: List<SafetyTipCard> = listOf(
        SafetyTipCard(
            id = "GUIDE-01",
            category = EducationCategory.POLICE_VNEID,
            title = "Giả danh Công an / Viện kiểm sát",
            warningSign = "Dọa liên quan vụ án, bắt giữ bí mật hoặc đòi chuyển tiền chứng minh.",
            tips = listOf(
                "Cơ quan pháp luật không làm việc hay dọa bắt qua Zalo hoặc điện thoại.",
                "Đừng nghe lời giữ bí mật — hãy kể ngay cho con cháu nghe.",
                "Tuyệt đối không chuyển tiền vào bất kỳ tài khoản 'tạm giữ' nào."
            ),
            rememberRule = "Ai bảo giữ bí mật và chuyển tiền xác minh đều là lừa đảo."
        ),
        SafetyTipCard(
            id = "GUIDE-02",
            category = EducationCategory.POLICE_VNEID,
            title = "Cập nhật VNeID giả qua đường link",
            warningSign = "Nhắn SMS/Zalo gửi link lạ hoặc tệp cài đặt ngoài Google Play.",
            tips = listOf(
                "Không bấm đường link lạ có đuôi .top, .xyz, .click thay cho .gov.vn.",
                "Không tải tệp .apk gửi qua Zalo hay tin nhắn.",
                "Muốn làm định danh mức 2, hãy mang CCCD ra Công an phường."
            ),
            rememberRule = "Chỉ cài ứng dụng VNeID thật từ cửa hàng Google Play."
        ),
        SafetyTipCard(
            id = "GUIDE-03",
            category = EducationCategory.UTILITY_TAX,
            title = "Dọa cắt điện, cắt nước trong ngày",
            warningSign = "Số điện thoại cá nhân nhắn dọa cắt điện, rủ kết bạn Zalo đóng tiền.",
            tips = listOf(
                "Điện lực không dùng số cá nhân để đòi tiền qua Zalo.",
                "Tự mở ứng dụng ngân hàng để kiểm tra hóa đơn điện, nước thật.",
                "Gọi tổng đài Điện lực chính thức (19001909 / 19006769 / 1900545454)."
            ),
            rememberRule = "Thấy dọa cắt điện gấp trong vài giờ thì bình tĩnh hỏi người thân."
        ),
        SafetyTipCard(
            id = "GUIDE-04",
            category = EducationCategory.UTILITY_TAX,
            title = "Hoàn thuế, gia hạn BHYT giả",
            warningSign = "Hứa hoàn thuế số tiền lớn hoặc dọa mất quyền lợi BHYT.",
            tips = listOf(
                "Không tải tệp cài đặt lạ để làm thủ tục hoàn thuế hay bảo hiểm.",
                "Cơ quan Thuế và Bảo hiểm không gửi đường link bắt quét khuôn mặt.",
                "Kiểm tra trực tiếp trên ứng dụng eTax Mobile, VssID hoặc tại cơ quan."
            ),
            rememberRule = "Bất kỳ tin nhắn nào kèm tệp cài đặt ngoài cửa hàng đều bỏ qua."
        ),
        SafetyTipCard(
            id = "GUIDE-05",
            category = EducationCategory.BANKING_OTP,
            title = "Tin nhắn báo khóa tài khoản, đòi mã OTP",
            warningSign = "Báo thẻ sắp bị khóa và ép bấm link nhập mật khẩu hoặc mã số xác nhận.",
            tips = listOf(
                "Không bao giờ đọc mã OTP, mật khẩu hay số sau thẻ cho người khác.",
                "Không bấm vào đường link trong tin nhắn báo lỗi tài khoản.",
                "Tự mở ứng dụng ngân hàng hoặc gọi số tổng đài in sau thẻ."
            ),
            rememberRule = "Mã OTP chỉ dành cho chính bạn khi đang tự giao dịch."
        ),
        SafetyTipCard(
            id = "GUIDE-06",
            category = EducationCategory.BANKING_OTP,
            title = "Dụ chia sẻ màn hình, bật quyền điều khiển",
            warningSign = "Nhân viên tự xưng gọi video bảo bật quyền trợ năng để hỗ trợ.",
            tips = listOf(
                "Tắt ngay cuộc gọi nếu có người lạ bảo chia sẻ màn hình điện thoại.",
                "Không tự ý bật quyền trợ năng theo hướng dẫn của người gọi đến.",
                "Việc cập nhật khuôn mặt chỉ làm trong ứng dụng ngân hàng hoặc tại quầy."
            ),
            rememberRule = "Không cho bất kỳ ai nhìn thấy hoặc điều khiển màn hình của bạn."
        ),
        SafetyTipCard(
            id = "GUIDE-07",
            category = EducationCategory.SHIPPER,
            title = "Giả danh người giao hàng thu phí",
            warningSign = "Báo đơn giao lỗi, đòi chuyển trước phí nhỏ hoặc gửi link rút gọn.",
            tips = listOf(
                "Không chuyển khoản trước khi chưa tận mắt thấy gói hàng.",
                "Không bấm link rút gọn để hủy gói giao hàng hay xác nhận địa chỉ.",
                "Mở ứng dụng mua sắm để kiểm tra đơn hoặc hỏi lại người thân đặt hàng."
            ),
            rememberRule = "Chỉ trả tiền khi nhận đúng hàng bạn hoặc gia đình đã đặt."
        ),
        SafetyTipCard(
            id = "GUIDE-08",
            category = EducationCategory.PRIZE_JOB,
            title = "Trúng thưởng lớn & việc nhẹ lương cao",
            warningSign = "Tặng quà miễn phí, rủ sang Telegram làm nhiệm vụ nhận hoa hồng.",
            tips = listOf(
                "Không có phần quà lớn hay việc dễ dàng nào kiếm tiền nhanh miễn phí.",
                "Cảnh giác với lời mời chuyển sang Telegram để chốt đơn nạp tiền.",
                "Không chuyển tiền đặt cọc hay tiền thuế để nhận phần thưởng."
            ),
            rememberRule = "Bắt nạp tiền trước mới rút được thưởng chắc chắn là lừa."
        ),
        SafetyTipCard(
            id = "GUIDE-09",
            category = EducationCategory.FAMILY,
            title = "Giả người thân đổi số vay tiền gấp",
            warningSign = "Xưng con cháu mới mất máy, đòi chuyển tiền viện phí gấp, đừng gọi lại.",
            tips = listOf(
                "Giữ bình tĩnh và gọi ngay vào SỐ ĐIỆN THOẠI CŨ của con cháu.",
                "Không chuyển tiền vào tài khoản mang tên người lạ hoặc bạn bè.",
                "Hỏi lại người nhà khác cùng xác nhận trước khi ra ngân hàng."
            ),
            rememberRule = "Chưa nghe rõ giọng quen qua số cũ thì tuyệt đối chưa chuyển tiền."
        )
    )

    fun getAllGuides(): List<SafetyTipCard> = guides

    fun getByCategory(category: EducationCategory?): List<SafetyTipCard> =
        if (category == null) guides else guides.filter { it.category == category }

    fun buildGuideSpeech(card: SafetyTipCard): String {
        val tipsText = card.tips.joinToString(separator = " ")
        return "${card.title}. Dấu hiệu cần tránh: ${card.warningSign} " +
            "3 mẹo nhớ nhanh: $tipsText Câu dễ nhớ: ${card.rememberRule}"
    }
}
