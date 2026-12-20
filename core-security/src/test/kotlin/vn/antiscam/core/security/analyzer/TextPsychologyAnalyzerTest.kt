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

    @Test
    fun `distinguishes cutoff threat PSY-03 from paid invoice notice`() {
        val threatText = "EVN thong bao cat dien trong hom nay neu khong thanh toan."
        val threatUrl = urlAnalyzer.analyze(ScanTextRequest(threatText))
        assertTrue(psyAnalyzer.analyze(threatText, threatUrl).any { it.id == "PSY-03" })

        val paidText = "Quy khach da thanh toan hoa don tien dien, cam on khong bi cat dien."
        val paidUrl = urlAnalyzer.analyze(ScanTextRequest(paidText))
        assertFalse(psyAnalyzer.analyze(paidText, paidUrl).any { it.id == "PSY-03" })
    }

    @Test
    fun `detects secrecy demand PSY-04`() {
        val text = "Day la chuyen an mat, dung noi cho ai va khong bao gia dinh."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        assertTrue(psyAnalyzer.analyze(text, urlResult).any { it.id == "PSY-04" })
    }

    @Test
    fun `detects reward and FOMO lure PSY-08`() {
        val text = "Chuc mung ban da trung thuong qua tri an mien phi, chot don nhan hoa hong."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        assertTrue(psyAnalyzer.analyze(text, urlResult).any { it.id == "PSY-08" })
    }

    @Test
    fun `gates biometric solicitation PSY-06 by URL or action cue`() {
        val benign = "Tu ngay 1/7 ngan hang ap dung xac thuc sinh trac hoc tai quay."
        val benignUrl = urlAnalyzer.analyze(ScanTextRequest(benign))
        assertFalse(psyAnalyzer.analyze(benign, benignUrl).any { it.id == "PSY-06" })

        val scam = "Vao link nay de quet khuon mat cap nhat tai khoan."
        val scamUrl = urlAnalyzer.analyze(ScanTextRequest(scam))
        assertTrue(psyAnalyzer.analyze(scam, scamUrl).any { it.id == "PSY-06" })
    }

    @Test
    fun `returns empty list for blank or whitespace input`() {
        val urlResult = urlAnalyzer.analyze(ScanTextRequest("   "))
        assertTrue(psyAnalyzer.analyze("   \n\t  ", urlResult).isEmpty())
    }

    @Test
    fun `suppresses legal threat and authority tone for official news articles`() {
        val newsText = "Canh bao lua dao: can bo dieu tra gia de doa khoi to va bat giu " +
            "https://vnexpress.net/canh-bao-moi-999.html"
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(newsText))
        val ids = psyAnalyzer.analyze(newsText, urlResult).map { it.id }.toSet()

        assertFalse(ids.contains("PSY-02"))
        assertFalse(ids.contains("PSY-09"))
    }
}
