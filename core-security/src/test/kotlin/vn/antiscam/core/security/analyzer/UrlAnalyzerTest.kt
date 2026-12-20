package vn.antiscam.core.security.analyzer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.ScanTextRequest

class UrlAnalyzerTest {

    private val analyzer = UrlAnalyzer()

    @Test
    fun `detects fake gov vn typosquatting and high-risk TLD`() {
        val result = analyzer.analyze(
            ScanTextRequest("Truy cap https://vneid-gov.vn hoac dichvucong-vn.top ngay")
        )
        val ids = result.signals.map { it.id }.toSet()

        assertTrue(ids.contains("URL-01"))
        assertTrue(ids.contains("URL-02"))
        assertTrue(ids.contains("URL-06"))
        assertTrue(result.hasSuspiciousUrl)
    }

    @Test
    fun `allows official VN whitelist domains without false positives`() {
        val result = analyzer.analyze(
            ScanTextRequest(
                "Xem huong dan tai https://vneid.gov.vn, " +
                    "https://dichvucong.gov.vn, https://vietcombank.com.vn " +
                    "va https://evn.com.vn"
            )
        )

        assertTrue(result.signals.isEmpty())
        assertFalse(result.hasSuspiciousUrl)
        assertTrue(result.isAllUrlsWhitelisted)
    }

    @Test
    fun `detects direct apk download, raw IP, and non-https login`() {
        val result = analyzer.analyze(
            ScanTextRequest("Tai app tai http://103.45.67.89/vneid/login/app-release.apk")
        )
        val ids = result.signals.map { it.id }.toSet()

        assertTrue(ids.contains("URL-04"))
        assertTrue(ids.contains("URL-05"))
        assertTrue(ids.contains("URL-08"))
        assertTrue(ids.contains("URL-10"))
    }

    @Test
    fun `detects punycode and cyrillic homograph spoofing`() {
        val puny = analyzer.analyze(ScanTextRequest("Link: https://xn--vned-xqa.com/login"))
        assertTrue(puny.signals.any { it.id == "URL-03" })

        val cyrillic = analyzer.analyze(ScanTextRequest("Link: https://vn\u0435id.gov.vn"))
        assertTrue(cyrillic.signals.any { it.id == "URL-03" })
    }

    @Test
    fun `detects URL shortener and userinfo at-sign obfuscation`() {
        val result = analyzer.analyze(
            ScanTextRequest("Bam https://vietcombank.com.vn@evil.top/auth hoac bit.ly/3x9abc")
        )
        val ids = result.signals.map { it.id }.toSet()

        assertTrue(ids.contains("URL-06"))
        assertTrue(ids.contains("URL-07"))
        assertTrue(ids.contains("URL-09"))
    }

    @Test
    fun `detects user blacklisted domain and phone number`() {
        val result = analyzer.analyze(
            ScanTextRequest(
                text = "Goi so 0987654321 hoac vao badsite.com",
                userBlacklistedEntries = setOf("0987654321", "badsite.com")
            )
        )

        assertTrue(result.signals.any { it.id == "URL-12" })
    }

    @Test
    fun `ignores plain numbers that look like currency or decimals`() {
        val result = analyzer.analyze(
            ScanTextRequest("So tien dien thang nay la 645.000 dong, luc 12.30 ngay 17.12.")
        )

        assertTrue(result.extractedUrls.isEmpty())
        assertTrue(result.signals.isEmpty())
    }

    @Test
    fun `detects deep subdomain chain as URL-09`() {
        val result = analyzer.analyze(
            ScanTextRequest("Mo link https://a.b.c.d.evil.com/verify de cap nhat")
        )

        assertTrue(result.signals.any { it.id == "URL-09" })
    }

    @Test
    fun `gates messaging redirect URL-11 by threat or offer context`() {
        val benign = analyzer.analyze(
            ScanTextRequest("Nhan tin hoi tham nha tai https://zalo.me/0909123456")
        )
        assertFalse(benign.signals.any { it.id == "URL-11" })

        val lure = analyzer.analyze(
            ScanTextRequest("Nhan viec nhe hoa hong cao tai https://t.me/nhiemvu99")
        )
        assertTrue(lure.signals.any { it.id == "URL-11" })
    }

    @Test
    fun `excludes private LAN IP addresses from URL-05`() {
        val privateIps = analyzer.analyze(
            ScanTextRequest("Router http://192.168.1.1 va may local http://10.0.0.5")
        )
        assertFalse(privateIps.signals.any { it.id == "URL-05" })
    }

    @Test
    fun `user whitelist overrides suspicious flags for trusted custom domain`() {
        val result = analyzer.analyze(
            ScanTextRequest(
                text = "Truy cap trang noi bo https://noibo-congty.top/login",
                userWhitelistedDomains = setOf("noibo-congty.top")
            )
        )

        assertTrue(result.signals.isEmpty())
        assertTrue(result.isAllUrlsWhitelisted)
    }

    @Test
    fun `triggers URL-08 only for http URLs with sensitive paths`() {
        val plainHttp = analyzer.analyze(
            ScanTextRequest("Doc bai viet tai http://example.org/gioi-thieu")
        )
        assertFalse(plainHttp.signals.any { it.id == "URL-08" })

        val sensitiveHttp = analyzer.analyze(
            ScanTextRequest("Dang nhap tai http://example.org/login")
        )
        assertTrue(sensitiveHttp.signals.any { it.id == "URL-08" })
    }

    @Test
    fun `detects high-risk TLD without brand keyword as URL-06`() {
        val result = analyzer.analyze(
            ScanTextRequest("Xem chi tiet tai https://thongbao-moi.icu/check")
        )

        assertTrue(result.signals.any { it.id == "URL-06" })
        assertFalse(result.signals.any { it.id == "URL-01" })
    }
}
