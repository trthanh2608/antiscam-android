package vn.antiscam.core.security.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal

class RiskScoreAggregatorTest {

    private val aggregator = RiskScoreAggregator()

    @Test
    fun `empty signals return SAFE report with score 0`() {
        val report = aggregator.aggregate(emptyList())

        assertEquals(0, report.score)
        assertEquals(RiskLevel.SAFE, report.level)
        assertTrue(report.triggeredSignalIds.isEmpty())
    }

    @Test
    fun `group cap prevents single URL category from exceeding 60 points`() {
        val signals = listOf(
            TriggeredSignal("URL-01", SignalCategory.URL, 35, "Link giả mạo"),
            TriggeredSignal("URL-02", SignalCategory.URL, 40, "Giả mạo .gov.vn"),
            TriggeredSignal("URL-03", SignalCategory.URL, 30, "Ký tự đánh lừa")
        )

        val report = aggregator.aggregate(signals)

        assertEquals(60, report.score)
        assertEquals(RiskLevel.HIGH, report.level)
    }

    @Test
    fun `cross-layer text synergy adds 15 bonus and reaches CRITICAL`() {
        val signals = listOf(
            TriggeredSignal("URL-02", SignalCategory.URL, 40, "Link giả mạo tên miền nhà nước"),
            TriggeredSignal("PSY-02", SignalCategory.PSYCHOLOGY, 25, "Lời lẽ đe dọa pháp lý"),
            TriggeredSignal("SCN-02", SignalCategory.SCENARIO, 25, "Kịch bản giả danh VNeID")
        )

        val report = aggregator.aggregate(signals)

        // 40 + 25 + 25 + 15 synergy = 105 -> clamped to 100
        assertEquals(100, report.score)
        assertEquals(RiskLevel.CRITICAL, report.level)
        assertEquals(3, report.reasons.size)
    }

    @Test
    fun `certificate mismatch hard override enforces score at least 90`() {
        val signals = listOf(
            TriggeredSignal(
                "IMP-02",
                SignalCategory.IMPERSONATION,
                60,
                "Sai chữ ký ứng dụng chính chủ"
            )
        )

        val report = aggregator.aggregate(signals)

        assertEquals(90, report.score)
        assertEquals(RiskLevel.CRITICAL, report.level)
    }

    @Test
    fun `whitelisted item overrides benign signals to SAFE unless IMP-02 is present`() {
        val benignUrlSignal = listOf(
            TriggeredSignal("URL-07", SignalCategory.URL, 15, "Link rút gọn")
        )
        val safeReport = aggregator.aggregate(benignUrlSignal, isFullyWhitelisted = true)
        assertEquals(0, safeReport.score)
        assertEquals(RiskLevel.SAFE, safeReport.level)

        val certMismatchSignal = listOf(
            TriggeredSignal("IMP-02", SignalCategory.IMPERSONATION, 60, "Sai chữ ký")
        )
        val criticalReport = aggregator.aggregate(certMismatchSignal, isFullyWhitelisted = true)
        assertEquals(90, criticalReport.score)
        assertEquals(RiskLevel.CRITICAL, criticalReport.level)
    }

    @Test
    fun `maps score in CAUTION band correctly`() {
        val signals = listOf(
            TriggeredSignal("URL-06", SignalCategory.URL, 18, "Ten mien la"),
            TriggeredSignal("PSY-01", SignalCategory.PSYCHOLOGY, 15, "Thuc ep gap")
        )
        val report = aggregator.aggregate(signals)
        assertEquals(33, report.score)
        assertEquals(RiskLevel.CAUTION, report.level)
    }

    @Test
    fun `URL-12 blacklist signal enforces score at least 75`() {
        val signals = listOf(
            TriggeredSignal("URL-12", SignalCategory.URL, 60, "Nam trong danh sach chan")
        )
        val report = aggregator.aggregate(signals)
        assertEquals(75, report.score)
        assertEquals(RiskLevel.CRITICAL, report.level)
    }

    @Test
    fun `APK-08 lethal combo enforces score at least 85 and CRITICAL level`() {
        val signals = listOf(
            TriggeredSignal("APK-08", SignalCategory.APK, 45, "To hop quyen nguy hiem")
        )
        val report = aggregator.aggregate(signals)
        assertEquals(85, report.score)
        assertEquals(RiskLevel.CRITICAL, report.level)
    }

    @Test
    fun `APK and Impersonation synergy adds 15 bonus points`() {
        val signals = listOf(
            TriggeredSignal("APK-01", SignalCategory.APK, 25, "Cai ngoai Play Store"),
            TriggeredSignal("IMP-04", SignalCategory.IMPERSONATION, 25, "Ten co quan nha nuoc")
        )
        val report = aggregator.aggregate(signals)
        assertEquals(65, report.score)
        assertEquals(RiskLevel.HIGH, report.level)
    }
}
