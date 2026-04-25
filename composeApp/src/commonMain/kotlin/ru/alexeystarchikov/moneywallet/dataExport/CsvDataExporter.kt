package ru.alexeystarchikov.moneywallet.dataExport

import de.halfbit.csv.buildCsv
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.io.Sink
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsSqlQuery
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.getUuid
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
class CsvDataExporter(
    private val fieldsOrder: Map<ExportField, Boolean>,
    private val dateFormat: String,
    private val decimalSeparator: String,
    private val groupSeparator: String,
    private val database: IMoneyWalletDatabase,
    private val platform: Platform
) : DataExporter {
    private val accountNames: MutableMap<Uuid, String?> = HashMap()
    private val categoryNames: MutableMap<Uuid, String?> = HashMap()
    private val projectNames: MutableMap<Uuid, String?> = HashMap()
    private val receiverNames: MutableMap<Uuid, String?> = HashMap()
    private val sdf = LocalDateTime.Format { byUnicodePattern(dateFormat + "HH:mm:ss") }

    override suspend fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        sink: Sink,
        job: Job
    ) {
        exportTransactions(
            sink,
            createTransactionsDetailsSqlQuery(
                "SELECT `Transaction`.TransactionID FROM `Transaction` WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?)"
            ),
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
        sink: Sink,
        job: Job
    ) {
        exportTransactions(
            sink,
            createTransactionsDetailsSqlQuery(
                "SELECT `Transaction`.TransactionID FROM `Transaction` WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.AccountAccountID=?)"
            ),
            DateTypeConverter.toString(startDate),
            DateTypeConverter.toString(endDate),
            accountId.asString(),
            job
        )
    }

    private suspend fun exportTransactions(
        sink: Sink,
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
//        val sdf = try {
//            SimpleDateFormat("$dateFormat HH:mm:ss", Locale.getDefault())
//        } catch (ex: Throwable) {
//            CrashesHelper.logError(
//                ex,
//                "CsvDataExporter.SimpleDateFormat",
//                mutableMapOf("dateFormat" to dateFormat)
//            )
//        }
//        val symbols = DecimalFormatSymbols(Locale.getDefault())
//        symbols.decimalSeparator = decimalSeparator.firstOrNull() ?: Char.MIN_VALUE
//        symbols.groupingSeparator = groupSeparator.firstOrNull() ?: Char.MIN_VALUE
//        val decimalFormat = DecimalFormat(DecimalFormat().toPattern(), symbols)
        val numberFormatter = platform.getNumberFormatter(
            decimalSeparator.firstOrNull() ?: '.',
            groupSeparator.firstOrNull() ?: ' '
        )

//        csvWriter().open(outputStream) {
//            writeRow(fieldsOrder.filter { it.value }.map { it.key.toString() })
//        }
        val csvHeaders = buildCsv {
            header {
                fieldsOrder.filter { it.value }.forEach { column(it.key.toString()) }
            }
        }
        sink.writeString(csvHeaders.toCsvText(escapeWhitespaces = true, trailingNewLine = true))

        val row = mutableMapOf<String, String?>()
        fieldsOrder.filter { it.value }.forEach {
            row[it.key.toString()] = null
        }
        val dataResolver = ExportDataResolver.create(database)

        database.statement(sqlQuery) {
            val stmt = this
            stmt.bindText(1, dateStart)
            stmt.bindText(2, dateEnd)
            if (accountId != null)
                stmt.bindText(3, accountId)

            val stmtColumns = stmt.getColumnNames().mapIndexed { index, s -> s to index }.toMap()
            while (job.isActive && stmt.step()) {
                //
                for (field in fieldsOrder.keys) {
                    val visibility = fieldsOrder[field]
                    if (visibility == null || !visibility) {
                        continue
                    }

                    when (field) {
                        ExportField.Account -> {
                            val colIndex =
                                stmtColumns["AccountName"] ?: throw Throwable("No account name")
                            row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Date -> {
                            val dateText =
                                stmt.getText(stmtColumns["Date"] ?: throw Throwable("No date"))
                            row[field.toString()] = sdf.format(
                                DateTypeConverter.toDate(dateText) ?: currentLocalDateTime()
                            )
                        }

                        ExportField.Number -> {
                            val colIndex = stmtColumns["Number"] ?: throw Throwable("No number")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Category -> {
                            var colIndex = stmtColumns["OtherAccountName"]
                                ?: throw Throwable("No other account name")
                            if (!stmt.isNull(colIndex)) {
                                row[field.toString()] =
                                    "[" + stmt.getText(colIndex) + "]"
                            } else {
                                colIndex = stmtColumns["CategoryName"]
                                    ?: throw Throwable("No category name")
                                if (!stmt.isNull(colIndex))
                                    row[field.toString()] = stmt.getText(colIndex)
                            }
                        }

                        ExportField.Receiver -> {
                            val colIndex =
                                stmtColumns["ReceiverName"] ?: throw Throwable("No receiver name")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Project -> {
                            val colIndex =
                                stmtColumns["ProjectName"] ?: throw Throwable("No project name")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Amount -> {
                            val colIndex = stmtColumns["Amount"] ?: throw Throwable("No amount")
                            row[field.toString()] = numberFormatter.format(stmt.getDouble(colIndex))
                        }

                        ExportField.Confirmation -> {
                            val isConfirmed =
                                stmt.getBoolean(
                                    stmtColumns["IsConfirmed"] ?: throw Throwable("No confirmation")
                                )
                            if (isConfirmed)
                                row[field.toString()] = "X"
                        }

                        ExportField.Notes -> {
                            val colIndex = stmtColumns["Memo"] ?: throw Throwable("No memo")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Contact -> {
                            val colIndex = stmtColumns["Contact"] ?: throw Throwable("No contact")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Tags -> {
                            val colIndex = stmtColumns["Tags"] ?: throw Throwable("No tags")
                            if (!stmt.isNull(colIndex))
                                row[field.toString()] = stmt.getText(colIndex)
                        }

                        ExportField.Location -> {
                            var colIndex =
                                stmtColumns["HasLocation"] ?: throw Throwable("No location")
                            if (stmt.getBoolean(colIndex)) {
                                runBlocking {
                                    colIndex = stmtColumns["TransactionID"]
                                        ?: throw Throwable("No transaction id for location")
                                    database.transactionDao.getLocation(stmt.getUuid(colIndex)!!)
                                        ?.let { location ->
                                            row[field.toString()] =
                                                "${location.latitude};${location.longitude};${location.accuracy}"
                                        }
                                }
                            }
                        }
                    }
                }

                val csvRow = buildCsv {
                    data {
                        row.values.forEach { x -> value(x ?: "") }
                    }
                }
                sink.writeString(csvRow.toCsvText(escapeWhitespaces = true, trailingNewLine = true))

                row.forEach { row[it.key] = null }

                if (!stmt.getBoolean(
                        stmtColumns["HasSplits"] ?: throw Throwable("no splits column")
                    )
                )
                    continue

                val transactionId =
                    stmt.getUuid(
                        stmtColumns["TransactionID"]
                            ?: throw Throwable("No transaction id for splits")
                    )!!

                runBlocking {
                    database.transactionDao.getSplits(transactionId).forEach { split ->
                        for (field in fieldsOrder.keys) {
                            val visibility = fieldsOrder[field]
                            if (visibility == null || !visibility) {
                                continue
                            }

                            when (field) {
                                ExportField.Category -> {
                                    row[field.toString()] =
                                        dataResolver.resolveCategory(split.categoryId)
                                }

                                ExportField.Project -> {
                                    row[field.toString()] =
                                        dataResolver.resolveProject(split.projectId)
                                }

                                ExportField.Amount -> {
                                    row[field.toString()] =
                                        numberFormatter.format(split.amount.toDouble())
//                                        split.amount.toPlainString()
//                                decimalFormat.format(item.transaction.amount)
//                                            row[field.toString()] =
//                                                decimalFormat.format(
//                                                    splitCursor.getDouble(
//                                                        splitCursor.getColumnIndexOrThrow("Amount")
//                                                    )
//                                                )
                                }

                                ExportField.Notes -> {
                                    row[field.toString()] = split.memo
//                                            row[field.toString()] =
//                                                splitCursor.getStringOrNull(
//                                                    splitCursor.getColumnIndexOrThrow("Memo")
//                                                )
                                }

                                else -> {}
                            }
                        }
                        val csvSplitRow = buildCsv {
                            data {
                                row.values.forEach { x -> value(x ?: "") }
                            }
                        }
                        sink.writeString(
                            csvSplitRow.toCsvText(
                                escapeWhitespaces = true,
                                trailingNewLine = true
                            )
                        )
                        row.forEach { row[it.key] = null }
                    }
                }
                //
            }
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
}
