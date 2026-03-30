package ru.alexeystarchikov.moneywallet.transaction_edit.application

import io.ktor.client.HttpClient
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory

class ReceiptInfoServiceFactoryImpl(
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : ReceiptInfoServiceFactory {
    override fun create(): ReceiptInfoService = ReceiptInfoServiceImpl(client, crashLogger)
}
