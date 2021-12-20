package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.readBodyString
import ru.alexeystarchikov.moneywallet.helpers.readString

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

        /**
         * 3-получение данных
         */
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
        /**
         * 3-получение данных
         */
        val status: Int? = null
        var ticket: Ticket? = null
    }

    sealed class NetworkResult<out T>(
    ) {
        data class Success<T>(val data: T) : NetworkResult<T>()

        data class Error(val error: Throwable? = null, val messageId: Int = 0) :
            NetworkResult<Nothing>() {
            fun getMessage(context: Context): String {
                val messageBuilder = StringBuilder(100)
                if (messageId > 0)
                    messageBuilder.append(context.getString(messageId))
                if (error?.localizedMessage?.isNotBlank() == true) {
                    if (messageBuilder.isNotEmpty())
                        messageBuilder.appendLine()
                    messageBuilder.append(error.localizedMessage)
                }
                return messageBuilder.toString()
            }
        }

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
                var exception = (this as? Error)?.error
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

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val mApi: FNSApi

    suspend fun login(login: String, password: String): NetworkResult<String> =
        try {
            Log.d(TAG, "Logging into service")
            val data = LoginData(login, password, BuildConfig.FnsClientSecret)
            val session = mApi.login(data)
            Log.d(TAG, "Logged into service: ${session.sessionId?.substring(0, 5)} ...")
            if (session.sessionId.isNullOrBlank())
                NetworkResult.Error()
            else
                NetworkResult.Success(session.sessionId ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(error)
        }

    suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String> =
        try {
            Log.d(TAG, "Getting ticket qr=$qr")
            val receiptInfo = mApi.getTicket(sessionId, QRInfo(qr))
            Log.d(
                TAG,
                "Got ticket: id=${
                    receiptInfo.id?.substring(0, 5)
                } kind=${receiptInfo.kind} status=${receiptInfo.status}"
            )
            if (receiptInfo.status == 3)
                NetworkResult.Error(messageId = R.string.receipt_error_no_receipt_yet)
            else
                NetworkResult.Success(receiptInfo.id ?: "")
        } catch (error: Throwable) {
            NetworkResult.Error(error)
        }

    suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt> =
        try {
            Log.d(TAG, "Getting receipt")
            val root = mApi.getReceipt(sessionId, ticket)
            Log.d(TAG, "Got root: status=${root.status}")
            val receipt = root.ticket?.document?.receipt
            if (receipt != null) {
                Log.d(TAG, "Got receipt: totalSum=${receipt.totalSum} items=${receipt.items.size}")
                val sign = if (receipt.operationType == 1) -1 else 1
                receipt.totalSum /= 100.0 * sign
                receipt.cashTotalSum /= 100.0 * sign
                receipt.ecashTotalSum /= 100.0 * sign
                for (item in receipt.items) {
                    item.price /= 100.0 * sign
                    item.sum /= 100.0 * sign
                }
                NetworkResult.Success(receipt)
            } else if (root.status == 3) {
                NetworkResult.Error(messageId = R.string.receipt_no_data_message)
            } else {
                NetworkResult.Error(messageId = R.string.receipt_error_no_receipt_value)
            }
        } catch (error: Throwable) {
            NetworkResult.Error(error)
        }

    init {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                val response = chain.proceed(request)

                Log.d("responseJson", response.body?.readString() ?: "")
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
//        val delay = retryDelayMillis * 2.0.pow(retryCount - 1.0) // retryDelayMillis * 2^x
//        val delay = retryDelayMillis * retryCount // retryDelayMillis * x
        val delay = retryDelayMillis
        val stackTrace = Thread.currentThread().stackTrace.joinToString("|")
        Log.d(
            ReceiptInfoService.TAG,
            "Retry network operation ($stackTrace): delay=$delay retryCount=$retryCount maxRetries=$maxRetries retryDelayMillis=$retryDelayMillis. Result=$result"
        )
        delay(delay.toLong())
        result = this.invoke()
    }
    return result
}
