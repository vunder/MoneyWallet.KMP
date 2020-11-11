package ru.alexeystarchikov.moneywallet.DataExport

import java.io.OutputStream
import java.util.*

interface DataExporter {
    fun exportAllAccounts(startDate: Date?, endDate: Date?, outputStream: OutputStream?)
    fun exportSingleAccount(startDate: Date?, endDate: Date?, accountId: Int, outputStream: OutputStream?)
}
