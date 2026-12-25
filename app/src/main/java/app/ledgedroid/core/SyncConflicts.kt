package app.ledgedroid.core

/**
 * Syncthing's conflict copies: when a file is changed on two devices before they sync, Syncthing keeps one as
 * the file and saves the other next to it as name.sync-conflict-YYYYMMDD-HHMMSS-DEVICE.ext (the device being the
 * first seven characters of its ID), eg 2026.sync-conflict-20261105-143012-ABCD123.journal for 2026.journal.
 */
object SyncConflicts {
    private val MARK = Regex("\\.sync-conflict-\\d{8}-\\d{6}-[A-Z0-9]+")

    /** Whether [candidate] is a Syncthing conflict copy of [original] (file names, no folders). */
    fun isConflictOf(original: String, candidate: String): Boolean {
        val dot = original.lastIndexOf('.')
        val (stem, ext) = if (dot > 0) original.substring(0, dot) to original.substring(dot) else original to ""
        if (candidate.length <= original.length || !candidate.startsWith(stem) || !candidate.endsWith(ext)) return false
        return MARK.matches(candidate.substring(stem.length, candidate.length - ext.length))
    }

    /** Which of [names] (in one folder) are conflict copies of any of [originals] (in that folder), sorted. */
    fun find(originals: Collection<String>, names: Collection<String>): List<String> =
        names.filter { n -> originals.any { isConflictOf(it, n) } }.sorted()
}
