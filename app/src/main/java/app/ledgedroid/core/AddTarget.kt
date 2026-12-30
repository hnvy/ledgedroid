package app.ledgedroid.core

import java.time.LocalDate

/**
 * Where new transactions go (Settings › Adding transactions, and the form). A choice is "" for the main journal,
 * the name of a file it includes, or a name with {year} and maybe {month} in it, for the file of the
 * transaction's date: {year}.journal, {year}/{month}.journal.
 */
object AddTarget {
    const val MAIN = ""

    /** Where a transaction goes: [file], an included file, or null for the main journal. [missing] is the file it would go in if it were included. */
    data class Destination(val file: String?, val missing: String? = null) {
        /** For "Goes in …" and the message after adding. */
        val text: String get() = file ?: if (missing != null) "the main journal ($missing isn't included)" else "the main journal"
    }

    fun isByDate(choice: String): Boolean = "{year}" in choice

    /** Where a transaction dated [date] goes, by [choice], in a journal that includes [included]. */
    fun resolve(choice: String, date: LocalDate, included: Collection<String>): Destination {
        if (choice.isBlank()) return Destination(null)
        val name = choice.replace("{year}", "%04d".format(date.year)).replace("{month}", "%02d".format(date.monthValue))
        return if (name in included) Destination(name) else Destination(null, missing = name)
    }

    /** The by-date choices the names of the [included] files suggest: 2025.journal and 2026.journal give {year}.journal. */
    fun byDate(included: Collection<String>): List<String> = included.filter { ".sync-conflict-" !in it }.mapNotNull(::patternOf).distinct().sorted()

    /** A choice as shown. */
    fun label(choice: String): String = when {
        choice.isBlank() -> "The main journal"
        isByDate(choice) -> "By date: $choice"
        else -> choice
    }

    private fun patternOf(name: String): String? {
        // 202610 together, else a year, then the first month after it.
        YEAR_MONTH.find(name)?.let { return name.replaceRange(it.range, "{year}{month}") }
        val year = YEAR.find(name) ?: return null
        val month = MONTH.find(name, year.range.last + 1)
        val withMonth = if (month != null) name.replaceRange(month.range, "{month}") else name
        // The same year again (2026/2026-10.journal) is the date's too.
        return withMonth.replace(Regex("(?<!\\d)${year.value}(?!\\d)"), "{year}")
    }

    private val YEAR = Regex("(?<!\\d)(19|20)\\d\\d(?!\\d)")
    private val YEAR_MONTH = Regex("(?<!\\d)(19|20)\\d\\d(0[1-9]|1[0-2])(?!\\d)")
    private val MONTH = Regex("(?<!\\d)(0[1-9]|1[0-2])(?!\\d)")
}
