package vn.antiscam.android.education

/**
 * Formats natural Vietnamese narration text for offline TTS playback in the scam quiz.
 */
object QuizSpeechBuilder {

    fun buildQuestionSpeech(scenario: ScamQuizScenario, index: Int, total: Int): String =
        buildString {
            append("Tình huống ${index + 1} trên $total. ")
            append("Tin nhắn qua ${scenario.channel} từ ${scenario.senderName}. ")
            append("Nội dung: ${scenario.messageText} ")
            append("Theo bạn, đây là lừa đảo hay tin thật?")
        }

    fun buildFeedbackSpeech(scenario: ScamQuizScenario, userSelectedScam: Boolean): String {
        val isCorrect = userSelectedScam == scenario.isScam
        val verdict = when {
            isCorrect && scenario.isScam -> "Chính xác! Đây đúng là tin lừa đảo."
            isCorrect && !scenario.isScam -> "Chính xác! Đây là tin nhắn bình thường."
            !isCorrect && scenario.isScam -> "Cẩn thận nhé! Đây thực ra là tin lừa đảo."
            else -> "Tin này thực ra là tin nhắn bình thường, không phải lừa đảo."
        }
        val clues = scenario.clueBullets.joinToString(separator = " ")
        return "$verdict ${scenario.explanationTitle}. $clues " +
            "Cách xử lý an toàn: ${scenario.safeAction}"
    }
}
