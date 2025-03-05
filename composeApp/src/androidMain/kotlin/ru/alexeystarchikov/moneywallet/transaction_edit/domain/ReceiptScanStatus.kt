package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo

sealed class ReceiptScanStatus {
    data object None : ReceiptScanStatus()
    data object GettingSplits : ReceiptScanStatus()
    data class ReceiptError(val error: ReceiptInfo.Error) : ReceiptScanStatus()
    data object LoginDataError : ReceiptScanStatus()
    data class SignInError(val error: NetworkResult.Error) : ReceiptScanStatus()
    data class GettingTicketError(val error: NetworkResult.Error) : ReceiptScanStatus()
    data object ReceiptNotFoundError : ReceiptScanStatus()
    data class GettingReceiptError(val error: NetworkResult.Error) : ReceiptScanStatus()
    data object ReceiptNoDataError : ReceiptScanStatus()
    data object NOP : ReceiptScanStatus()
}