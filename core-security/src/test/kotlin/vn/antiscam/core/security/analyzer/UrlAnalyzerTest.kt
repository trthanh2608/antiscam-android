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
}
