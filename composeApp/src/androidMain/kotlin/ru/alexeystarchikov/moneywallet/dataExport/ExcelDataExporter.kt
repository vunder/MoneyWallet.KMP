package ru.alexeystarchikov.moneywallet.dataExport

import androidx.collection.mutableObjectListOf
import androidx.core.database.getStringOrNull
import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.io.OutputStream
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class ExcelDataExporter(
    private val fieldsOrder: Map<ExportField, Boolean>,
    private val database: MoneyWalletDatabase
) : DataExporter {
    private val accountNames: MutableMap<Uuid, String> = HashMap()
    private val categoryNames: MutableMap<Uuid, String?> = HashMap()
    private val projectNames: MutableMap<Uuid, String?> = HashMap()
    private val receiverNames: MutableMap<Uuid, String> = HashMap()

    override fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        outputStream: OutputStream,
        job: Job
    ) {
        try {
            val workbook = HSSFWorkbook()
            val names = mutableObjectListOf("All accounts")
            val sheet: Sheet = workbook.createSheet(names.first())
            exportTransactions(
                workbook,
                sheet,
                "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate)),
                job
            )
            if (job.isActive) {
                for ((id, name, type) in database.accountDao.all()) {
                    val screenedName = name
                        .replace("/", "<slash>")
                        .replace("\\", "<backslash>")
                        .replace("*", "<multiply>")
                        .replace("?", "<question-mark>")
                        .replace("[", "<left-square-bracket>")
                        .replace("]", "<right-square-bracket>")
                    var sheetName = "$screenedName (${type})"
                    if (names.contains(sheetName)) {
                        var index = 1
                        var newName: String
                        do {
                            newName = "$sheetName (${index++})"
                        } while (names.contains(newName))
                        sheetName = newName
                    }
                    names.add(sheetName)
                    val accountSheet: Sheet = workbook.createSheet(sheetName)
                    exportTransactions(
                        workbook,
                        accountSheet,
                        "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                        arrayOf(
                            DateTypeConverter.toString(startDate),
                            DateTypeConverter.toString(endDate),
                            id.asString()
                        ),
                        job
                    )
                }
                workbook.write(outputStream)
            }
        } catch (e: Exception) {
            CrashesHelper.logError(e, "ExcelDataExporter.exportAllAccounts")
            e.printStackTrace()
        }
    }

    override fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        outputStream: OutputStream,
        job: Job
    ) {
        try {
            val workbook = HSSFWorkbook()
            val sheet: Sheet = workbook.createSheet(database.accountDao[accountId]!!.name)
            exportTransactions(
                workbook,
                sheet,
                "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                arrayOf(
                    DateTypeConverter.toString(startDate),
                    DateTypeConverter.toString(endDate),
                    accountId.asString()
                ),
                job
            )
            if (job.isActive)
                workbook.write(outputStream)
        } catch (e: Exception) {
            CrashesHelper.logError(e, "ExcelDataExporter.exportSingleAccount")
            e.printStackTrace()
        }
    }

    private fun exportTransactions(
        workbook: Workbook,
        sheet: Sheet,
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
        val headerFont = workbook.createFont()
        headerFont.boldweight = 800
//        headerFont.fontHeightInPoints = 12.toShort()
        headerFont.color = IndexedColors.RED.index
        val headerCellStyle = workbook.createCellStyle()
        headerCellStyle.setFont(headerFont)
        val headerRow = sheet.createRow(0)
        var i = 0
        for ((key, value) in fieldsOrder) {
            if (value) {
                val cell = headerRow.createCell(i++)
                cell.cellStyle = headerCellStyle
                cell.setCellValue(key.toString())
            }
        }
        val dateCellStyle = workbook.createCellStyle()
        dateCellStyle.dataFormat = 22.toShort()
        database.query(sqlQuery, queryParameter).use { cursor ->
            var rowNum = 1
            while (cursor.moveToNext() && job.isActive) {
                if (cursor.isNull(0)) continue
                var fieldIndex = 0
                var row = sheet.createRow(rowNum++)
                for (field in fieldsOrder.keys) {
                    val visibility = fieldsOrder[field]
                    if (visibility == null || !visibility) {
                        continue
                    }
                    val cell = row.createCell(fieldIndex++)
                    when (field) {
                        ExportField.Account -> cell.setCellValue(
                            resolveAccount(
                                cursor.getUUID(cursor.getColumnIndex("AccountAccountID"))
                            )
                        )

                        ExportField.Date -> {
                            // Putting date/time without formatting
                            val date = DateTypeConverter.toDate(cursor.getString(cursor.getColumnIndex("Date")))
                            val javaDate = date.toDate()
                            cell.setCellValue(javaDate)
                            cell.cellStyle = dateCellStyle
                        }

                        ExportField.Number -> cell.setCellValue(
                            cursor.getStringOrNull(cursor.getColumnIndex("Number")) ?: ""
                        )

                        ExportField.Category -> {
                            var colIndex = cursor.getColumnIndex("CategoryCategoryID")
                            val categoryId = cursor.getUUID(colIndex)
                            colIndex = cursor.getColumnIndex("OtherTransactionTransactionID")
                            val otherId = cursor.getUUID(colIndex)
                            cell.setCellValue(
                                resolveCategory(
                                    categoryId,
                                    otherId
                                )
                            )
                        }

                        ExportField.Receiver -> {
                            val colIndex = cursor.getColumnIndex("ReceiverReceiverID")
                            cursor.getUUID(colIndex)?.let {
                                cell.setCellValue(resolveReceiver(it))
                            }
                        }

                        ExportField.Project -> {
                            val colIndex = cursor.getColumnIndex("ProjectProjectID")
                            cursor.getUUID(colIndex)?.let {
                                cell.setCellValue(resolveProject(it))
                            }
                        }

                        ExportField.Amount -> cell.setCellValue(
                            cursor.getDouble(
                                cursor.getColumnIndex(
                                    "Amount"
                                )
                            )
                        )

                        ExportField.Confirmation -> {
                            val colIndex = cursor.getColumnIndex("IsConfirmed")
                            if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0) cell.setCellValue(
                                "X"
                            )
                        }

                        ExportField.Notes -> cell.setCellValue(
                            cursor.getStringOrNull(cursor.getColumnIndex("Memo")) ?: ""
                        )

                        ExportField.Contact -> cell.setCellValue(
                            cursor.getStringOrNull(cursor.getColumnIndex("Contact")) ?: ""
                        )

                        ExportField.Tags -> if (cursor.getInt(cursor.getColumnIndex("TagsCount")) > 0) {
                            cell.setCellValue(
                                database.tagDao.getTags(cursor.getUUID(0)!!).joinToString(",")
                            )
                        }

                        ExportField.Location -> if (!cursor.isNull(cursor.getColumnIndex("Latitude"))) {
                            cell.setCellValue(
                                cursor.getString(cursor.getColumnIndex("Latitude"))
                                        + ";"
                                        + cursor.getString(cursor.getColumnIndex("Longitude"))
                                        + ";"
                                        + cursor.getString(cursor.getColumnIndex("Accuracy"))
                            )
                        }
                    }
                }
                if (cursor.getInt(cursor.getColumnIndex("HasSplits")) > 0) {
                    val transactionId = cursor.getString(cursor.getColumnIndex("TransactionID"))
                    database.query(
                        "SELECT * FROM Split WHERE ParentTransactionTransactionID=?",
                        arrayOf(transactionId)
                    ).use { splitCursor ->
                        while (splitCursor.moveToNext()) {
                            row = sheet.createRow(rowNum++)
                            fieldIndex = 0
                            for (field in fieldsOrder.keys) {
                                val visibility = fieldsOrder[field]
                                if (visibility == null || !visibility) {
                                    continue
                                }
                                val cell = row.createCell(fieldIndex++)
                                when (field) {
                                    ExportField.Category -> {
                                        val colIndex =
                                            splitCursor.getColumnIndex("CategoryCategoryID")
                                        val categoryId = splitCursor.getUUID(colIndex)
                                        cell.setCellValue(
                                            resolveCategory(
                                                categoryId,
                                                null
                                            )
                                        )
                                    }

                                    ExportField.Project -> {
                                        val colIndex =
                                            splitCursor.getColumnIndex("ProjectProjectID")
                                        splitCursor.getUUID(colIndex)?.let {
                                            cell.setCellValue(resolveProject(it))
                                        }
                                    }

                                    ExportField.Amount -> cell.setCellValue(
                                        splitCursor.getDouble(
                                            splitCursor.getColumnIndex("Amount")
                                        )
                                    )

                                    ExportField.Notes -> cell.setCellValue(
                                        splitCursor.getStringOrNull(splitCursor.getColumnIndex("Memo")) ?: ""
                                    )

                                    else -> {}
                                }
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
            val account = database.accountDao[accountId]
            accountNames[accountId] = account?.name
                ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private fun resolveProject(projectId: Uuid?): String? {
        if (projectId == null) return ""
        if (!projectNames.containsKey(projectId)) {
            val project = database.projectDao[projectId]
            projectNames[projectId] =
                if (project != null) project.fullName else "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private fun resolveCategory(categoryId: Uuid?, otherTransactionId: Uuid?): String? {
        if (categoryId == null && otherTransactionId == null) return ""
        return if (categoryId != null) {
            if (!categoryNames.containsKey(categoryId)) {
                val category = database.categoryDao[categoryId]
                categoryNames[categoryId] =
                    if (category != null) category.fullName else "(category with id $categoryId does not exists)"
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
            val receiver = database.receiverDao[receiverId]
            receiverNames[receiverId] = receiver?.name
                ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }
}
