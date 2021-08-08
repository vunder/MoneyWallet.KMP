package ru.alexeystarchikov.moneywallet.services

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.readBodyString
import ru.alexeystarchikov.moneywallet.helpers.readString
import kotlin.math.pow

class LoginException(cause: Throwable?) : Throwable(cause)
class TicketException(cause: Throwable?) : Throwable(cause)
class DetailsException(cause: Throwable?) : Throwable(cause)

// https://leftjoin.ru/all/sobiraem-dannye-s-chekov-gipermarketov-na-python/
// https://leftjoin.ru/all/nalog-ru-client/
// https://github.com/valiotti/get-receipts
// Описание данных: https://ofd.ru/razrabotchikam/cheki-i-kkt
// https://github.com/valiotti/get-receipts
class ReceiptInfoService {
    @Serializable
    class LoginData(
        val inn: String,
        val password: String,
        val client_secret: String
    )

    @Serializable
    class SessionInfo {
        var sessionId: String? = null
        var refresh_token: String? = null
    }

    @Serializable
    class QRInfo(var qr: String)

    @Serializable
    class ReceiptInfo {
        var kind: String? = null
        var id: String? = null
        var status = 0
    }

    @Serializable
    class Receipt {
        //        public Date dateTime;
        var dateTime: Long = 0
        var user: String? = null
        var totalSum = 0.0
        var cashTotalSum = 0.0
        var ecashTotalSum = 0.0
        val operationType = 0
        var items: Array<ReceiptItem> = emptyArray()
    }

    @Serializable
    class ReceiptItem {
        var name: String? = null
        var sum = 0.0
        var quantity = 0.0
        var price = 0.0
    }

    @Serializable
    class Document {
        var receipt: Receipt? = null
    }

    @Serializable
    class Ticket {
        var document: Document? = null
    }

    @Serializable
    class RootObject {
        var ticket: Ticket? = null
    }

    sealed class NetworkResult<T>(
        val data: T? = null,
        val error: Throwable? = null
    ) {
        class Success<T>(data: T) : NetworkResult<T>(data)

        class Error<T>(error: Throwable) : NetworkResult<T>(null, error)
    }

    interface FNSApi {
        @POST("/v2/mobile/users/lkfl/auth")
        @Headers("device-id: Android", "device-os: Android")
        suspend fun login(@Body data: LoginData): SessionInfo

        @POST("/v2/ticket")
        @Headers("device-id: Android", "device-os: Android")
        suspend fun getTicket(
            @Header("sessionId") sessionId: String,
            @Body qr: QRInfo
        ): ReceiptInfo

        @GET("/v2/tickets/{ticket}")
        @Headers("device-id: Android", "device-os: Android")
        suspend fun getReceipt(
            @Header("sessionId") sessionId: String,
            @Path("ticket") ticket: String
        ): RootObject
    }

    private val mApi: FNSApi

    suspend fun login(login: String, password: String): NetworkResult<String> =
        try {
            val data = LoginData(login, password, BuildConfig.FnsClientSecret)
            val session = mApi.login(data)
            NetworkResult.Success(session.sessionId ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(LoginException(error))
        }

    suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String> =
        try {
            val receiptInfo = mApi.getTicket(sessionId, QRInfo(qr))
            NetworkResult.Success(receiptInfo.id ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(TicketException(error))
        }

    suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt> =
        try {
            val root = mApi.getReceipt(sessionId, ticket)
            val receipt = root.ticket?.document?.receipt
            if (receipt != null) {
                val sign = if (receipt.operationType == 1) -1 else 1
                receipt.totalSum /= 100.0 * sign
                receipt.cashTotalSum /= 100.0 * sign
                receipt.ecashTotalSum /= 100.0 * sign
                for (item in receipt.items) {
                    item.price /= 100.0 * sign
                    item.sum /= 100.0 * sign
                }
                NetworkResult.Success(receipt)
            } else {
                NetworkResult.Error(Throwable("No receipt value"))
            }
        } catch (error: Throwable) {
            NetworkResult.Error(DetailsException(error))
        }

    init {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                val response = chain.proceed(request)

                if (!response.isSuccessful) {
                    val reqCopy = request.newBuilder().build()
                    val buffer = Buffer()
                    reqCopy.body?.writeTo(buffer)
                    val requestJson = reqCopy.readBodyString()
                    val respCopy = response.newBuilder().build()
                    buffer.clear()
                    val responseJson = respCopy.body?.readString()
                    logError(
                        response,
                        "ReceiptInfoService -> Interceptor",
                        ErrorAttachmentLog.attachmentWithText(requestJson, "request.json"),
                        ErrorAttachmentLog.attachmentWithText(responseJson, "response.json")
                    )
                }
                response
            }
            .build()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        mApi = retrofit.create(FNSApi::class.java)
    }

    suspend fun <T> retry(
        func: suspend () -> NetworkResult<T>,
        maxRetries: Int,
        retryDelayMillis: Int = 1000
    ): NetworkResult<T> {
        var retryCount = 0
        var result = func()
        while (result is NetworkResult.Error && retryCount++ < maxRetries) {
            delay((retryDelayMillis * (retryCount - 1).toDouble().pow(2.0)).toLong())
            result = func()
        }
        return result
    }

    companion object {
        private const val BASE_URL = "https://irkkt-mobile.nalog.ru:8888/"
//        private const val DATE_FORMAT = "yyyy-MM-dd'T'HH:mm"
    }
}
