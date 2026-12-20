package vn.antiscam.android.alert

/**
 * Generates calm, clear, jargon-free Vietnamese speech text for Text-to-Speech alerts.
 * Pure Kotlin so it can be unit-tested on the JVM.
 */
object AlertSpeechBuilder {

    const val MAX_SPEECH_LENGTH = 450

    fun buildSpeechText(
        score: Int,
        reasons: List<String>,
        potentialImpact: String,
        isPreinstallApk: Boolean
    ): String {
        val intro = if (isPreinstallApk) {
            "Cảnh báo khẩn cấp! Tệp cài đặt vừa tải có nguy cơ lừa đảo rất cao, " +
                "$score trên 100 điểm. Xin đừng bấm cài đặt."
        } else {
            "Cảnh báo khẩn cấp! Phát hiện dấu hiệu lừa đảo rất cao, " +
                "$score trên 100 điểm. Xin dừng lại ngay."
        }

        val topReason = reasons.firstOrNull()?.trim().orEmpty()
        val reasonPart = if (topReason.isNotBlank()) "Lý do: $topReason" else ""
        val impactPart = potentialImpact.trim()
        val outro = "Hãy bấm nút gọi ngay cho người thân để kiểm tra giúp."

        val combined = listOf(intro, reasonPart, impactPart, outro)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        return if (combined.length > MAX_SPEECH_LENGTH) {
            combined.substring(0, MAX_SPEECH_LENGTH - 3).trimEnd() + "..."
        } else {
            combined
        }
    }
}
