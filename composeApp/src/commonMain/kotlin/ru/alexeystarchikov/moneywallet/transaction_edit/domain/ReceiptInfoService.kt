package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import kotlinx.coroutines.delay
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt.Receipt
import ru.alexeystarchikov.moneywallet.Log
import kotlin.time.Duration.Companion.milliseconds

interface ReceiptInfoService {
    suspend fun login(login: String, password: String): NetworkResult<String>
    suspend fun getTicket(sessionId: String, qr: String): NetworkResult<String>
    suspend fun getReceipt(sessionId: String, ticket: String): NetworkResult<Receipt>
}

suspend fun <T> (suspend () -> NetworkResult<T>).retry(
    maxRetries: Int,
    retryDelayMillis: Int = 1000
): NetworkResult<T> {
    var retryCount = 0
    var result = this.invoke()
    while (result is NetworkResult.Error && retryCount++ < maxRetries) {
//        val delay = retryDelayMillis * 2.0.pow(retryCount - 1.0) // retryDelayMillis * 2^x
//        val delay = retryDelayMillis * retryCount // retryDelayMillis * x
        val delay = retryDelayMillis
        // TODO: get StackTrace
        val stackTrace = "(without stackTrace)"//Thread.currentThread().stackTrace.joinToString("|")
        Log.d(
            "ReceiptInfoService",
            "Retry network operation ($stackTrace): delay=$delay retryCount=$retryCount maxRetries=$maxRetries retryDelayMillis=$retryDelayMillis. Result=$result"
        )
        delay(delay.milliseconds)
        result = this.invoke()
    }
    return result
}
