package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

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

    class Error(private val errorId: StringResource, private val errorParameter: String = "") :
        ReceiptInfo() {
        suspend fun getError(): String = getString(errorId, errorParameter)

        @Composable
        fun getErrorComposable(): String = stringResource(errorId, errorParameter)
    }
}
