package ru.alexeystarchikov.moneywallet.dataExport

import androidx.core.database.getStringOrNull
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.io.OutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class CsvDataExporter(
    private val fieldsOrder: Map<ExportField, Boolean>,
    private val dateFormat: String,
    private val decimalSeparator: String,
    private val groupSeparator: String,
    private val database: MoneyWalletDatabase
) : DataExporter {
    private val accountNames: MutableMap<Uuid, String?> = HashMap()
    private val categoryNames: MutableMap<Uuid, String?> = HashMap()
    private val projectNames: MutableMap<Uuid, String?> = HashMap()
    private val receiverNames: MutableMap<Uuid, String?> = HashMap()

    override fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        outputStream: OutputStream,
        job: Job
    ) {
        exportTransactions(
            outputStream,
            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
            arrayOf(
                DateTypeConverter.toString(startDate),
                DateTypeConverter.toString(endDate)
            ),
            job
        )
    }

    override fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        outputStream: OutputStream,
        job: Job
    ) {
        exportTransactions(
            outputStream,
            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
            arrayOf(
                DateTypeConverter.toString(startDate),
                DateTypeConverter.toString(endDate),
                accountId.asString()
            ),
            job
        )
    }

    private fun exportTransactions(
        outputStream: OutputStream,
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
        csvWriter().open(outputStream) {
            writeRow(fieldsOrder.filter { it.value }.map { it.key.toString() })

            val sdf = try {
                SimpleDateFormat("$dateFormat HH:mm:ss", Locale.getDefault())
            } catch (ex: Throwable) {
                CrashesHelper.logError(
                    ex,
                    "CsvDataExporter.SimpleDateFormat",
                    mutableMapOf("dateFormat" to dateFormat)
                )
                SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
            }
            val symbols = DecimalFormatSymbols(Locale.getDefault())
            symbols.decimalSeparator = decimalSeparator.firstOrNull() ?: Char.MIN_VALUE
            symbols.groupingSeparator = groupSeparator.firstOrNull() ?: Char.MIN_VALUE
            val decimalFormat = DecimalFormat(DecimalFormat().toPattern(), symbols)
            val row = mutableMapOf<String, String?>()
            fieldsOrder.filter { it.value }.forEach {
                row[it.key.toString()] = null
            }
            database.query(sqlQuery, queryParameter).use { cursor ->
                while (cursor.moveToNext() && job.isActive) {
                    if (cursor.isNull(0)) continue
                    for (field in fieldsOrder.keys) {
                        val visibility = fieldsOrder[field]
                        if (visibility == null || !visibility) {
                            continue
                        }

                        when (field) {
                            ExportField.Account -> row[field.toString()] = resolveAccount(
                                cursor.getUUID(cursor.getColumnIndex("AccountAccountID"))
                            )

                            ExportField.Date -> {
                                val date =
                                    DateTypeConverter.toDate(
                                        cursor.getString(cursor.getColumnIndexOrThrow("Date"))
                                    )
                                row[field.toString()] = sdf.format(date.toDate())
                            }

                            ExportField.Number -> row[field.toString()] =
                                cursor.getStringOrNull(cursor.getColumnIndexOrThrow("Number"))

                            ExportField.Category -> {
                                var colIndex = cursor.getColumnIndex("CategoryCategoryID")
                                val categoryId = cursor.getUUID(colIndex)
                                colIndex =
                                    cursor.getColumnIndex("OtherTransactionTransactionID")
                                val otherId = cursor.getUUID(colIndex)
                                row[field.toString()] = resolveCategory(
                                    categoryId,
                                    otherId
                                )
                            }

                            ExportField.Receiver -> {
                                val colIndex = cursor.getColumnIndex("ReceiverReceiverID")
                                if (!cursor.isNull(colIndex))
                                    row[field.toString()] =
                                        resolveReceiver(cursor.getUUID(colIndex))
                            }

                            ExportField.Project -> {
                                val colIndex = cursor.getColumnIndex("ProjectProjectID")
                                if (!cursor.isNull(colIndex))
                                    row[field.toString()] =
                                        resolveProject(cursor.getUUID(colIndex))
                            }

                            ExportField.Amount -> row[field.toString()] =
                                decimalFormat.format(cursor.getDouble(cursor.getColumnIndexOrThrow("Amount")))

                            ExportField.Confirmation -> {
                                val colIndex = cursor.getColumnIndex("IsConfirmed")
                                if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0)
                                    row[field.toString()] = "X"
                            }

                            ExportField.Notes -> row[field.toString()] =
                                cursor.getStringOrNull(cursor.getColumnIndexOrThrow("Memo"))

                            ExportField.Contact -> row[field.toString()] =
                                cursor.getStringOrNull(cursor.getColumnIndexOrThrow("Contact"))

                            ExportField.Tags -> if (cursor.getInt(cursor.getColumnIndexOrThrow("TagsCount")) > 0) {
                                row[field.toString()] =
                                    database.tagDao.getTags(cursor.getUUID(0)!!)
                                        .joinToString(",")
                            }

                            ExportField.Location -> if (!cursor.isNull(
                                    cursor.getColumnIndexOrThrow(
                                        "Latitude"
                                    )
                                )
                            ) {
                                row[field.toString()] =
                                    cursor.getString(cursor.getColumnIndexOrThrow("Latitude")) + ";" +
                                            cursor.getString(cursor.getColumnIndexOrThrow("Longitude")) + ";" +
                                            cursor.getString(cursor.getColumnIndexOrThrow("Accuracy"))
                            }
                        }
                    }
                    writeRow(row.values.toList())
                    row.forEach { row[it.key] = null }

                    if (cursor.getInt(cursor.getColumnIndexOrThrow("HasSplits")) > 0) {
                        val transactionId =
                            cursor.getString(cursor.getColumnIndexOrThrow("TransactionID"))
                        database.query(
                            "SELECT * FROM Split WHERE ParentTransactionTransactionID=?",
                            arrayOf(transactionId)
                        ).use { splitCursor ->
                            while (splitCursor.moveToNext()) {
                                for (field in fieldsOrder.keys) {
                                    val visibility = fieldsOrder[field]
                                    if (visibility == null || !visibility) {
                                        continue
                                    }

                                    when (field) {
                                        ExportField.Category -> {
                                            val colIndex =
                                                splitCursor.getColumnIndex("CategoryCategoryID")
                                            val categoryId = splitCursor.getUUID(colIndex)
                                            row[field.toString()] = resolveCategory(
                                                categoryId,
                                                null
                                            )
                                        }

                                        ExportField.Project -> {
                                            val colIndex =
                                                splitCursor.getColumnIndex("ProjectProjectID")
                                            if (!splitCursor.isNull(colIndex))
                                                row[field.toString()] =
                                                    resolveProject(splitCursor.getUUID(colIndex))
                                        }

                                        ExportField.Amount -> row[field.toString()] =
                                            decimalFormat.format(
                                                splitCursor.getDouble(
                                                    splitCursor.getColumnIndexOrThrow("Amount")
                                                )
                                            )

                                        ExportField.Notes -> row[field.toString()] =
                                            splitCursor.getStringOrNull(
                                                splitCursor.getColumnIndexOrThrow("Memo")
                                            )

                                        else -> {}
                                    }
                                }
                                writeRow(row.values.toList())
                                row.forEach { row[it.key] = null }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun resolveAccount(accountId: Uuid?): String? {
        if (accountId == null) return ""
        if (!accountNames.containsKey(accountId)) {
            val account: Account? = database.accountDao[accountId]
            accountNames[accountId] = account?.name
                ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private fun resolveProject(projectId: Uuid?): String? {
        if (projectId == null) return ""
        if (!projectNames.containsKey(projectId)) {
            val project: Project? = database.projectDao[projectId]
            projectNames[projectId] = project?.fullName
                ?: "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private fun resolveCategory(categoryId: Uuid?, otherTransactionId: Uuid?): String? {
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

    private fun resolveReceiver(receiverId: Uuid?): String? {
        if (receiverId == null) return ""
        if (!receiverNames.containsKey(receiverId)) {
            val receiver: Receiver? = database.receiverDao[receiverId]
            receiverNames[receiverId] = receiver?.name
                ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }

}
