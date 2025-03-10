package ru.alexeystarchikov.moneywallet.dataExport

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.map
import androidx.room.RoomRawQuery
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.take
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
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
import kotlin.uuid.Uuid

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

    override suspend fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        outputStream: OutputStream,
        job: Job
    ) {
        exportTransactions(
            outputStream,
            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS HasTags, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
            DateTypeConverter.toString(startDate),
            DateTypeConverter.toString(endDate),
            null,
            job
        )
    }

    override suspend fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        outputStream: OutputStream,
        job: Job
    ) {
        exportTransactions(
            outputStream,
            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
            DateTypeConverter.toString(startDate),
            DateTypeConverter.toString(endDate),
            accountId.asString(),
            job
        )
    }

    private suspend fun exportTransactions(
        outputStream: OutputStream,
        sqlQuery: String,
        dateStart: String,
        dateEnd: String,
        accountId: String?,
        job: Job
    ) {
        var fieldsCount = 0
        for ((_, value) in fieldsOrder) {
            if (value) ++fieldsCount
        }
        val sdf = try {
            SimpleDateFormat("$dateFormat HH:mm:ss", Locale.getDefault())
        } catch (ex: Throwable) {
            // TODO: fix crash logging
//            CrashesHelper.logError(
//                ex,
//                "CsvDataExporter.SimpleDateFormat",
//                mutableMapOf("dateFormat" to dateFormat)
//            )
        }
        val symbols = DecimalFormatSymbols(Locale.getDefault())
        symbols.decimalSeparator = decimalSeparator.firstOrNull() ?: Char.MIN_VALUE
        symbols.groupingSeparator = groupSeparator.firstOrNull() ?: Char.MIN_VALUE
        val decimalFormat = DecimalFormat(DecimalFormat().toPattern(), symbols)

        csvWriter().open(outputStream) {
            writeRow(fieldsOrder.filter { it.value }.map { it.key.toString() })
        }

        val factory = database.transactionDao.getExportTransactions(RoomRawQuery(sqlQuery) {
            it.bindText(1, dateStart)
            it.bindText(2, dateEnd)
            if (accountId != null)
                it.bindText(3, accountId)
        }).asPagingSourceFactory()
        val config = PagingConfig(
            enablePlaceholders = false,
            prefetchDistance = 50,
            pageSize = 25,
            initialLoadSize = 50,
            maxSize = 200 // Must be at least pageSize + 2*prefetchDist
        )
        Pager(config = config, pagingSourceFactory = factory)
            .flow
            .take(1)
            .map {
                it.map { pagedData ->
                }
            }
            .onCompletion { }
            .first()


        val row = mutableMapOf<String, String?>()
        fieldsOrder.filter { it.value }.forEach {
            row[it.key.toString()] = null
        }

        //TODO: Fix CSV export

//                        for (field in fieldsOrder.keys) {
//                            val visibility = fieldsOrder[field]
//                            if (visibility == null || !visibility) {
//                                continue
//                            }
//
//                            when (field) {
//                                ExportField.Account -> row[field.toString()] = item.accountName
//
//                                ExportField.Date -> row[field.toString()] = sdf.format(item.transaction.date.toDate())
//
//                                ExportField.Number -> row[field.toString()] = item.transaction.number
//
//                                ExportField.Category -> {
//                                    var colIndex = cursor.getColumnIndex("CategoryCategoryID")
//                                    val categoryId = cursor.getUUID(colIndex)
//                                    colIndex =
//                                        cursor.getColumnIndex("OtherTransactionTransactionID")
//                                    val otherId = cursor.getUUID(colIndex)
//                                    row[field.toString()] = resolveCategory(
//                                        categoryId,
//                                        otherId
//                                    )
//                                }
//
//                                ExportField.Receiver -> {
//                                    if (item.receiverName != null)
//                                        row[field.toString()] = item.receiverName
//                                }
//
//                                ExportField.Project -> {
//                                    if (item.projectName != null)
//                                        row[field.toString()] = item.projectName
//                                }
//
//                                ExportField.Amount -> row[field.toString()] = decimalFormat.format(item.transaction.amount)
//
//                                ExportField.Confirmation -> {
//                                    if (item.transaction.isConfirmed)
//                                        row[field.toString()] = "X"
//                                }
//
//                                ExportField.Notes -> row[field.toString()] = item.transaction.memo
//
//                                ExportField.Contact -> row[field.toString()] =item.transaction.contact
//
//                                ExportField.Tags -> if (cursor.getInt(cursor.getColumnIndexOrThrow("TagsCount")) > 0) {
//                                    row[field.toString()] =
//                                        database.tagDao.getTags(cursor.getUUID(0)!!)
//                                            .joinToString(",")
//                                }
//
//                                ExportField.Location -> if (!cursor.isNull(
//                                        cursor.getColumnIndexOrThrow(
//                                            "Latitude"
//                                        )
//                                    )
//                                ) {
//                                    row[field.toString()] =
//                                        cursor.getString(cursor.getColumnIndexOrThrow("Latitude")) + ";" +
//                                                cursor.getString(cursor.getColumnIndexOrThrow("Longitude")) + ";" +
//                                                cursor.getString(cursor.getColumnIndexOrThrow("Accuracy"))
//                                }
//                            }
//                        }
//                        writeRow(row.values.toList())
//                        row.forEach { row[it.key] = null }
//
//                        if (cursor.getInt(cursor.getColumnIndexOrThrow("HasSplits")) > 0) {
//                            val transactionId =
//                                cursor.getString(cursor.getColumnIndexOrThrow("TransactionID"))
//                            database.query(
//                                "SELECT * FROM Split WHERE ParentTransactionTransactionID=?",
//                                arrayOf(transactionId)
//                            ).use { splitCursor ->
//                                while (splitCursor.moveToNext()) {
//                                    for (field in fieldsOrder.keys) {
//                                        val visibility = fieldsOrder[field]
//                                        if (visibility == null || !visibility) {
//                                            continue
//                                        }
//
//                                        when (field) {
//                                            ExportField.Category -> {
//                                                val colIndex =
//                                                    splitCursor.getColumnIndex("CategoryCategoryID")
//                                                val categoryId = splitCursor.getUUID(colIndex)
//                                                row[field.toString()] = resolveCategory(
//                                                    categoryId,
//                                                    null
//                                                )
//                                            }
//
//                                            ExportField.Project -> {
//                                                val colIndex =
//                                                    splitCursor.getColumnIndex("ProjectProjectID")
//                                                if (!splitCursor.isNull(colIndex))
//                                                    row[field.toString()] =
//                                                        resolveProject(splitCursor.getUUID(colIndex))
//                                            }
//
//                                            ExportField.Amount -> row[field.toString()] =
//                                                decimalFormat.format(
//                                                    splitCursor.getDouble(
//                                                        splitCursor.getColumnIndexOrThrow("Amount")
//                                                    )
//                                                )
//
//                                            ExportField.Notes -> row[field.toString()] =
//                                                splitCursor.getStringOrNull(
//                                                    splitCursor.getColumnIndexOrThrow("Memo")
//                                                )
//
//                                            else -> {}
//                                        }
//                                    }
//                                    writeRow(row.values.toList())
//                                    row.forEach { row[it.key] = null }
//                                }
//                            }
//                        }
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
