package ru.alexeystarchikov.moneywallet.currencies.application

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.currencies.domain.Cache
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfo

class ExchangeCurrencyListService(
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : Cache<String, List<CurrencyInfo>> {
    @Serializable
    private class CurrenciesList {
        val currencies: List<CurrencyInfo> = mutableListOf()
    }

    override suspend fun get(key: String): List<CurrencyInfo> {
        val response = client.get("https://currency-api.money-wallet.net/currency")
        if (!response.status.isSuccess() && response.status.value != 503) {
            crashLogger.logError(response, "ExchangeCurrencyListService.get")
        }

        if (response.status.value == 400) {
            return emptyList()
        }
        return response.body<CurrenciesList>().currencies
    }

    override suspend fun set(
        key: String,
        value: List<CurrencyInfo>,
        expirationDate: LocalDateTime?
    ) {
    }
}
