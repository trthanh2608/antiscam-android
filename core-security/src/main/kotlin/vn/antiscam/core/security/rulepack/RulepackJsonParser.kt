package vn.antiscam.core.security.rulepack

/**
 * Zero-dependency, R8-safe pure-Kotlin JSON parser for [RulepackPayload].
 */
object RulepackJsonParser {

    fun parsePayload(json: String): RulepackPayload {
        val root = JsonCursor(json).parseRootObject()
        val versionLong = (root["version"] as? Number)?.toLong()
            ?: error("Rulepack missing numeric 'version'")
        require(versionLong in 1L..Int.MAX_VALUE.toLong()) {
            "Rulepack 'version' out of range: $versionLong"
        }
        val releasedAt = root["releasedAt"] as? String
            ?: error("Rulepack missing string 'releasedAt'")
        require(releasedAt.isNotBlank()) { "Rulepack 'releasedAt' must not be blank" }

        return RulepackPayload(
            version = versionLong.toInt(),
            releasedAt = releasedAt.trim(),
            extraBlacklistedDomains = root.optionalStringSet("extraBlacklistedDomains"),
            extraOfficialDomains = root.optionalStringSet("extraOfficialDomains"),
            extraHighRiskTlds = root.optionalStringSet("extraHighRiskTlds")
        )
    }

    private fun Map<String, Any?>.optionalStringSet(key: String): Set<String> {
        val raw = this[key] ?: return emptySet()
        val list = raw as? List<*> ?: error("Field '$key' must be a JSON array")
        return list.map { elem ->
            (elem as? String ?: error("Non-string value in '$key'")).trim().lowercase()
        }.filter { it.isNotBlank() }.toSet()
    }

    private class JsonCursor(private val src: String) {
        private var index = 0
        private val isAtEnd: Boolean get() = index >= src.length

        fun parseRootObject(): Map<String, Any?> {
            skipWhitespace()
            val value = parseObject()
            skipWhitespace()
            require(isAtEnd) { "Unexpected trailing JSON content at index $index" }
            return value
        }

        private fun skipWhitespace() {
            while (!isAtEnd && src[index].isWhitespace()) index++
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            require(!isAtEnd) { "Unexpected end of JSON" }
            return when (src[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '${src[index]}' at index $index")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                index++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                map[key] = parseValue()
                skipWhitespace()
                when {
                    peek('}') -> {
                        index++
                        return map
                    }
                    peek(',') -> index++
                    else -> error("Expected ',' or '}' at index $index")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                index++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    peek(']') -> {
                        index++
                        return list
                    }
                    peek(',') -> index++
                    else -> error("Expected ',' or ']' at index $index")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (!isAtEnd) {
                val ch = src[index++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> sb.append(parseEscape())
                    else -> sb.append(ch)
                }
            }
            error("Unterminated JSON string")
        }

        private fun parseEscape(): Char {
            require(!isAtEnd) { "Unterminated escape sequence" }
            return when (val esc = src[index++]) {
                '"', '\\', '/' -> esc
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> {
                    require(index + 4 <= src.length) { "Invalid unicode escape at $index" }
                    val hex = src.substring(index, index + 4)
                    index += 4
                    hex.toInt(16).toChar()
                }
                else -> error("Invalid escape '\\$esc' at index $index")
            }
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            require(src.startsWith(literal, index)) { "Expected '$literal' at index $index" }
            index += literal.length
            return value
        }

        private fun parseNumber(): Number {
            val start = index
            if (peek('-')) index++
            while (!isAtEnd && src[index].isDigit()) index++
            var isFloat = false
            if (peek('.')) {
                isFloat = true
                index++
                while (!isAtEnd && src[index].isDigit()) index++
            }
            val token = src.substring(start, index)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun peek(expected: Char): Boolean = !isAtEnd && src[index] == expected

        private fun expect(expected: Char) {
            require(peek(expected)) { "Expected '$expected' at index $index" }
            index++
        }
    }
}
