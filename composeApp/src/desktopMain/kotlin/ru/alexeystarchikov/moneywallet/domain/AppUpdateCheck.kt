package ru.alexeystarchikov.moneywallet.domain

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.flow.first
import me.kosert.flowbus.GlobalBus
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostOs
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Log

class AppUpdateCheck(
    private val connectivity: Connectivity,
    private val httpClient: HttpClient,
    private val channel: UpdateChannelPreference
) {
    suspend fun checkForUpdate() {
        if (BuildKonfig.IGNORE_UPDATES || !connectivity.status().isConnected)
            return

        val os = when (hostOs) {
            OS.MacOS -> "macos"
            OS.Windows -> "windows"
            else -> return
        }
        val body = try {
            httpClient.get("https://money-wallet.net/files/Distro/latest.json").bodyAsText()
        } catch (_: Throwable) {
            return
        }
        val latest = pickUpdateEntry(body, channel.betaFlow.first(), os) ?: return
        val current = BuildKonfig.FullVersion
        Log.d("AppUpdateCheck", "Latest version is ${latest.version} (current is $current)")
        if (isNewerVersion(latest.version, current)) {
            GlobalBus.post(
                AppVersionUpdateSuggestion(
                    current.split('.', '-').take(3).joinToString("."),
                    latest.version,
                    latest.url
                )
            )
        }
    }
}
