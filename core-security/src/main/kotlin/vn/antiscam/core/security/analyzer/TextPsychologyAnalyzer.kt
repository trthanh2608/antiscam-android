package vn.antiscam.core.security.analyzer

import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal
import vn.antiscam.core.security.model.UrlAnalysisResult
import vn.antiscam.core.security.util.TextNormalizer

/**
 * Detects psychological manipulation cues in Vietnamese text (PSY-01..PSY-10)
 * with false-positive guards for legitimate bank OTP disclaimers and news articles.
 */
class TextPsychologyAnalyzer {

    fun analyze(rawText: String, urlResult: UrlAnalysisResult): List<TriggeredSignal> {
        val text = TextNormalizer.foldVietnamese(rawText)
        if (text.isBlank()) return emptyList()

        val signals = mutableListOf<TriggeredSignal>()
        val hasSuspiciousUrl = urlResult.hasSuspiciousUrl
        val isNewsArticle = urlResult.hasWhitelistedNewsUrl && !hasSuspiciousUrl

        if (isUrgencyTriggered(text, hasSuspiciousUrl)) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-01",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 15,
                    reasonVi = "Nội dung tạo áp lực thời gian gấp gáp, ép phải làm ngay."
                )
            )
        }

        if (!isNewsArticle && LEGAL_THREAT_KEYWORDS.any { text.contains(it) }) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-02",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 25,
                    reasonVi = "Dùng lời lẽ đe dọa liên quan pháp luật, khởi tố hoặc bắt giữ."
                )
            )
        }

        if (isCutoffOrLockThreat(text, hasSuspiciousUrl)) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-03",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 20,
                    reasonVi = "Dọa cắt điện/nước, khóa SIM hoặc khóa tài khoản nếu không làm theo."
                )
            )
        }

        if (SECRECY_KEYWORDS.any { text.contains(it) }) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-04",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 25,
                    reasonVi = "Yêu cầu giữ bí mật tuyệt đối, không được hỏi ý kiến người thân."
                )
            )
        }

        if (isOtpOrCredentialSolicitation(text, hasSuspiciousUrl)) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-05",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 25,
                    reasonVi = "Yêu cầu cung cấp mã OTP, mật khẩu, mã PIN hoặc số thẻ bí mật."
                )
            )
        }

        if (isBiometricSolicitation(text, hasSuspiciousUrl)) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-06",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 25,
                    reasonVi = "Dụ xác thực khuôn mặt hoặc sinh trắc học qua đường link bên ngoài."
                )
            )
        }

        if (REMOTE_CONTROL_KEYWORDS.any { text.contains(it) }) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-07",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 30,
                    reasonVi = "Yêu cầu chia sẻ màn hình, bật quyền điều khiển hoặc cài file .apk."
                )
            )
        }

        if (REWARD_FOMO_KEYWORDS.any { text.contains(it) }) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-08",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 20,
                    reasonVi = "Hứa hẹn trúng thưởng, hoàn tiền hoặc việc nhẹ lương cao."
                )
            )
        }

        if (!isNewsArticle && AUTHORITY_TONE_KEYWORDS.any { text.contains(it) }) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-09",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 15,
                    reasonVi = "Giả giọng điệu mệnh lệnh cơ quan công quyền ép buộc người nhận."
                )
            )
        }

        val hitIds = signals.map { it.id }.toSet()
        val hasThreatOrLure = hitIds.contains("PSY-02") ||
            hitIds.contains("PSY-03") ||
            hitIds.contains("PSY-08")
        val hasUrgency = hitIds.contains("PSY-01")
        val hasAction = hitIds.contains("PSY-05") ||
            hitIds.contains("PSY-06") ||
            hitIds.contains("PSY-07") ||
            hasSuspiciousUrl

        if (hasThreatOrLure && hasUrgency && hasAction) {
            signals.add(
                TriggeredSignal(
                    id = "PSY-10",
                    category = SignalCategory.PSYCHOLOGY,
                    weight = 15,
                    reasonVi = "Hội tụ đủ 3 yếu tố thao túng: dọa dẫm, thúc ép gấp và đòi thao tác."
                )
            )
        }

        return signals
    }

    private fun isUrgencyTriggered(text: String, hasSuspiciousUrl: Boolean): Boolean {
        val isRealOtpValidityOnly = REAL_OTP_VALIDITY_REGEX.containsMatchIn(text) &&
            !hasSuspiciousUrl &&
            ANTI_SCAM_DISCLAIMER_KEYWORDS.any { text.contains(it) }
        if (isRealOtpValidityOnly) return false

        return URGENCY_REGEX.containsMatchIn(text) || URGENCY_KEYWORDS.any { text.contains(it) }
    }

    private fun isCutoffOrLockThreat(text: String, hasSuspiciousUrl: Boolean): Boolean {
        val hasKeyword = CUTOFF_THREAT_KEYWORDS.any { text.contains(it) }
        if (!hasKeyword) return false
        val isPlainServiceNotice = text.contains("da thanh toan") ||
            (text.contains("ky hoa don") && !hasSuspiciousUrl && !text.contains("cat dien"))
        return !isPlainServiceNotice
    }

    private fun isOtpOrCredentialSolicitation(text: String, hasSuspiciousUrl: Boolean): Boolean {
        val hasDisclaimer = ANTI_SCAM_DISCLAIMER_KEYWORDS.any { text.contains(it) }
        if (hasDisclaimer && !hasSuspiciousUrl) return false

        val hasVerb = SOLICIT_ACTION_KEYWORDS.any { text.contains(it) }
        val hasSecret = SECRET_DATA_KEYWORDS.any { text.contains(it) }
        return hasVerb && hasSecret
    }

    private fun isBiometricSolicitation(text: String, hasSuspiciousUrl: Boolean): Boolean {
        val mentionsBiometric = BIOMETRIC_KEYWORDS.any { text.contains(it) }
        if (!mentionsBiometric) return false
        return hasSuspiciousUrl ||
            text.contains("vao link") ||
            text.contains("truy cap") ||
            text.contains("tai file") ||
            text.contains("cap nhat ngay")
    }

    private companion object {
        val URGENCY_REGEX = Regex(
            """(trong vong|trong|truoc|sau)\s+\d+\s*(gio|tieng|phut|h\b)"""
        )
        val REAL_OTP_VALIDITY_REGEX = Regex(
            """(co hieu luc|het han)\s+(trong|sau)\s+\d+\s*phut"""
        )

        val URGENCY_KEYWORDS = listOf(
            "ngay lap tuc",
            "ngay hom nay",
            "trong hom nay",
            "han chot hom nay",
            "khan cap",
            "lap tuc",
            "qua han hom nay",
            "chuyen gap",
            "chuyen khoan gap",
            "gap lam",
            "ngay bay gio"
        )

        val LEGAL_THREAT_KEYWORDS = listOf(
            "khoi to",
            "lenh bat",
            "tam giam",
            "phong toa tai san",
            "duong day rua tien",
            "rua tien",
            "ma tuy",
            "giay trieu tap",
            "truy to",
            "dinh chi cong tac",
            "bat giu"
        )

        val CUTOFF_THREAT_KEYWORDS = listOf(
            "cat dien",
            "ngung cap dien",
            "ngung cung cap nuoc",
            "cat nuoc",
            "khoa tai khoan",
            "tai khoan bi khoa",
            "tai khoan sap bi khoa",
            "sap bi khoa",
            "dong bang tai khoan",
            "tai khoan bi dong bang",
            "tai khoan bi phong toa",
            "thu hoi sim",
            "khoa sim",
            "khoa the vinh vien"
        )

        val SECRECY_KEYWORDS = listOf(
            "giu bi mat",
            "khong duoc noi cho ai",
            "dung noi cho ai",
            "dung bao ai",
            "khong noi cho nguoi than",
            "khong bao gia dinh",
            "vao phong kin",
            "chuyen an mat",
            "tuyet doi bi mat",
            "khong tiet lo cho bat ky ai"
        )

        val ANTI_SCAM_DISCLAIMER_KEYWORDS = listOf(
            "khong chia se",
            "khong cung cap",
            "tuyet doi khong",
            "khong doc ma",
            "khong gui ma"
        )

        val SOLICIT_ACTION_KEYWORDS = listOf(
            "gui ma",
            "nhap ma",
            "doc ma",
            "cung cap",
            "xac nhan ma",
            "gui otp",
            "nhap otp",
            "nhap mat khau",
            "nhap ma pin",
            "dien thong tin the",
            "so cvv"
        )

        val SECRET_DATA_KEYWORDS = listOf(
            "otp",
            "ma xac nhan",
            "ma xac thuc",
            "mat khau",
            "ma pin",
            "cvv"
        )

        val BIOMETRIC_KEYWORDS = listOf(
            "sinh trac hoc",
            "quet khuon mat",
            "xac thuc khuon mat",
            "quay video khuon mat"
        )

        val REMOTE_CONTROL_KEYWORDS = listOf(
            "chia se man hinh",
            "bat quyen tro nang",
            "quyen tro nang",
            "cai dat khong ro nguon goc",
            "nguon khong xac dinh",
            "tai file apk",
            "cai file apk",
            "cai ung dung apk",
            "dieu khien tu xa"
        )

        val REWARD_FOMO_KEYWORDS = listOf(
            "trung thuong",
            "viec nhe luong cao",
            "hoan tien 100%",
            "lai suat 0%",
            "giai ngan ngay",
            "chot don nhan hoa hong",
            "nhan hoa hong",
            "qua tri an mien phi",
            "tang qua mien phi"
        )

        val AUTHORITY_TONE_KEYWORDS = listOf(
            "yeu cau cong dan",
            "can bo dieu tra",
            "chung minh vo toi",
            "chuyen khoan xac minh",
            "chap hanh nghiem",
            "co quan chuc nang yeu cau"
        )
    }
}
