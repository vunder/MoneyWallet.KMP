package ru.alexeystarchikov.moneywallet.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class UpdateEntry(val version: String, val url: String)

@Serializable
private data class LatestJson(
    val release: Map<String, UpdateEntry>? = null,
    val beta: Map<String, UpdateEntry>? = null
)

private val json = Json { ignoreUnknownKeys = true }

/** First three numeric parts of `X.Y.Z[-build|.build]`, or null when unparseable. */
private fun versionParts(version: String): List<Int>? =
    version.split('.', '-').take(3).map { it.toIntOrNull() ?: return null }.takeIf { it.size == 3 }

fun isNewerVersion(candidate: String, current: String): Boolean {
    val a = versionParts(candidate) ?: return false
    val b = versionParts(current) ?: return false
    return a.zip(b).firstOrNull { (x, y) -> x != y }?.let { (x, y) -> x > y } ?: false
}

/**
 * Picks the entry for [os] ("windows" / "macos") from `latest.json`.
 * Release reads only the `release` slot; Beta takes whichever of `beta` and `release` is newer.
 */
fun pickUpdateEntry(latestJson: String, beta: Boolean, os: String): UpdateEntry? {
    val latest = runCatching { json.decodeFromString<LatestJson>(latestJson) }.getOrNull() ?: return null
    val release = latest.release?.get(os)
    val betaEntry = if (beta) latest.beta?.get(os) else null
    return when {
        betaEntry == null -> release
        release == null -> betaEntry
        isNewerVersion(betaEntry.version, release.version) -> betaEntry
        else -> release
    }
}
