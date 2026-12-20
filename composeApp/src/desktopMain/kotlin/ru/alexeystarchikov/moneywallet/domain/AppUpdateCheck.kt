package ru.alexeystarchikov.moneywallet.domain

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.flow.first
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostOs
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Log

class AppUpdateCheck(
    private val connectivity: Connectivity,
    private val httpClient: HttpClient,
    private val channel: UpdateChannelPreference
) {
    // null = unsupported host (Linux); overridable so tests don't depend on the CI host.
    internal var os: String? = when (hostOs) {
        OS.MacOS -> "macos"
        OS.Windows -> "windows"
        else -> null
    }

    /** The newer version to suggest, or null when there is none or it can't be found out. */
    suspend fun checkForUpdate(): AppVersionUpdateSuggestion? {
        if (BuildKonfig.IGNORE_UPDATES || !connectivity.status().isConnected)
            return null

        val os = os ?: return null
        val body = try {
            httpClient.get("https://money-wallet.net/files/Distro/latest.json").bodyAsText()
        } catch (_: Throwable) {
            return null
        }
        val latest = pickUpdateEntry(body, channel.betaFlow.first(), os) ?: return null
        val current = BuildKonfig.FullVersion
        Log.d("AppUpdateCheck", "Latest version is ${latest.version} (current is $current)")
        if (!isNewerVersion(latest.version, current))
            return null
        return AppVersionUpdateSuggestion(
            current.split('.', '-').take(3).joinToString("."),
            latest.version,
            latest.url
        )
    }
}
