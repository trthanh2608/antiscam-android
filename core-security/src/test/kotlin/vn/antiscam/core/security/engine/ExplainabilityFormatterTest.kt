package vn.antiscam.core.security.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal

class ExplainabilityFormatterTest {

    private val formatter = ExplainabilityFormatter()

    private fun baseReport(level: RiskLevel, score: Int) = RiskReport(
        score = score,
        level = level,
        reasons = listOf("Ly do mac dinh"),
        potentialImpact = "Tac dong mac dinh",
        recommendedActions = listOf("Hanh dong mac dinh"),
        supportGuidance = "Ho tro mac dinh",
        triggeredSignalIds = emptyList()
    )

    @Test
    fun `SAFE report is returned unchanged`() {
        val safe = baseReport(RiskLevel.SAFE, 0)
        val result = formatter.format(safe, emptyList())
        assertSame(safe, result)
    }

    @Test
    fun `URL-04 and PSY-07 tailor APK download warning and actions`() {
        val signals = listOf(
            TriggeredSignal("URL-04", SignalCategory.URL, 45, "Tai apk")
        )
        val result = formatter.format(baseReport(RiskLevel.HIGH, 65), signals)
        assertTrue(result.potentialImpact.contains("cài file lạ"))
        assertTrue(result.recommendedActions.first().contains("KHÔNG tải file"))
    }

    @Test
    fun `SCN-01 and SCN-02 tailor police and VNeID guidance`() {
        val signals = listOf(
            TriggeredSignal("SCN-01", SignalCategory.SCENARIO, 25, "Gia danh Cong an")
        )
        val result = formatter.format(baseReport(RiskLevel.CRITICAL, 85), signals)
        assertTrue(result.potentialImpact.contains("VNeID"))
        assertTrue(result.recommendedActions.any { it.contains("Công an") })
    }

    @Test
    fun `SCN-03 includes EVN official hotline numbers`() {
        val signals = listOf(
            TriggeredSignal("SCN-03", SignalCategory.SCENARIO, 22, "Gia danh EVN")
        )
        val result = formatter.format(baseReport(RiskLevel.HIGH, 62), signals)
        assertTrue(result.recommendedActions.any { it.contains("hóa đơn điện/nước") })
        assertTrue(result.supportGuidance.contains("19001909"))
    }

    @Test
    fun `SCN-08 warns to call relative on old phone number`() {
        val signals = listOf(
            TriggeredSignal("SCN-08", SignalCategory.SCENARIO, 22, "Gia danh nguoi than")
        )
        val result = formatter.format(baseReport(RiskLevel.HIGH, 60), signals)
        assertTrue(result.potentialImpact.contains("mạo danh người thân"))
        assertTrue(result.recommendedActions.any { it.contains("số điện thoại cũ") })
        assertTrue(result.supportGuidance.contains("số điện thoại cũ"))
    }

    @Test
    fun `SCN-05 and PSY-05 explain OTP and biometric theft risk`() {
        val signals = listOf(
            TriggeredSignal("PSY-05", SignalCategory.PSYCHOLOGY, 25, "Xin OTP")
        )
        val result = formatter.format(baseReport(RiskLevel.HIGH, 60), signals)
        assertTrue(result.potentialImpact.contains("mã OTP"))
        assertTrue(result.potentialImpact.contains("khuôn mặt"))
    }

    @Test
    fun `generic CAUTION, HIGH, and CRITICAL levels produce level-specific text`() {
        val cautionSignal = listOf(
            TriggeredSignal("URL-07", SignalCategory.URL, 15, "Link rut gon")
        )
        val caution = formatter.format(baseReport(RiskLevel.CAUTION, 35), cautionSignal)
        assertTrue(caution.potentialImpact.contains("dấu hiệu bất thường"))
        assertTrue(caution.recommendedActions.any { it.contains("Hỏi lại người thân") })

        val high = formatter.format(baseReport(RiskLevel.HIGH, 60), cautionSignal)
        assertTrue(high.potentialImpact.contains("Nguy cơ cao"))
        assertTrue(high.recommendedActions.any { it.contains("Chặn người gửi") })

        val critical = formatter.format(baseReport(RiskLevel.CRITICAL, 90), cautionSignal)
        assertTrue(critical.potentialImpact.contains("Nguy cơ rất cao"))
        assertEquals(2, critical.recommendedActions.size)
    }
}
