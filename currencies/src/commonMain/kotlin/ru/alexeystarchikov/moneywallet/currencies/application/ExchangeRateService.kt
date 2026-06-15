package ru.alexeystarchikov.moneywallet.currencies.application

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.request.get
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.toInstant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRateInfo
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.coroutines.cancellation.CancellationException

class ExchangeRateService(
    private val client: HttpClient,
    private val crashLogger: CrashLogger,
    private val timeService: TimeService
) {
    @OptIn(FormatStringsInDatetimeFormats::class)
    object DateSerializer : KSerializer<LocalDateTime> {
        private const val dateFormat = "yyyy-MM-dd'T'HH:mm:ss"
        private val shortFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }

        override val descriptor = PrimitiveSerialDescriptor("Date", PrimitiveKind.STRING)
        override fun serialize(encoder: Encoder, value: LocalDateTime) =
            encoder.encodeString(shortFormat.format(value))

        override fun deserialize(decoder: Decoder): LocalDateTime =
            shortFormat.parse(decoder.decodeString())
    }

    @Serializable
    internal data class ApiResult(
        @SerialName("currencyCode")
        val code: String = "",
        @SerialName("baseCode")
        val mainCode: String = "",
        @SerialName("rate")
        val rate: Double = 0.0,
        @SerialName("dateTime")
        @Serializable(DateSerializer::class)
        val date: LocalDateTime? = null
    )

    suspend fun get(source: String, dest: String): CurrencyRateInfo? {
        val apiResult = try {
            val response = client.get("https://currency-api.money-wallet.net/currency/") {
                url { appendPathSegments(dest, source) }
            }
            if (!response.status.isSuccess() && response.status.value != 503) {
                crashLogger.logError(response, "ExchangeCurrencyListService.get")
                return null
            }

            if (response.status.value == 400) {
                ApiResult()
            } else {
                response.body<ApiResult>()
            }
        } catch (error: Exception) {
            if (error !is CancellationException
                && error !is SocketTimeoutException
                && error !is ConnectTimeoutException
            )
                crashLogger.logError(error, "ExchangeRateService.get")
            null
        }

        if (apiResult == null || apiResult.code.isEmpty())
            return null

        return CurrencyRateInfo(
            code = apiResult.mainCode,
            mainCode = apiResult.code,
            rate = apiResult.rate,
            updateTime = (apiResult.date ?: timeService.getLocalDateTime())
                .toInstant(TimeZone.currentSystemDefault())
                .toEpochMilliseconds()
        )
    }
}
