package ru.alexeystarchikov.moneywallet.whatsNew.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.whatsNew.data.ReleaseNotesReader
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes
import ru.alexeystarchikov.moneywallet.whatsNew.domain.compareShortVersions

class WhatsNewService(
    private val preferences: ApplicationPreferenceAccessor,
    private val reader: ReleaseNotesReader,
    private val currentVersion: String,
    private val hasTransactions: suspend () -> Boolean
) {
    /** Notes to show after an update, newest first; they stay pending until [markSeen]. */
    suspend fun pending(): List<VersionNotes> {
        val seen = preferences.whatsNewSeenVersionFlow.first()
        // No seen version: a fresh install, or the first update to a version with this feature.
        // Accounts can't tell them apart, as a new database already has default ones.
        if (seen == null && !hasTransactions()) {
            markSeen()
            return emptyList()
        }

        val notes = history()
        if (notes.firstOrNull()?.version != currentVersion) return emptyList()

        return if (seen == null)
            notes.take(1)
        else
            notes.filter { compareShortVersions(it.version, seen) > 0 }
    }

    suspend fun markSeen() = preferences.setWhatsNewSeenVersion(currentVersion)

    /** Notes of all versions up to the installed one, newest first. */
    fun history(): List<VersionNotes> =
        reader.all().filter { compareShortVersions(it.version, currentVersion) <= 0 }
}
