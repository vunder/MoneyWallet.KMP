package ru.alexeystarchikov.moneywallet.transaction_edit.application

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.receipt_error_no_receipt_value
import moneywallet.composeapp.generated.resources.receipt_error_no_receipt_yet
import moneywallet.composeapp.generated.resources.receipt_no_data_message
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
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
class ReceiptInfoServiceImpl(
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : ReceiptInfoService {
    private val BASE_URL = "https://irkkt-mobile.nalog.ru:8888/"
    private val AUTH = "${BASE_URL}v2/mobile/users/lkfl/auth"
    private val RECEIPT = "${BASE_URL}v2/ticket"
    private val TICKET = "${BASE_URL}v2/tickets/"

    override suspend fun login(login: String, password: String): NetworkResult<String> =
        try {
            Log.d(TAG, "Logging into service")
            val data = LoginData(
                login,
                password,
                BuildKonfig.FnsClientSecret
            )
            val response = client.post(AUTH) {
                headers.append("device-id", "Android")
                headers.append("device-os", "Android")
                contentType(ContentType.Application.Json)
                setBody(data)
            }
            if (!response.status.isSuccess()) {
                crashLogger.logError(response, "ReceiptInfoService.login(bad response)")
                NetworkResult.Error(Throwable(response.bodyAsText()))
            } else {
                val session = response.body<SessionInfo>()
                Log.d(TAG, "Logged into service: ${session.sessionId?.substring(0, 5)} ...")
                if (session.sessionId.isNullOrBlank())
                    NetworkResult.Error()
                else
                    NetworkResult.Success(session.sessionId ?: "")
            }
        } catch (error: Throwable) {
            crashLogger.logError(error, "ReceiptInfoServiceImpl.login")
            NetworkResult.Error(error)
        }

    override suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String> =
        try {
            Log.d(TAG, "Getting ticket qr=$qr")
            val response = client.post(RECEIPT) {
                headers.append("device-id", "Android")
                headers.append("device-os", "Android")
                headers.append("sessionId", sessionId)
                contentType(ContentType.Application.Json)
                setBody(QRInfo(qr))
            }
            if (!response.status.isSuccess()) {
                crashLogger.logError(response, "ReceiptInfoService.getTicket(bad response)")
            }
            val receiptInfo = response.body<ReceiptInfo>()

            Log.d(
                TAG,
                "Got ticket: id=${
                    receiptInfo.id?.substring(0, 5)
                } kind=${receiptInfo.kind} status=${receiptInfo.status}"
            )
            if (receiptInfo.status == 3)
                NetworkResult.Error(messageId = Res.string.receipt_error_no_receipt_yet)
            else
                NetworkResult.Success(receiptInfo.id ?: "")
        } catch (error: Throwable) {
            crashLogger.logError(error, "ReceiptInfoServiceImpl.getTicket")
            NetworkResult.Error(error)
        }

    override suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt> =
        try {
            Log.d(TAG, "Getting receipt")
            val response = client.get(TICKET) {
                url {
                    appendPathSegments(ticket)
                }
                headers.append("device-id", "Android")
                headers.append("device-os", "Android")
                headers.append("sessionId", sessionId)
            }
            if (!response.status.isSuccess()) {
                crashLogger.logError(response, "ReceiptInfoService.getReceipt(bad response)")
            }
            val root = response.body<RootObject>()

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
                NetworkResult.Error(messageId = Res.string.receipt_no_data_message)
            } else {
                NetworkResult.Error(messageId = Res.string.receipt_error_no_receipt_value)
            }
        } catch (error: Throwable) {
            crashLogger.logError(error, "ReceiptInfoServiceImpl.getReceipt")
            NetworkResult.Error(error)
        }

    companion object {
        const val TAG: String = "ReceiptInfoService"
    }
}
