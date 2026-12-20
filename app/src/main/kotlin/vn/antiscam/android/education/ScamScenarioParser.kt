package vn.antiscam.android.education

/**
 * Parses offline JSON scenario arrays into strongly typed [ScamQuizScenario] instances.
 */
object ScamScenarioParser {

    fun parseList(json: String): List<ScamQuizScenario> {
        val raw = SimpleJsonParser.parse(json) as? List<*>
            ?: error("Expected JSON array of scam education scenarios")
        return raw.mapIndexed { idx, item ->
            val obj = item as? Map<*, *>
                ?: error("Expected JSON object at index $idx")
            parseScenario(obj, idx)
        }
    }

    private fun parseScenario(obj: Map<*, *>, idx: Int): ScamQuizScenario {
        val categoryRaw = obj.requireString("category", idx)
        val category = runCatching { EducationCategory.valueOf(categoryRaw) }
            .getOrElse { error("Unknown category '$categoryRaw' at index $idx") }

        return ScamQuizScenario(
            id = obj.requireString("id", idx),
            category = category,
            channel = obj.requireString("channel", idx),
            senderName = obj.requireString("senderName", idx),
            timestamp = obj.requireString("timestamp", idx),
            messageText = obj.requireString("messageText", idx),
            isScam = obj.requireBoolean("isScam", idx),
            suspiciousHighlights = obj.requireStringList("suspiciousHighlights", idx),
            explanationTitle = obj.requireString("explanationTitle", idx),
            clueBullets = obj.requireStringList("clueBullets", idx),
            safeAction = obj.requireString("safeAction", idx)
        )
    }

    private fun Map<*, *>.requireString(key: String, idx: Int): String =
        this[key] as? String ?: error("Missing string '$key' at index $idx")

    private fun Map<*, *>.requireBoolean(key: String, idx: Int): Boolean =
        this[key] as? Boolean ?: error("Missing boolean '$key' at index $idx")

    private fun Map<*, *>.requireStringList(key: String, idx: Int): List<String> {
        val rawList = this[key] as? List<*>
            ?: error("Missing string list '$key' at index $idx")
        return rawList.map { elem ->
            elem as? String ?: error("Non-string entry in '$key' at index $idx")
        }
    }
}
