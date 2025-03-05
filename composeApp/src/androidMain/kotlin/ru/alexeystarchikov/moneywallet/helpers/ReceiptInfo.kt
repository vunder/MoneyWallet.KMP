package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import kotlinx.datetime.LocalDateTime

sealed class ReceiptInfo(
    val qr: String = "",
    var fn: String = "",
    var fd: String = "",
    var fpd: String = "",
    var type: Int = 0,
    var date: LocalDateTime = currentLocalDateTime(),
    var amount: Double = 0.0
) {
    class Success(
        qr: String = "",
        fn: String = "",
        fd: String = "",
        fpd: String = "",
        type: Int = 0,
        date: LocalDateTime = currentLocalDateTime(),
        amount: Double = 0.0
    ) : ReceiptInfo(qr, fn, fd, fpd, type, date, amount)

    class Error(private val errorId: Int, private val errorParameter: String? = null) : ReceiptInfo() {
        fun getError(context: Context): String =
            context.getString(errorId, errorParameter)
    }
}
