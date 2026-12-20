package ru.alexeystarchikov.moneywallet.whatsNew.domain

/** What's new in one Short version. */
data class VersionNotes(val version: String, val text: String)

/** Compares Short versions as numbers: `3.10` is newer than `3.9`. */
fun compareShortVersions(a: String, b: String): Int {
    fun parts(version: String) = version.split('.').map { it.toIntOrNull() ?: 0 }
    return compareValuesBy(parts(a), parts(b), { it.getOrElse(0) { 0 } }, { it.getOrElse(1) { 0 } })
}
