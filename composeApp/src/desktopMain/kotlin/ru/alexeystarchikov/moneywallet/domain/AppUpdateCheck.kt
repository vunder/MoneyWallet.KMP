package ru.alexeystarchikov.moneywallet.domain

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import me.kosert.flowbus.GlobalBus
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Log

class AppUpdateCheck(
    private val connectivity: Connectivity,
    private val httpClient: HttpClient
) {
    suspend fun checkForUpdate() {
        if (!connectivity.status().isConnected)
            return

        var body = ""
        try {
            val response = httpClient.get("https://money-wallet.net/files/Distro/")
            body = response.bodyAsText()
        } catch (ex: Throwable) {
        }
        if (body.isBlank())
            return

        Log.d("AppUpdateCheck", body)
        val extension =
            if (System.getProperty("os.name").contains("windows", false)) "msi" else "dmg"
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
            Log.d("AppUpdateCheck", "Latest version is $latestVersion")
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
                        UrlEncoderUtil.encode("https://money-wallet.net/files/Distro/Money Wallet-$latestVersion.$extension")
                    )
                )
            }
        }
    }
}
