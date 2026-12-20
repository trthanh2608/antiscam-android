package vn.antiscam.android.education

/**
 * High-level topic groups for the offline Vietnamese scam education module (Module 5).
 */
enum class EducationCategory(val labelVi: String) {
    POLICE_VNEID("Công an & VNeID"),
    UTILITY_TAX("Điện lực, Thuế & BHYT"),
    BANKING_OTP("Ngân hàng & Mã OTP"),
    SHIPPER("Shipper & Giao hàng"),
    PRIZE_JOB("Trúng thưởng & Việc nhẹ"),
    FAMILY("Giả danh người thân")
}

/**
 * One interactive SMS/Zalo simulation scenario for the offline recognition quiz.
 */
data class ScamQuizScenario(
    val id: String,
    val category: EducationCategory,
    val channel: String,
    val senderName: String,
    val timestamp: String,
    val messageText: String,
    val isScam: Boolean,
    val suspiciousHighlights: List<String>,
    val explanationTitle: String,
    val clueBullets: List<String>,
    val safeAction: String
)
