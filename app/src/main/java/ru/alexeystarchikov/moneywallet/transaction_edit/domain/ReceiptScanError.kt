package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService

sealed class ReceiptScanStatus {
    data object GettingSplits : ReceiptScanStatus()
    data class ReceiptError(val error: ReceiptInfo.Error) : ReceiptScanStatus()
    data object LoginDataError : ReceiptScanStatus()
    data class SignInError(val error: ReceiptInfoService.NetworkResult.Error) : ReceiptScanStatus()
    data class GettingTicketError(val error: ReceiptInfoService.NetworkResult.Error) : ReceiptScanStatus()
    data object ReceiptNotFoundError : ReceiptScanStatus()
    data class GettingReceiptError(val error: ReceiptInfoService.NetworkResult.Error) : ReceiptScanStatus()
    data object ReceiptNoDataError : ReceiptScanStatus()
    data class Error(val error: ReceiptInfoService.NetworkResult.Error) : ReceiptScanStatus()
}