package vn.antiscam.android.education

import org.junit.Assert.assertTrue
import org.junit.Test

class QuizSpeechBuilderTest {

    private val scamSample = ScamQuizScenario(
        id = "EDU-TEST-1",
        category = EducationCategory.POLICE_VNEID,
        channel = "Zalo",
        senderName = "Cong an gia",
        timestamp = "09:00",
        messageText = "Tai file vneid.apk ngay.",
        isScam = true,
        suspiciousHighlights = listOf("vneid.apk"),
        explanationTitle = "Gia danh Cong an",
        clueBullets = listOf("Co link la.", "Doi tai file apk."),
        safeAction = "Chan ngay."
    )

    private val safeSample = scamSample.copy(
        id = "EDU-TEST-2",
        isScam = false,
        explanationTitle = "Tin nhan that"
    )

    @Test
    fun `buildQuestionSpeech includes index, channel, sender, and message`() {
        val speech = QuizSpeechBuilder.buildQuestionSpeech(scamSample, index = 0, total = 20)
        assertTrue(speech.contains("1 trên 20"))
        assertTrue(speech.contains("Zalo"))
        assertTrue(speech.contains("Cong an gia"))
        assertTrue(speech.contains("Tai file vneid.apk ngay."))
    }

    @Test
    fun `buildFeedbackSpeech covers correct and wrong answers for scam and safe`() {
        val rightScam = QuizSpeechBuilder.buildFeedbackSpeech(scamSample, userSelectedScam = true)
        assertTrue(rightScam.contains("Chính xác"))
        assertTrue(rightScam.contains("lừa đảo"))
        assertTrue(rightScam.contains("Chan ngay."))

        val wrongScam = QuizSpeechBuilder.buildFeedbackSpeech(scamSample, userSelectedScam = false)
        assertTrue(wrongScam.contains("Cẩn thận"))

        val rightSafe = QuizSpeechBuilder.buildFeedbackSpeech(safeSample, userSelectedScam = false)
        assertTrue(rightSafe.contains("Chính xác"))
        assertTrue(rightSafe.contains("bình thường"))

        val wrongSafe = QuizSpeechBuilder.buildFeedbackSpeech(safeSample, userSelectedScam = true)
        assertTrue(wrongSafe.contains("không phải lừa đảo"))
    }
}
