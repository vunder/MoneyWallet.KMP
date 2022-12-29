package ru.alexeystarchikov.moneywallet.dataExport

import android.content.Context
import kotlinx.coroutines.Job
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.*
import java.io.IOException
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.Writer
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern

class CsvDataExporter(context: Context, private val database: MoneyWalletDatabase) : DataExporter {
    private val fieldsOrder: Map<ExportField, Boolean> = ExportField.getFieldsOrder(context)
    private val accountNames: MutableMap<UUID, String?> = HashMap()
    private val categoryNames: MutableMap<UUID, String?> = HashMap()
    private val projectNames: MutableMap<UUID, String?> = HashMap()
    private val receiverNames: MutableMap<UUID, String?> = HashMap()
    private val regEx = Pattern.compile("[,\"\\r\\n]")
    private var dateFormat: String = PreferencesHelper.getExportDateFormat(context)
    private var decimalSeparator: String = PreferencesHelper.getExportDecimalSeparator(context)
    private var groupSeparator: String = PreferencesHelper.getExportGroupSeparator(context)

    override fun exportAllAccounts(
        startDate: Date,
        endDate: Date,
        outputStream: OutputStream,
        job: Job
    ) {
        try {
            OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
                exportTransactions(
                    writer,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                    arrayOf(
                        DateTypeConverter.toString(startDate),
                        DateTypeConverter.toString(endDate)
                    ),
                    job
                )
                writer.flush()
            }
        } catch (e: Exception) {
            CrashesHelper.logError(e, "CsvDataExporter.exportAllAccounts")
        }
    }

    override fun exportSingleAccount(
        startDate: Date,
        endDate: Date,
        accountId: UUID,
        outputStream: OutputStream,
        job: Job
    ) {
        try {
            OutputStreamWriter(outputStream).use { writer ->
                exportTransactions(
                    writer,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                    arrayOf(
                        DateTypeConverter.toString(startDate),
                        DateTypeConverter.toString(endDate),
                        accountId.asString()
                    ),
                    job
                )
                writer.flush()
            }
        } catch (e: Exception) {
            CrashesHelper.logError(e, "CsvDataExporter.exportSingleAccount")
        }
    }

    private fun exportTransactions(
        writer: Writer,
        sqlQuery: String,
        queryParameter: Array<Any>,
        job: Job
    ) {
        val count =
            database.query(String.format("SELECT COUNT(*) FROM (%s)", sqlQuery), queryParameter)
                .use { cursor ->
                    if (cursor.moveToNext()) cursor.getInt(0) else 0
                }
        if (count <= 0) return
        var fieldsCount = 0
        for ((_, value) in fieldsOrder) {
            if (value) ++fieldsCount
        }
        try {
            var i = 0
            for ((key, value) in fieldsOrder) {
                if (value) writer.append(key.toString())
                if (i++ < fieldsCount - 1 && value) writer.append(",")
            }
            writer.append("\r\n")
        } catch (ignored: IOException) {
        }

        val sdf = SimpleDateFormat("$dateFormat HH:mm:ss", Locale.getDefault())
        val symbols = DecimalFormatSymbols(Locale.getDefault())
        symbols.decimalSeparator = decimalSeparator.firstOrNull() ?: Char.MIN_VALUE
        symbols.groupingSeparator = groupSeparator.firstOrNull() ?: Char.MIN_VALUE
        val decimalFormat = DecimalFormat(DecimalFormat().toPattern(), symbols)
        database.query(sqlQuery, queryParameter).use { cursor ->
            while (cursor.moveToNext() && job.isActive) {
                if (cursor.isNull(0)) continue
                try {
                    var fieldIndex = 0
                    for (field in fieldsOrder.keys) {
                        val visibility = fieldsOrder[field]
                        if (visibility == null || !visibility) {
                            ++fieldIndex
                            continue
                        }
                        when (field) {
                            ExportField.Account -> writer.append(
                                quoteText(
                                    resolveAccount(
                                        cursor.getUUID(cursor.getColumnIndex("AccountAccountID"))
                                    )
                                )
                            )
                            ExportField.Date -> {
                                val date =
                                    DateTypeConverter.toDate(
                                        cursor.getString(
                                            cursor.getColumnIndex(
                                                "Date"
                                            )
                                        )
                                    )
                                writer.append(quoteText(sdf.format(date)))
                            }
                            ExportField.Number -> writer.append(
                                quoteText(
                                    cursor.getString(cursor.getColumnIndex("Number"))
                                )
                            )
                            ExportField.Category -> {
                                var colIndex = cursor.getColumnIndex("CategoryCategoryID")
                                val categoryId = cursor.getUUID(colIndex)
                                colIndex = cursor.getColumnIndex("OtherTransactionTransactionID")
                                val otherId = cursor.getUUID(colIndex)
                                writer.append(
                                    quoteText(
                                        resolveCategory(
                                            categoryId,
                                            otherId
                                        )
                                    )
                                )
                            }
                            ExportField.Receiver -> {
                                val colIndex = cursor.getColumnIndex("ReceiverReceiverID")
                                if (!cursor.isNull(colIndex)) writer.append(
                                    quoteText(
                                        resolveReceiver(
                                            cursor.getUUID(colIndex)
                                        )
                                    )
                                )
                            }
                            ExportField.Project -> {
                                val colIndex = cursor.getColumnIndex("ProjectProjectID")
                                if (!cursor.isNull(colIndex)) writer.append(
                                    quoteText(
                                        resolveProject(
                                            cursor.getUUID(colIndex)
                                        )
                                    )
                                )
                            }
                            ExportField.Amount -> writer.append(
                                quoteText(
                                    decimalFormat.format(
                                        cursor.getDouble(
                                            cursor.getColumnIndex("Amount")
                                        )
                                    )
                                )
                            )
                            ExportField.Confirmation -> {
                                val colIndex = cursor.getColumnIndex("IsConfirmed")
                                if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0) writer.append(
                                    quoteText("X")
                                )
                            }
                            ExportField.Notes -> writer.append(
                                quoteText(
                                    cursor.getString(cursor.getColumnIndex("Memo"))
                                )
                            )
                            ExportField.Tags -> if (cursor.getInt(cursor.getColumnIndex("TagsCount")) > 0) {
                                writer.append(
                                    quoteText(
                                        database.tagDao.getTags(cursor.getUUID(0)!!)
                                            .joinToString(",")
                                    )
                                )
                            }
                            ExportField.Location -> if (!cursor.isNull(cursor.getColumnIndex("Latitude"))) {
                                writer.append(
                                    quoteText(
                                        cursor.getString(cursor.getColumnIndex("Latitude"))
                                                + ";"
                                                + cursor.getString(cursor.getColumnIndex("Longitude"))
                                                + ";"
                                                + cursor.getString(cursor.getColumnIndex("Accuracy"))
                                    )
                                )
                            }
                        }
                        if (fieldIndex++ < fieldsCount - 1) writer.append(",")
                    }
                    writer.append("\r\n")
                    if (cursor.getInt(cursor.getColumnIndex("HasSplits")) > 0) {
                        val transactionId = cursor.getString(cursor.getColumnIndex("TransactionID"))
                        database.query(
                            "SELECT * FROM Split WHERE ParentTransactionTransactionID=?",
                            arrayOf(transactionId)
                        ).use { splitCursor ->
                            while (splitCursor.moveToNext()) {
                                fieldIndex = 0
                                for (field in fieldsOrder.keys) {
                                    val visibility = fieldsOrder[field]
                                    if (visibility == null || !visibility) {
                                        ++fieldIndex
                                        continue
                                    }
                                    when (field) {
                                        ExportField.Account, ExportField.Date, ExportField.Receiver, ExportField.Number, ExportField.Confirmation, ExportField.Tags, ExportField.Location -> {
                                        }
                                        ExportField.Category -> {
                                            val colIndex =
                                                splitCursor.getColumnIndex("CategoryCategoryID")
                                            val categoryId = splitCursor.getUUID(colIndex)
                                            writer.append(
                                                quoteText(
                                                    resolveCategory(
                                                        categoryId,
                                                        null
                                                    )
                                                )
                                            )
                                        }
                                        ExportField.Project -> {
                                            val colIndex =
                                                splitCursor.getColumnIndex("ProjectProjectID")
                                            if (!splitCursor.isNull(colIndex)) writer.append(
                                                quoteText(
                                                    resolveProject(splitCursor.getUUID(colIndex))
                                                )
                                            )
                                        }
                                        ExportField.Amount -> writer.append(
                                            quoteText(
                                                splitCursor.getDouble(
                                                    splitCursor.getColumnIndex("Amount")
                                                ).toString()
                                            )
                                        )
                                        ExportField.Notes -> writer.append(
                                            quoteText(
                                                splitCursor.getString(splitCursor.getColumnIndex("Memo"))
                                            )
                                        )
                                    }
                                    if (fieldIndex++ < fieldsCount - 1) writer.append(",")
                                }
                                writer.append("\r\n")
                            }
                        }
                    }
                } catch (ignored: IOException) {
                }
            }
        }
    }

    private fun quoteText(text: String?): String {
        if (text.isNullOrBlank()) return ""
        return if (regEx.matcher(text).find()) String.format(
            "\"%s\"",
            text.replace("\"", "\"\"")
        ) else text
    }

    private fun resolveAccount(accountId: UUID?): String? {
        if (accountId == null) return ""
        if (!accountNames.containsKey(accountId)) {
            val account: Account? = database.accountDao[accountId]
            accountNames[accountId] = account?.name
                ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private fun resolveProject(projectId: UUID?): String? {
        if (projectId == null) return ""
        if (!projectNames.containsKey(projectId)) {
            val project: Project? = database.projectDao[projectId]
            projectNames[projectId] = project?.fullName
                ?: "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private fun resolveCategory(categoryId: UUID?, otherTransactionId: UUID?): String? {
        if (categoryId == null && otherTransactionId == null) return ""
        return if (categoryId != null) {
            if (!categoryNames.containsKey(categoryId)) {
                val category: Category? = database.categoryDao[categoryId]
                categoryNames[categoryId] = category?.fullName
                    ?: "(category with id $categoryId does not exists)"
            }
            categoryNames[categoryId]
        } else {
            val transaction = database.transactionDao[otherTransactionId!!]
            if (transaction != null) {
                "[" + resolveAccount(transaction.accountId) + "]"
            } else {
                "(other transaction with id $otherTransactionId does not exists)"
            }
        }
    }

    private fun resolveReceiver(receiverId: UUID?): String? {
        if (receiverId == null) return ""
        if (!receiverNames.containsKey(receiverId)) {
            val receiver: Receiver? = database.receiverDao[receiverId]
            receiverNames[receiverId] = receiver?.name
                ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }

}
