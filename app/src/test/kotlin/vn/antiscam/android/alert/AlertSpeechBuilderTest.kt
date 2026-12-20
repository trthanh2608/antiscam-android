package vn.antiscam.android.alert

import org.junit.Assert.assertTrue
import org.junit.Test

class AlertSpeechBuilderTest {

    @Test
    fun `builds Vietnamese speech text for preinstall apk warning`() {
        val speech = AlertSpeechBuilder.buildSpeechText(
            score = 92,
            reasons = listOf("Nghi vấn ứng dụng giả mạo VNeID."),
            potentialImpact = "Có thể đọc trộm mã OTP ngân hàng.",
            isPreinstallApk = true
        )

        assertTrue(speech.contains("92 trên 100 điểm"))
        assertTrue(speech.contains("đừng bấm cài đặt"))
        assertTrue(speech.contains("VNeID"))
        assertTrue(speech.contains("người thân"))
        assertTrue(speech.length <= AlertSpeechBuilder.MAX_SPEECH_LENGTH)
    }

    @Test
    fun `clamps overly long speech output safely`() {
        val veryLongReason = "Rất nguy hiểm ".repeat(60)
        val speech = AlertSpeechBuilder.buildSpeechText(
            score = 95,
            reasons = listOf(veryLongReason),
            potentialImpact = "Mất tiền.",
            isPreinstallApk = false
        )

        assertTrue(speech.length <= AlertSpeechBuilder.MAX_SPEECH_LENGTH)
        assertTrue(speech.endsWith("..."))
    }
}
