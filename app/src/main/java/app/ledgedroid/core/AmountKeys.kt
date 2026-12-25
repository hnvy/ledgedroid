package app.ledgedroid.core

/**
 * The calculator row's keys and the sign button, for typing amounts on phone keyboards, many of which have no
 * minus, × or ÷ among their number keys.
 */
object AmountKeys {
    /** Text after a key press, and where the cursor goes. */
    data class Edited(val text: String, val cursor: Int)

    /** The row's keys, as shown; [decimalMark] is the one the amount's currency uses. */
    fun keys(decimalMark: Char): List<String> = listOf("−", "+", "×", "÷", "(", ")", decimalMark.toString())

    /** [key] put into [text] at the cursor, in place of what's selected ([start] to [end], in either order). */
    fun insert(text: String, start: Int, end: Int, key: String): Edited {
        val a = minOf(start, end).coerceIn(0, text.length)
        val b = maxOf(start, end).coerceIn(0, text.length)
        val typed = when (key) {
            "−" -> "-"
            "×" -> "*"
            "÷" -> "/"
            else -> key
        }
        return Edited(text.substring(0, a) + typed + text.substring(b), a + typed.length)
    }

    /**
     * [text], an amount as typed, with the other sign: 4.50 ↔ -4.50, $4.50 ↔ $-4.50, 4.50 EUR ↔ -4.50 EUR. A sum
     * is turned round as a whole: 12+3 ↔ -(12+3). A price, balance assertion or comment after the amount stays as
     * it is. Nothing typed gives a minus to type after.
     */
    fun flip(text: String): String {
        val cut = text.indexOfFirst { it == '@' || it == '=' || it == ';' }.let { if (it < 0) text.length else it }
        val head = text.substring(0, cut).trim()
        val tail = text.substring(cut).let { if (it.isEmpty()) "" else " $it" }
        if (head.isEmpty()) return "-$tail"
        if (head in MINUS) return tail.trim()

        // -$4.50: a sign before the currency. Then the currency, if it comes first.
        var rest = head
        var negative = false
        if (rest[0].toString() in MINUS && rest.length > 1 && !startsNumber(rest[1])) {
            negative = true
            rest = rest.substring(1)
        }
        val symbol = rest.takeWhile { !startsNumber(it) && it.toString() !in MINUS && it != '+' }
        rest = rest.substring(symbol.length)
        // The number or sum, then the currency, if it comes after.
        val number = rest.takeWhile { startsNumber(it) || it in NUMBER_REST || it.toString() in MINUS }.trimEnd()
        val after = rest.substring(number.length)
        return symbol + flipNumber(number, negative) + after + tail
    }

    private fun flipNumber(number: String, negatedBefore: Boolean): String {
        if (negatedBefore) return number
        val signed = number.take(1) in MINUS
        val body = if (signed || number.startsWith("+")) number.substring(1).trim() else number
        return when {
            // One number, or one bracket: just its sign; a negated bracket loses the bracket with it.
            isWrapped(body) -> if (signed) body.substring(1, body.length - 1) else "-$body"
            body.none { it in "+*/×÷(" || it.toString() in MINUS } -> if (signed) body else "-$body"
            // A sum: all of it, its own first sign included.
            else -> "-($number)"
        }
    }

    /** Whether one pair of brackets goes round all of [s]: (12+3), not (1)+(2). */
    private fun isWrapped(s: String): Boolean {
        if (s.length < 2 || s.first() != '(' || s.last() != ')') return false
        var depth = 0
        for ((i, c) in s.withIndex()) {
            if (c == '(') depth++ else if (c == ')') depth--
            if (depth == 0 && i < s.length - 1) return false
        }
        return depth == 0
    }

    private fun startsNumber(c: Char) = c.isDigit() || c == '.' || c == ',' || c == '('
    private val MINUS = setOf("-", "\u2212")
    private const val NUMBER_REST = "+*/×÷)' \u00A0\u202F\u2009"
}

/** How long before [now] the time [then] was (both in milliseconds), for "Updated 3 min ago". */
fun agoText(then: Long, now: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
    val minutes = (now - then) / 60_000
    return when {
        minutes < 1 -> "just now" // a clock a little ahead on the other device too
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 -> "${minutes / 60} h ago"
        minutes < 7 * 24 * 60 -> (minutes / (24 * 60)).let { if (it == 1L) "1 day ago" else "$it days ago" }
        else -> java.time.Instant.ofEpochMilli(then).atZone(zone).toLocalDate().toString()
    }
}
