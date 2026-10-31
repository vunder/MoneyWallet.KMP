package ru.alexeystarchikov.moneywallet.domain

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import me.kosert.flowbus.GlobalBus
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostOs
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Log

class AppUpdateCheck(
    private val connectivity: Connectivity,
    private val httpClient: HttpClient
) {
    suspend fun checkForUpdate() {
        if (BuildKonfig.IGNORE_UPDATES || !connectivity.status().isConnected)
            return

        var body = ""
        try {
            val response = httpClient.get("https://money-wallet.net/files/Distro/")
            body = response.bodyAsText()
        } catch (_: Throwable) {
        }
        if (body.isBlank())
            return

        val extension = when (hostOs) {
            OS.MacOS -> "dmg"
            OS.Windows -> "msi"
            else -> return
        }
        val findResults = "\">Money Wallet-(.+)\\.${extension}</a>".toRegex().findAll(body)
        val values = findResults
            .mapNotNull { if (it.groups.isNotEmpty()) it.groups[1] else null }
            .map { it.value }
            .filter { it.isNotBlank() }
            .filter {
                val numbers = it
                    .split('.')
                    .mapNotNull { x -> x.toIntOrNull() }
                numbers.size == 3
            }
            .toList()
        val latestVersion = values.maxBy {
            val numbers = it
                .split('.')
                .mapNotNull { x -> x.toIntOrNull() }
            numbers[2] + numbers[1] * 10_000 + numbers[0] * 1_000_000
        }
        if (latestVersion.isNotBlank()) {
            Log.d(
                "AppUpdateCheck",
                "Latest version is $latestVersion (current is ${BuildKonfig.FullVersion})"
            )
            val currentVersionNumbers = BuildKonfig.FullVersion
                .split('.', '-')
                .take(3)
                .mapNotNull { it.toIntOrNull() }
            if (currentVersionNumbers.size < 3) {
                Log.e(
                    "AppUpdateCheck",
                    "Was not able to parse current version ${BuildKonfig.FullVersion}, result was ${
                        currentVersionNumbers.joinToString(".") { it.toString() }
                    }")
            }
            val latestValue = latestVersion
                .split('.')
                .mapNotNull { x -> x.toIntOrNull() }
                .let { numbers -> numbers[2] + numbers[1] * 10_000 + numbers[0] * 1_000_000 }
            val currentValue = currentVersionNumbers
                .let { numbers -> numbers[2] + numbers[1] * 10_000 + numbers[0] * 1_000_000 }
            if (latestValue > currentValue) {
                GlobalBus.post(
                    AppVersionUpdateSuggestion(
                        currentVersionNumbers.joinToString("."),
                        latestVersion,
                        "https://money-wallet.net/files/Distro/Money%20Wallet-$latestVersion.$extension"
                    )
                )
            }
        }
    }
}
