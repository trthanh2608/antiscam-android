package vn.antiscam.core.security.engine

import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.TriggeredSignal

/**
 * Tailors plain-Vietnamese RiskReport messages answering all 4 core questions
 * without IT jargon based on the triggered signal IDs and risk level.
 */
class ExplainabilityFormatter {

    fun format(baseReport: RiskReport, signals: List<TriggeredSignal>): RiskReport {
        if (baseReport.level == RiskLevel.SAFE) {
            return baseReport
        }

        val ids = signals.map { it.id }.toSet()
        val impact = buildPotentialImpact(baseReport.level, ids)
        val actions = buildRecommendedActions(baseReport.level, ids)
        val support = buildSupportGuidance(ids)

        return baseReport.copy(
            potentialImpact = impact,
            recommendedActions = actions,
            supportGuidance = support
        )
    }

    private fun buildPotentialImpact(level: RiskLevel, ids: Set<String>): String = when {
        ids.contains("URL-04") || ids.contains("PSY-07") ->
            "Nếu bấm tải và cài file lạ này, kẻ gian có thể đọc trộm tin nhắn OTP " +
                "và tự động chuyển tiền trong tài khoản ngân hàng."
        ids.contains("SCN-01") || ids.contains("SCN-02") ->
            "Kẻ gian lợi dụng tâm lý sợ hãi để dụ bạn cài ứng dụng giả VNeID hoặc " +
                "chuyển tiền vào tài khoản của chúng."
        ids.contains("SCN-08") ->
            "Kẻ gian có thể đang mạo danh người thân để lừa bạn chuyển tiền gấp " +
                "vào tài khoản lạ."
        ids.contains("SCN-05") || ids.contains("PSY-05") || ids.contains("PSY-06") ->
            "Nếu nhập mật khẩu, mã OTP hoặc quét khuôn mặt vào trang web lạ, " +
                "kẻ gian sẽ chiếm đoạt tiền trong tài khoản ngân hàng."
        level == RiskLevel.CRITICAL ->
            "Nguy cơ rất cao bị mất tiền ngân hàng, lộ mật khẩu hoặc mất quyền kiểm soát máy."
        level == RiskLevel.HIGH ->
            "Nguy cơ cao bị lừa đảo tài chính hoặc đánh cắp thông tin cá nhân."
        else ->
            "Tin nhắn có một số dấu hiệu bất thường, cần kiểm chứng lại trước khi làm theo."
    }

    private fun buildRecommendedActions(level: RiskLevel, ids: Set<String>): List<String> {
        val actions = mutableListOf<String>()
        if (ids.contains("URL-04") || ids.contains("PSY-07")) {
            actions.add(
                "Dừng ngay thao tác, KHÔNG tải file và KHÔNG cài ứng dụng ngoài Google Play."
            )
        } else {
            actions.add("KHÔNG bấm vào đường link lạ, KHÔNG chuyển tiền và KHÔNG đọc mã OTP.")
        }

        when {
            ids.contains("SCN-01") || ids.contains("SCN-02") ->
                actions.add(
                    "Công an và dịch vụ công không yêu cầu cài VNeID qua link Zalo/SMS."
                )
            ids.contains("SCN-03") ->
                actions.add(
                    "Kiểm tra hóa đơn điện/nước trên app ngân hàng hoặc gọi tổng đài chính thức."
                )
            ids.contains("SCN-08") ->
                actions.add(
                    "Bình tĩnh gọi thẳng vào số điện thoại cũ của người thân để kiểm chứng."
                )
            level == RiskLevel.CRITICAL || level == RiskLevel.HIGH ->
                actions.add("Chặn người gửi hoặc xóa tin nhắn này ngay để tránh bấm nhầm.")
            else ->
                actions.add("Hỏi lại người thân hoặc gọi tổng đài chính thức để kiểm tra lại.")
        }

        return actions
    }

    private fun buildSupportGuidance(ids: Set<String>): String = when {
        ids.contains("SCN-08") ->
            "Hãy gọi vào số điện thoại cũ của người thân hoặc gọi cho con cháu kiểm tra giúp."
        ids.contains("SCN-03") ->
            "Gọi người thân hoặc tổng đài Điện lực (19001909 / 19006769 / 1900545454)."
        else ->
            "Bấm nút Gọi người thân để hỏi lại con cháu trước khi thực hiện bất kỳ thao tác nào."
    }
}
