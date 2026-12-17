package vn.antiscam.core.security.analyzer

import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal
import vn.antiscam.core.security.model.UrlAnalysisResult
import vn.antiscam.core.security.util.TextNormalizer

/**
 * Matches the 8 common Vietnamese scam scenarios (SCN-01..SCN-08) while avoiding false
 * positives on routine utility bills, bank OTP alerts, real shipping updates, and news.
 */
class VnScenarioMatcher {

    fun analyze(
        rawText: String,
        urlResult: UrlAnalysisResult,
        psychologySignals: List<TriggeredSignal>
    ): List<TriggeredSignal> {
        val text = TextNormalizer.foldVietnamese(rawText)
        if (text.isBlank()) return emptyList()

        val hasSuspiciousUrl = urlResult.hasSuspiciousUrl
        val isNewsArticle = urlResult.hasWhitelistedNewsUrl && !hasSuspiciousUrl
        if (isNewsArticle) return emptyList()

        val psyIds = psychologySignals.map { it.id }.toSet()
        val hasPressureOrLure = psyIds.isNotEmpty()
        val hasApkCue = urlResult.signals.any { it.id == "URL-04" } ||
            text.contains(".apk") ||
            text.contains("cai dat")

        val signals = mutableListOf<TriggeredSignal>()

        val policeSupportCues = hasSuspiciousUrl || hasApkCue ||
            psyIds.contains("PSY-02") || psyIds.contains("PSY-04") ||
            psyIds.contains("PSY-07") || psyIds.contains("PSY-09")
        if (POLICE_KEYWORDS.any { text.contains(it) } && policeSupportCues) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-01",
                    category = SignalCategory.SCENARIO,
                    weight = 25,
                    reasonVi = "Có dấu hiệu kịch bản giả danh Công an, Viện kiểm sát hoặc Tòa án."
                )
            )
        }

        if (VNEID_KEYWORDS.any { text.contains(it) } &&
            (hasSuspiciousUrl || hasApkCue || hasPressureOrLure) &&
            !isBenignInPersonGovNotice(text, hasSuspiciousUrl)
        ) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-02",
                    category = SignalCategory.SCENARIO,
                    weight = 25,
                    reasonVi = "Có dấu hiệu giả mạo cập nhật VNeID hoặc định danh điện tử mức 2."
                )
            )
        }

        val utilitySupportCues = hasSuspiciousUrl ||
            psyIds.contains("PSY-03") || psyIds.contains("PSY-01") ||
            text.contains("ket ban zalo") || text.contains("chuyen khoan")
        if (UTILITY_KEYWORDS.any { text.contains(it) } && utilitySupportCues) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-03",
                    category = SignalCategory.SCENARIO,
                    weight = 22,
                    reasonVi = "Có dấu hiệu giả danh Điện lực (EVN) hoặc cấp nước dọa cắt dịch vụ."
                )
            )
        }

        if (TAX_INSURANCE_KEYWORDS.any { text.contains(it) } &&
            (hasSuspiciousUrl || hasApkCue || hasPressureOrLure)
        ) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-04",
                    category = SignalCategory.SCENARIO,
                    weight = 22,
                    reasonVi = "Có dấu hiệu giả danh cơ quan Thuế (eTax) hoặc Bảo hiểm (VssID)."
                )
            )
        }

        val bankSupportCues = hasSuspiciousUrl ||
            psyIds.contains("PSY-05") || psyIds.contains("PSY-06") ||
            psyIds.contains("PSY-03") || psyIds.contains("PSY-07")
        if (BANK_KEYWORDS.any { text.contains(it) } && bankSupportCues) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-05",
                    category = SignalCategory.SCENARIO,
                    weight = 22,
                    reasonVi = "Giả danh ngân hàng báo khóa thẻ hoặc nâng cấp bảo mật."
                )
            )
        }

        if (SHIPPER_KEYWORDS.any { text.contains(it) } &&
            (hasSuspiciousUrl || SHIPPER_FEE_TRAP_KEYWORDS.any { text.contains(it) })
        ) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-06",
                    category = SignalCategory.SCENARIO,
                    weight = 20,
                    reasonVi = "Giả danh giao hàng đòi chuyển tiền phí hoặc bấm link lạ."
                )
            )
        }

        val jobPrizeSupportCues = hasSuspiciousUrl || psyIds.contains("PSY-08") ||
            text.contains("telegram") || text.contains("chuyen coc")
        if (ONLINE_JOB_PRIZE_KEYWORDS.any { text.contains(it) } && jobPrizeSupportCues) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-07",
                    category = SignalCategory.SCENARIO,
                    weight = 20,
                    reasonVi = "Dụ làm nhiệm vụ online, việc nhẹ lương cao hoặc trúng thưởng."
                )
            )
        }

        if (isFakeRelativeEmergency(text)) {
            signals.add(
                TriggeredSignal(
                    id = "SCN-08",
                    category = SignalCategory.SCENARIO,
                    weight = 22,
                    reasonVi = "Giả danh người thân đổi số mới hoặc gặp nạn hỏi vay tiền gấp."
                )
            )
        }

        return signals
    }

    private fun isBenignInPersonGovNotice(text: String, hasSuspiciousUrl: Boolean): Boolean {
        if (hasSuspiciousUrl || text.contains(".apk")) return false
        val inPersonCues = listOf(
            "den tru so",
            "ra cong an phuong",
            "ubnd phuong",
            "cong an xa",
            "mang theo cccd",
            "lam truc tiep"
        )
        return inPersonCues.any { text.contains(it) }
    }

    private fun isFakeRelativeEmergency(text: String): Boolean {
        val mentionsFamily = RELATIVE_ROLE_KEYWORDS.any { text.contains(it) }
        val mentionsMoneyUrgency = RELATIVE_MONEY_URGENCY_KEYWORDS.any { text.contains(it) }
        val mentionsCrisisOrNewNumber = RELATIVE_CRISIS_KEYWORDS.any { text.contains(it) }
        return mentionsFamily && mentionsMoneyUrgency && mentionsCrisisOrNewNumber
    }

    private companion object {
        val POLICE_KEYWORDS = listOf(
            "cong an",
            "bo cong an",
            "cuc c02",
            "cuc c05",
            "vien kiem sat",
            "toa an nhan dan",
            "canh sat dieu tra"
        )

        val VNEID_KEYWORDS = listOf(
            "vneid",
            "dinh danh muc 2",
            "dinh danh dien tu",
            "tich hop bhyt"
        )

        val UTILITY_KEYWORDS = listOf(
            "dien luc",
            "evn",
            "hoa don tien dien",
            "tien nuoc"
        )

        val TAX_INSURANCE_KEYWORDS = listOf(
            "tong cuc thue",
            "etax",
            "hoan thue",
            "truy thu thue",
            "vssid",
            "bao hiem xa hoi"
        )

        val BANK_KEYWORDS = listOf(
            "ngan hang",
            "vietcombank",
            "bidv",
            "vietinbank",
            "agribank",
            "techcombank",
            "mbbank",
            "acb",
            "vpbank",
            "sacombank",
            "tai khoan ngan hang"
        )

        val SHIPPER_KEYWORDS = listOf(
            "shipper",
            "buu ta",
            "giao hang",
            "don hang"
        )

        val SHIPPER_FEE_TRAP_KEYWORDS = listOf(
            "chuyen khoan truoc",
            "phi giao lai",
            "dong phi",
            "thanh toan truoc",
            "chuyen truoc",
            "xac nhan dia chi"
        )

        val ONLINE_JOB_PRIZE_KEYWORDS = listOf(
            "lam nhiem vu",
            "chot don",
            "cong tac vien",
            "viec nhe luong cao",
            "trung thuong",
            "nhan qua tri an",
            "quay thuong"
        )

        val RELATIVE_ROLE_KEYWORDS = listOf(
            "me oi",
            "bo oi",
            "ba oi",
            "ong oi",
            "con la",
            "chau la",
            "so moi cua con"
        )

        val RELATIVE_MONEY_URGENCY_KEYWORDS = listOf(
            "chuyen gap",
            "chuyen khoan gap",
            "vay gap",
            "chuyen cho con",
            "chuyen giup",
            "so tai khoan nay"
        )

        val RELATIVE_CRISIS_KEYWORDS = listOf(
            "doi so",
            "so moi",
            "mat may",
            "cap cuu",
            "tai nan",
            "benh vien",
            "dang ket"
        )
    }
}
