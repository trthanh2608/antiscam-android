package vn.antiscam.core.security.analyzer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.ScanTextRequest

class TextPsychologyAnalyzerTest {

    private val urlAnalyzer = UrlAnalyzer()
    private val psyAnalyzer = TextPsychologyAnalyzer()

    @Test
    fun `detects manipulation triangle of legal threat, urgency, and remote apk control`() {
        val text = "Can bo dieu tra yeu cau cong dan giu bi mat, " +
            "trong vong 2 gio phai tai file apk bat quyen tro nang neu khong se khoi to."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val signals = psyAnalyzer.analyze(text, urlResult)
        val ids = signals.map { it.id }.toSet()

        assertTrue(ids.contains("PSY-01"))
        assertTrue(ids.contains("PSY-02"))
        assertTrue(ids.contains("PSY-04"))
        assertTrue(ids.contains("PSY-07"))
        assertTrue(ids.contains("PSY-09"))
        assertTrue(ids.contains("PSY-10"))
    }

    @Test
    fun `does not flag legitimate bank OTP disclaimer message`() {
        val text = "Ma OTP xac thuc giao dich cua quy khach la 482910, " +
            "co hieu luc trong 2 phut. Tuyet doi KHONG chia se ma OTP cho bat ky ai."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val signals = psyAnalyzer.analyze(text, urlResult)
        val ids = signals.map { it.id }.toSet()

        assertFalse(ids.contains("PSY-01"))
        assertFalse(ids.contains("PSY-05"))
    }

    @Test
    fun `detects OTP and biometric solicitation with suspicious URL`() {
        val text = "Tai khoan bi khoa, truy cap https://vcb-check.xyz " +
            "de xac thuc khuon mat va nhap ma OTP ngay lap tuc."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val signals = psyAnalyzer.analyze(text, urlResult)
        val ids = signals.map { it.id }.toSet()

        assertTrue(ids.contains("PSY-01"))
        assertTrue(ids.contains("PSY-03"))
        assertTrue(ids.contains("PSY-05"))
        assertTrue(ids.contains("PSY-06"))
        assertTrue(ids.contains("PSY-10"))
    }
}
