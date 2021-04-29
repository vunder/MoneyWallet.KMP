package ru.alexeystarchikov.moneywallet.services

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.core.SingleEmitter
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okio.Buffer
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError

class LoginException(cause: Throwable?) : Throwable(cause)
class TicketException(cause: Throwable?) : Throwable(cause)
class DetailsException(cause: Throwable?) : Throwable(cause)

// http://leftjoin.ru/all/sobiraem-dannye-s-chekov-gipermarketov-na-python/
// http://leftjoin.ru/all/nalog-ru-client/
// https://github.com/valiotti/get-receipts
@ExperimentalSerializationApi
class ReceiptInfoService {
    @Serializable
    class LoginData internal constructor(val inn: String, val password: String) {
        val client_secret = "IyvrAbKt9h/8p6a7QPh8gpkXYQ4="
    }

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
        var taxationType = 0
        var items: Array<ReceiptItem> = emptyArray()

        @Transient
        var skipError = false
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

    interface FNSApi {
        @POST("/v2/mobile/users/lkfl/auth")
        @Headers("device-id: Android", "device-os: Android")
        fun login(@Body data: LoginData?): Call<SessionInfo?>

        @POST("/v2/ticket")
        @Headers("device-id: Android", "device-os: Android")
        fun getTicket(@Header("sessionId") sessionId: String?, @Body qr: QRInfo?): Call<ReceiptInfo?>

        @GET("/v2/tickets/{ticket}")
        @Headers("device-id: Android", "device-os: Android")
        fun getReceipt(@Header("sessionId") sessionId: String?, @Path("ticket") ticket: String?): Call<RootObject?>
    }

    private val mApi: FNSApi

    fun login(login: String, password: String): Single<String> {
        val data = LoginData(login, password)
        return Single.create { s: SingleEmitter<String> ->
            mApi.login(data).enqueue(object : Callback<SessionInfo?> {
                override fun onResponse(call: Call<SessionInfo?>, response: Response<SessionInfo?>) {
                    s.onSuccess(response.body()?.sessionId ?: "")
                }

                override fun onFailure(call: Call<SessionInfo?>, t: Throwable) {
                    s.onError(LoginException(t))
                }
            })
        }
    }

    fun getTicket(sessionId: String?, qr: String): Single<String> {
        return Single.create { s: SingleEmitter<String> ->
            mApi.getTicket(sessionId, QRInfo(qr))
                    .enqueue(object : Callback<ReceiptInfo?> {
                        override fun onResponse(call: Call<ReceiptInfo?>, response: Response<ReceiptInfo?>) {
                            s.onSuccess(response.body()?.id ?: "")
                        }

                        override fun onFailure(call: Call<ReceiptInfo?>, t: Throwable) {
                            s.onError(TicketException(t))
                        }
                    })
        }
    }

    fun getReceipt(sessionId: String?, ticket: String?): Single<Receipt?> {
        return Single.create { s: SingleEmitter<Receipt?> ->
            Log.d(TAG, "sending getReceipt request")
            mApi.getReceipt(sessionId, ticket)
                    .enqueue(object : Callback<RootObject?> {
                        override fun onResponse(call: Call<RootObject?>, response: Response<RootObject?>) {
                            if (response.body() != null) {
                                val receipt: Receipt?
                                if (response.body()?.ticket?.document?.receipt != null) {
                                    receipt = response.body()!!.ticket!!.document!!.receipt
                                    val sign = if (receipt!!.taxationType == 1) -1 else 1
                                    receipt.totalSum /= 100.0 * sign
                                    receipt.cashTotalSum /= 100.0 * sign
                                    receipt.ecashTotalSum /= 100.0 * sign
                                    for (item in receipt.items) {
                                        item.price /= 100.0 * sign
                                        item.sum /= 100.0 * sign
                                    }
                                    s.onSuccess(receipt)
                                } else {
//                                    val attachments: MutableList<ErrorAttachmentLog> = ArrayList()
//                                    if (response.errorBody() != null) {
//                                        try {
//                                            attachments.add(ErrorAttachmentLog.attachmentWithText(response.errorBody()!!.toString(), "errorBody.txt"))
//                                        } catch (ignored: IOException) {
//                                        }
//                                    }
//                                    logError(response.raw(), "getReceipt: null body (some part)", *attachments.toTypedArray())
                                    s.onError(Throwable())
                                }
                            } else {
                                logError(response.raw(), "getReceipt: null body")
                                s.onError(Throwable())
                            }
                        }

                        override fun onFailure(call: Call<RootObject?>, t: Throwable) {
                            s.onError(DetailsException(t))
                        }
                    })
        }
    }

    companion object {
        private val TAG = ReceiptInfoService::class.java.simpleName
        private const val BASE_URL = "https://irkkt-mobile.nalog.ru:8888/"
//        private const val DATE_FORMAT = "yyyy-MM-dd'T'HH:mm"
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
                        val requestJson = buffer.readUtf8()
                        val respCopy = response.newBuilder().build()
                        buffer.clear()
                        val responseJson = respCopy.body?.toString()
                        logError(response, "ReceiptInfoService -> Interceptor", ErrorAttachmentLog.attachmentWithText(requestJson, "request.json"), ErrorAttachmentLog.attachmentWithText(responseJson, "response.json"))
                    }
                    response
                }
                .build()
        val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }.asConverterFactory("application/json".toMediaType()))
                .addCallAdapterFactory(RxJava3CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build()
        mApi = retrofit.create(FNSApi::class.java)
    }
}
