package vn.antiscam.core.security.analyzer

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.ScanTextRequest

class VnScenarioMatcherTest {

    private val urlAnalyzer = UrlAnalyzer()
    private val psyAnalyzer = TextPsychologyAnalyzer()
    private val scnMatcher = VnScenarioMatcher()

    @Test
    fun `matches police and VNeID impersonation scenarios`() {
        val text = "Cong an yeu cau cap nhat VNeID dinh danh muc 2 tai https://vneid-gov.vn " +
            "trong 2 gio de khong bi khoi to."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val psy = psyAnalyzer.analyze(text, urlResult)
        val scn = scnMatcher.analyze(text, urlResult, psy)
        val ids = scn.map { it.id }.toSet()

        assertTrue(ids.contains("SCN-01"))
        assertTrue(ids.contains("SCN-02"))
    }

    @Test
    fun `does not flag benign in-person VNeID notice or EVN monthly bill`() {
        val vneidText = "Cong an phuong thong bao nguoi dan den tru so UBND phuong " +
            "mang theo CCCD de lam dinh danh VNeID muc 2 truc tiep."
        val vneidUrl = urlAnalyzer.analyze(ScanTextRequest(vneidText))
        val vneidPsy = psyAnalyzer.analyze(vneidText, vneidUrl)
        assertTrue(scnMatcher.analyze(vneidText, vneidUrl, vneidPsy).isEmpty())

        val evnText = "EVN HCMC thong bao hoa don tien dien ky 11/2026 la 645.000d. " +
            "Xem chi tiet tai https://evnhcmc.vn."
        val evnUrl = urlAnalyzer.analyze(ScanTextRequest(evnText))
        val evnPsy = psyAnalyzer.analyze(evnText, evnUrl)
        assertTrue(scnMatcher.analyze(evnText, evnUrl, evnPsy).isEmpty())
    }

    @Test
    fun `suppresses scenario hits for official news article URLs`() {
        val newsText = "Canh bao thu doan gia danh Cong an goi dien lua cai VNeID gia " +
            "https://vnexpress.net/canh-bao-lua-dao-12345.html"
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(newsText))
        val psy = psyAnalyzer.analyze(newsText, urlResult)
        val scn = scnMatcher.analyze(newsText, urlResult, psy)

        assertTrue(scn.isEmpty())
    }
}
