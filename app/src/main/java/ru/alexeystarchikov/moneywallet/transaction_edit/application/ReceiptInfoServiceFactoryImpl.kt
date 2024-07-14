package ru.alexeystarchikov.moneywallet.transaction_edit.application

import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory

class ReceiptInfoServiceFactoryImpl: ReceiptInfoServiceFactory {
    override fun create(): ReceiptInfoService = ReceiptInfoServiceImpl()
}