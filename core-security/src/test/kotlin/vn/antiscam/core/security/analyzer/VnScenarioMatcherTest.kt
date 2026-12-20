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

    @Test
    fun `matches utility cutoff scenario SCN-03`() {
        val text = "Dien luc EVN thong bao cat dien trong hom nay, ket ban zalo xu ly."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val psy = psyAnalyzer.analyze(text, urlResult)
        val scn = scnMatcher.analyze(text, urlResult, psy)
        assertTrue(scn.any { it.id == "SCN-03" })
    }

    @Test
    fun `matches tax and social insurance impersonation SCN-04`() {
        val text = "Tong cuc thue yeu cau hoan thue qua ung dung eTax " +
            "https://etax-gov.top/update.apk"
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val psy = psyAnalyzer.analyze(text, urlResult)
        val scn = scnMatcher.analyze(text, urlResult, psy)
        assertTrue(scn.any { it.id == "SCN-04" })
    }

    @Test
    fun `matches fake bank alert SCN-05 but ignores benign balance message`() {
        val scam = "Vietcombank thong bao tai khoan bi khoa, nhap ma OTP tai https://vcb-check.xyz"
        val scamUrl = urlAnalyzer.analyze(ScanTextRequest(scam))
        val scamPsy = psyAnalyzer.analyze(scam, scamUrl)
        assertTrue(scnMatcher.analyze(scam, scamUrl, scamPsy).any { it.id == "SCN-05" })

        val benign = "Vietcombank: SD TK 012345 +500,000VND luc 09:00. Cam on quy khach."
        val benignUrl = urlAnalyzer.analyze(ScanTextRequest(benign))
        val benignPsy = psyAnalyzer.analyze(benign, benignUrl)
        assertTrue(scnMatcher.analyze(benign, benignUrl, benignPsy).isEmpty())
    }

    @Test
    fun `matches shipper fee trap SCN-06 but ignores normal delivery alert`() {
        val scam = "Shipper bao don hang loi, vui long chuyen khoan truoc phi giao lai 15k."
        val scamUrl = urlAnalyzer.analyze(ScanTextRequest(scam))
        val scamPsy = psyAnalyzer.analyze(scam, scamUrl)
        assertTrue(scnMatcher.analyze(scam, scamUrl, scamPsy).any { it.id == "SCN-06" })

        val benign = "Don hang Shopee cua ban dang duoc giao hom nay, vui long de y dien thoai."
        val benignUrl = urlAnalyzer.analyze(ScanTextRequest(benign))
        val benignPsy = psyAnalyzer.analyze(benign, benignUrl)
        assertTrue(scnMatcher.analyze(benign, benignUrl, benignPsy).isEmpty())
    }

    @Test
    fun `matches online job and prize lure SCN-07`() {
        val text = "Tuyen cong tac vien lam nhiem vu chot don nhan hoa hong qua telegram."
        val urlResult = urlAnalyzer.analyze(ScanTextRequest(text))
        val psy = psyAnalyzer.analyze(text, urlResult)
        val scn = scnMatcher.analyze(text, urlResult, psy)
        assertTrue(scn.any { it.id == "SCN-07" })
    }

    @Test
    fun `matches fake relative emergency SCN-08 but ignores normal family text`() {
        val scam = "Me oi con la Minh, con moi doi so moi, me chuyen gap cho con 5 trieu."
        val scamUrl = urlAnalyzer.analyze(ScanTextRequest(scam))
        val scamPsy = psyAnalyzer.analyze(scam, scamUrl)
        assertTrue(scnMatcher.analyze(scam, scamUrl, scamPsy).any { it.id == "SCN-08" })

        val benign = "Me oi chieu nay con ve an com, me mua giup con it rau nhe."
        val benignUrl = urlAnalyzer.analyze(ScanTextRequest(benign))
        val benignPsy = psyAnalyzer.analyze(benign, benignUrl)
        assertTrue(scnMatcher.analyze(benign, benignUrl, benignPsy).isEmpty())
    }
}
