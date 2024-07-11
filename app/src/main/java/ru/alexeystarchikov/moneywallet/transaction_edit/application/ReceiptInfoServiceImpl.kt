package ru.alexeystarchikov.moneywallet.transaction_edit.application

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.readString
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.LoginData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.QRInfo
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.Receipt
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.ReceiptInfo
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.RootObject
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.SessionInfo

// https://leftjoin.ru/all/sobiraem-dannye-s-chekov-gipermarketov-na-python/
// https://leftjoin.ru/all/nalog-ru-client/
// https://github.com/valiotti/get-receipts
// Описание данных: https://ofd.ru/razrabotchikam/cheki-i-kkt
// https://github.com/valiotti/get-receipts
class ReceiptInfoServiceImpl: ReceiptInfoService {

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

    override suspend fun login(login: String, password: String): NetworkResult<String> =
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

    override suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String> =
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

    override suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt> =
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
                    logError(response, "ReceiptInfoService -> Interceptor")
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
        const val TAG: String = "ReceiptInfoService"
    }
}
