package vn.antiscam.core.security.engine

import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal

/**
 * Aggregates triggered detection signals into a clamped 0..100 RiskReport
 * using group caps, cross-layer synergy bonuses, and critical floor overrides
 * as specified in docs/04_DETECTION_SPEC.md.
 */
class RiskScoreAggregator {

    fun aggregate(signals: List<TriggeredSignal>, isFullyWhitelisted: Boolean = false): RiskReport {
        val uniqueSignals = signals.distinctBy { it.id }
        val signalIds = uniqueSignals.map { it.id }

        val hasCertMismatch = signalIds.contains(SIGNAL_CERT_MISMATCH)
        if (isFullyWhitelisted && !hasCertMismatch) {
            return buildSafeReport(emptyList())
        }

        if (uniqueSignals.isEmpty()) {
            return buildSafeReport(emptyList())
        }

        val groupTotals = SignalCategory.entries.associateWith { category ->
            val rawSum = uniqueSignals
                .filter { it.category == category }
                .sumOf { it.weight }
            minOf(rawSum, GROUP_CAPS.getValue(category))
        }

        var score = groupTotals.values.sum()

        val hasTextSynergy = groupTotals.getValue(SignalCategory.URL) > 0 &&
            groupTotals.getValue(SignalCategory.PSYCHOLOGY) > 0 &&
            groupTotals.getValue(SignalCategory.SCENARIO) > 0

        val hasApkSynergy = groupTotals.getValue(SignalCategory.APK) > 0 &&
            groupTotals.getValue(SignalCategory.IMPERSONATION) > 0

        if (hasTextSynergy || hasApkSynergy) {
            score += SYNERGY_BONUS
        }

        score = applyHardOverrides(score, signalIds)
        val finalScore = score.coerceIn(0, 100)
        val level = mapRiskLevel(finalScore)

        return RiskReport(
            score = finalScore,
            level = level,
            triggeredSignalIds = signalIds,
            reasons = uniqueSignals
                .sortedByDescending { it.weight }
                .map { it.reasonVi }
                .distinct()
                .take(3),
            potentialImpact = defaultImpactFor(level),
            recommendedActions = defaultActionsFor(level),
            supportGuidance = DEFAULT_SUPPORT_GUIDANCE
        )
    }

    private fun applyHardOverrides(currentScore: Int, signalIds: List<String>): Int {
        var score = currentScore
        if (signalIds.contains(SIGNAL_CERT_MISMATCH)) {
            score = maxOf(score, FLOOR_CERT_MISMATCH)
        }
        val isSideload = signalIds.contains(SIGNAL_SIDELOAD) ||
            signalIds.contains(SIGNAL_PREINSTALL_APK)
        val hasImpersonation = signalIds.contains(SIGNAL_APP_NAME_IMPERSONATION) ||
            signalIds.contains(SIGNAL_PREINSTALL_IMPERSONATION)
        if (signalIds.contains(SIGNAL_LETHAL_TROJAN_COMBO) || (hasImpersonation && isSideload)) {
            score = maxOf(score, FLOOR_CRITICAL_MALWARE)
        }
        if (signalIds.contains(SIGNAL_USER_BLACKLIST)) {
            score = maxOf(score, FLOOR_BLACKLIST)
        }
        return score
    }

    private fun mapRiskLevel(score: Int): RiskLevel = when {
        score >= 75 -> RiskLevel.CRITICAL
        score >= 50 -> RiskLevel.HIGH
        score >= 25 -> RiskLevel.CAUTION
        else -> RiskLevel.SAFE
    }

    private fun buildSafeReport(signalIds: List<String>): RiskReport = RiskReport(
        score = 0,
        level = RiskLevel.SAFE,
        triggeredSignalIds = signalIds,
        reasons = listOf("Không phát hiện dấu hiệu giả mạo hoặc lừa đảo quen thuộc."),
        potentialImpact = "Chưa ghi nhận nguy cơ rõ ràng từ nội dung này.",
        recommendedActions = listOf(
            "Vẫn luôn kiểm tra kỹ trước khi chuyển tiền hoặc cung cấp mã OTP."
        ),
        supportGuidance = "Nếu vẫn thấy băn khoăn, hãy gọi người thân hỏi lại cho chắc chắn."
    )

    private fun defaultImpactFor(level: RiskLevel): String = when (level) {
        RiskLevel.SAFE -> "Chưa ghi nhận nguy cơ rõ ràng."
        RiskLevel.CAUTION -> "Có dấu hiệu bất thường, cần xác minh lại trước khi làm theo."
        RiskLevel.HIGH ->
            "Nguy cơ cao mất tài khoản, lộ thông tin cá nhân hoặc bị lừa chuyển tiền."
        RiskLevel.CRITICAL ->
            "Nguy cơ rất cao bị chiếm quyền điện thoại, đọc trộm OTP hoặc mất tiền ngân hàng."
    }

    private fun defaultActionsFor(level: RiskLevel): List<String> = when (level) {
        RiskLevel.SAFE -> listOf("Tiếp tục cảnh giác, không chia sẻ mã OTP cho bất kỳ ai.")
        RiskLevel.CAUTION -> listOf(
            "Không vội làm theo hướng dẫn trong tin nhắn.",
            "Kiểm chứng lại qua số tổng đài chính thức hoặc hỏi người thân."
        )
        RiskLevel.HIGH -> listOf(
            "Không bấm vào đường link và không chuyển tiền.",
            "Chặn hoặc xóa tin nhắn nếu không rõ nguồn gốc."
        )
        RiskLevel.CRITICAL -> listOf(
            "Dừng ngay mọi thao tác, KHÔNG bấm link và KHÔNG cài tệp lạ.",
            "Nếu đã lỡ cài ứng dụng lạ, hãy tắt mạng và gỡ bỏ ngay."
        )
    }

    companion object {
        private const val SYNERGY_BONUS = 15
        private const val FLOOR_CERT_MISMATCH = 90
        private const val FLOOR_CRITICAL_MALWARE = 85
        private const val FLOOR_BLACKLIST = 75

        const val SIGNAL_USER_BLACKLIST = "URL-12"
        const val SIGNAL_SIDELOAD = "APK-01"
        const val SIGNAL_PREINSTALL_APK = "APK-02"
        const val SIGNAL_LETHAL_TROJAN_COMBO = "APK-08"
        const val SIGNAL_APP_NAME_IMPERSONATION = "IMP-01"
        const val SIGNAL_CERT_MISMATCH = "IMP-02"
        const val SIGNAL_PREINSTALL_IMPERSONATION = "IMP-05"

        private val GROUP_CAPS = mapOf(
            SignalCategory.URL to 60,
            SignalCategory.PSYCHOLOGY to 45,
            SignalCategory.SCENARIO to 35,
            SignalCategory.APK to 65,
            SignalCategory.IMPERSONATION to 70
        )

        private const val DEFAULT_SUPPORT_GUIDANCE =
            "Bấm nút Gọi người thân để hỏi lại con cháu trước khi thực hiện bất kỳ thao tác nào."
    }
}
