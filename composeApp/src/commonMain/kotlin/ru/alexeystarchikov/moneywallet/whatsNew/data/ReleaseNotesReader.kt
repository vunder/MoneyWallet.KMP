package ru.alexeystarchikov.moneywallet.whatsNew.data

import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes
import ru.alexeystarchikov.moneywallet.whatsNew.domain.compareShortVersions

/** @param notes Short version -> language -> text */
class ReleaseNotesReader(
    private val platform: Platform,
    private val notes: Map<String, Map<String, String>> = bundledReleaseNotes
) {
    /** Notes of all versions in the app language (English if not translated), newest first. */
    fun all(): List<VersionNotes> {
        val language = platform.language.lowercase()
        return notes
            .mapNotNull { (version, texts) ->
                (texts[language] ?: texts["en"])?.let { VersionNotes(version, it) }
            }
            .sortedWith { a, b -> compareShortVersions(b.version, a.version) }
    }
}
