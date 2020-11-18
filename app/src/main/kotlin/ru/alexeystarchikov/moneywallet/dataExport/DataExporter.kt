package ru.alexeystarchikov.moneywallet.dataExport

import java.io.OutputStream
import java.util.*

interface DataExporter {
    fun exportAllAccounts(startDate: Date, endDate: Date, outputStream: OutputStream)
    fun exportSingleAccount(startDate: Date, endDate: Date, accountId: Int, outputStream: OutputStream)
}
