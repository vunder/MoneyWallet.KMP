package ru.alexeystarchikov.moneywallet.services

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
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

        override fun toString(): String {
            val sb = StringBuilder(300)
            sb.append("IsSuccess=${this is Success};")
            if (this is Success) {
                if (data != null)
                    sb.append("Result type is ${data.javaClass.name};")
                else
                    sb.append("Data is NULL;")
            } else {
                var level = 0
                var exception = error
                while (exception != null) {
                    sb.append("level=$level ")
                    sb.append("type=${exception.javaClass.name} ")
                    sb.append("message=${exception.message};")
                    exception = exception.cause
                    ++level
                }
            }

            return sb.toString()
        }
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
            Analytics.trackEvent(
                "ReceiptInfoService.login",
                mutableMapOf(
                    "StackTrace" to Thread.currentThread().stackTrace.toString()
                )
            )
            Log.d(TAG, "Logging into service: ${Thread.currentThread().stackTrace}")
            val data = LoginData(login, password, BuildConfig.FnsClientSecret)
            val session = mApi.login(data)
            Analytics.trackEvent(
                "ReceiptInfoService.login done",
                mutableMapOf(
                    "StackTrace" to Thread.currentThread().stackTrace.toString(),
                    "sessionId" to session.sessionId?.substring(0, 5),
                    "refreshToken" to session.refresh_token?.substring(0, 5)
                )
            )
            Log.d(TAG, "Logged into service: ${session.sessionId?.substring(0, 5)} ...")
            NetworkResult.Success(session.sessionId ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(LoginException(error))
        }

    suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String> =
        try {
            Analytics.trackEvent(
                "ReceiptInfoService.getTicket",
                mutableMapOf(
                    "StackTrace" to Thread.currentThread().stackTrace.toString(),
                    "qr" to qr
                )
            )
            Log.d(TAG, "Getting ticket qr=$qr: ${Thread.currentThread().stackTrace}")
            val receiptInfo = mApi.getTicket(sessionId, QRInfo(qr))
            Analytics.trackEvent(
                "ReceiptInfoService.getTicket",
                mutableMapOf(
                    "StackTrace" to Thread.currentThread().stackTrace.toString(),
                    "id" to receiptInfo.id?.substring(0, 5),
                    "kind" to receiptInfo.kind,
                    "status" to receiptInfo.status.toString()
                )
            )
            Log.d(TAG, "Got ticket: id=${receiptInfo.id?.substring(0, 5)} kind=${receiptInfo.kind} status=${receiptInfo.status}")
            NetworkResult.Success(receiptInfo.id ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(TicketException(error))
        }

    suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt> =
        try {
            Analytics.trackEvent(
                "ReceiptInfoService.getReceipt",
                mutableMapOf(
                    "StackTrace" to Thread.currentThread().stackTrace.toString()
                )
            )
            Log.d(TAG, "Getting receipt: ${Thread.currentThread().stackTrace}")
            val root = mApi.getReceipt(sessionId, ticket)
            val receipt = root.ticket?.document?.receipt
            if (receipt != null) {
                Analytics.trackEvent(
                    "ReceiptInfoService.getReceipt done",
                    mutableMapOf(
                        "StackTrace" to Thread.currentThread().stackTrace.toString(),
                        "Receipt" to Json.encodeToString(receipt)
                    )
                )
                Log.d(
                    TAG,
                    "Got receipt: ${Thread.currentThread().stackTrace} (${
                        Json.encodeToString(receipt)
                    })"
                )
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
                    val requestJson = request.readBodyString()
                    val responseJson = response.body?.readString()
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

    companion object {
        private const val BASE_URL = "https://irkkt-mobile.nalog.ru:8888/"

        //        private const val DATE_FORMAT = "yyyy-MM-dd'T'HH:mm"
        val TAG = ReceiptInfoService::class.java.simpleName
    }
}

suspend fun <T> (suspend () -> ReceiptInfoService.NetworkResult<T>).retry(
    maxRetries: Int,
    retryDelayMillis: Int = 1000
): ReceiptInfoService.NetworkResult<T> {
    var retryCount = 0
    var result = this.invoke()
    while (result is ReceiptInfoService.NetworkResult.Error && retryCount++ < maxRetries) {
        Analytics.trackEvent(
            "NetworkResult.retry",
            mutableMapOf(
                "this" to this.toString(),
                "retryCount" to retryCount.toString(),
                "maxRetries" to maxRetries.toString(),
                "retryDelayMillis" to retryDelayMillis.toString(),
                "Result" to result.toString()
            )
        )
        Log.d(
            ReceiptInfoService.TAG,
            "Retry network operation ($this): retryCount=$retryCount maxRetries=$maxRetries retryDelayMillis=$retryDelayMillis. Result=$result"
        )
        delay((retryDelayMillis * (retryCount - 1).toDouble().pow(2.0)).toLong())
        result = this.invoke()
    }
    return result
}
