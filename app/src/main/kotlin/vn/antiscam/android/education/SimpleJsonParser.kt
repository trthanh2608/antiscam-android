package vn.antiscam.android.education

/**
 * Minimal, zero-dependency, R8-safe recursive-descent JSON parser for offline asset loading.
 * Works identically on Android runtime and pure JVM unit tests.
 */
internal object SimpleJsonParser {

    fun parse(json: String): Any? {
        val cursor = Cursor(json)
        cursor.skipWhitespace()
        val value = cursor.parseValue()
        cursor.skipWhitespace()
        require(cursor.isAtEnd) { "Unexpected trailing content at index ${cursor.index}" }
        return value
    }

    private class Cursor(private val src: String) {
        var index: Int = 0
        val isAtEnd: Boolean get() = index >= src.length

        fun skipWhitespace() {
            while (!isAtEnd && src[index].isWhitespace()) {
                index++
            }
        }

        fun parseValue(): Any? {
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
                else -> throw IllegalArgumentException(
                    "Unexpected char '${src[index]}' at index $index"
                )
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
                    else -> throw IllegalArgumentException(
                        "Expected ',' or '}' at index $index"
                    )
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
                    else -> throw IllegalArgumentException(
                        "Expected ',' or ']' at index $index"
                    )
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
            throw IllegalArgumentException("Unterminated JSON string")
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
                else -> throw IllegalArgumentException("Invalid escape '\\$esc' at index $index")
            }
        }

        private fun parseLiteral(literal: String, result: Any?): Any? {
            require(src.startsWith(literal, index)) {
                "Expected '$literal' at index $index"
            }
            index += literal.length
            return result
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
            if (peek('e') || peek('E')) {
                isFloat = true
                index++
                if (peek('+') || peek('-')) index++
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
