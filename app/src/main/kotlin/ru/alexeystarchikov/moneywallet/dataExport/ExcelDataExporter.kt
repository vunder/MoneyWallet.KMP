package ru.alexeystarchikov.moneywallet.dataExport

import android.content.Context
import kotlinx.coroutines.Job
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.io.IOException
import java.io.OutputStream
import java.util.*

class ExcelDataExporter(context: Context, private val database: MoneyWalletDatabase) : DataExporter {
    private val fieldsOrder: Map<ExportField, Boolean> = ExportField.getFieldsOrder(context)
    private val accountNames: MutableMap<Int, String> = HashMap()
    private val categoryNames: MutableMap<Int, String?> = HashMap()
    private val projectNames: MutableMap<Int, String?> = HashMap()
    private val receiverNames: MutableMap<Int, String> = HashMap()

    override fun exportAllAccounts(startDate: Date, endDate: Date, outputStream: OutputStream, job: Job) {
        try {
            val workbook = HSSFWorkbook()
            val names = mutableListOf("All accounts")
            val sheet: Sheet = workbook.createSheet(names.first())
            exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date", arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate)),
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
                            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date", arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate), id),
                            job
                    )
                }
                workbook.write(outputStream)
            }
        } catch (e: IOException) {
            CrashesHelper.logError(e, "ExcelDataExporter.exportSingleAccount")
            e.printStackTrace()
        }
    }

    override fun exportSingleAccount(startDate: Date, endDate: Date, accountId: Int, outputStream: OutputStream, job: Job) {
        try {
            val workbook = HSSFWorkbook()
            val sheet: Sheet = workbook.createSheet(database.accountDao[accountId]!!.name)
            exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date", arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate), accountId),
                    job
            )
            if (job.isActive)
                workbook.write(outputStream)
        } catch (e: IOException) {
            CrashesHelper.logError(e, "ExcelDataExporter.exportSingleAccount")
            e.printStackTrace()
        }
    }

    private fun exportTransactions(workbook: Workbook, sheet: Sheet, sqlQuery: String, queryParameter: Array<Any>, job: Job) {
        val count = database.query(String.format("SELECT COUNT(*) FROM (%s)", sqlQuery), queryParameter).use { cursor ->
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
                        ExportField.Account -> cell.setCellValue(resolveAccount(
                                cursor.getInt(cursor.getColumnIndex("AccountAccountID"))
                        ))
                        ExportField.Date -> {
                            // Putting date/time without formatting
                            val date = DateTypeConverter.toDate(cursor.getString(cursor.getColumnIndex("Date")))
                            cell.setCellValue(date)
                            cell.cellStyle = dateCellStyle
                        }
                        ExportField.Number -> cell.setCellValue(
                                cursor.getString(cursor.getColumnIndex("Number"))
                        )
                        ExportField.Category -> {
                            var colIndex = cursor.getColumnIndex("CategoryCategoryID")
                            val categoryId = if (cursor.isNull(colIndex)) null else cursor.getInt(colIndex)
                            colIndex = cursor.getColumnIndex("OtherTransactionTransactionID")
                            val otherId = if (cursor.isNull(colIndex)) null else cursor.getInt(colIndex)
                            cell.setCellValue(resolveCategory(
                                    categoryId,
                                    otherId
                            ))
                        }
                        ExportField.Receiver -> {
                            val colIndex = cursor.getColumnIndex("ReceiverReceiverID")
                            if (!cursor.isNull(colIndex)) cell.setCellValue(resolveReceiver(
                                    cursor.getInt(colIndex)
                            ))
                        }
                        ExportField.Project -> {
                            val colIndex = cursor.getColumnIndex("ProjectProjectID")
                            if (!cursor.isNull(colIndex)) cell.setCellValue(resolveProject(
                                    cursor.getInt(colIndex)
                            ))
                        }
                        ExportField.Amount -> cell.setCellValue(cursor.getDouble(cursor.getColumnIndex("Amount")))
                        ExportField.Confirmation -> {
                            val colIndex = cursor.getColumnIndex("IsConfirmed")
                            if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0) cell.setCellValue("X")
                        }
                        ExportField.Notes -> cell.setCellValue(
                                cursor.getString(cursor.getColumnIndex("Memo"))
                        )
                        ExportField.Tags -> if (cursor.getInt(cursor.getColumnIndex("TagsCount")) > 0) {
                            cell.setCellValue(
                                    database.tagDao.getTags(cursor.getInt(0)).joinToString(",")
                            )
                        }
                        ExportField.Location -> if (!cursor.isNull(cursor.getColumnIndex("Latitude"))) {
                            cell.setCellValue(
                                    cursor.getString(cursor.getColumnIndex("Latitude"))
                                            + ";"
                                            + cursor.getString(cursor.getColumnIndex("Longitude"))
                            )
                        }
                    }
                }
                if (cursor.getInt(cursor.getColumnIndex("HasSplits")) > 0) {
                    val transactionId = cursor.getInt(cursor.getColumnIndex("TransactionID"))
                    database.query("SELECT * FROM Split WHERE ParentTransactionTransactionID=?", arrayOf(transactionId)).use { splitCursor ->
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
                                    ExportField.Account, ExportField.Date, ExportField.Number, ExportField.Receiver, ExportField.Confirmation, ExportField.Tags, ExportField.Location -> {
                                    }
                                    ExportField.Category -> {
                                        val colIndex = splitCursor.getColumnIndex("CategoryCategoryID")
                                        val categoryId = if (splitCursor.isNull(colIndex)) null else splitCursor.getInt(colIndex)
                                        cell.setCellValue(resolveCategory(
                                                categoryId,
                                                null
                                        ))
                                    }
                                    ExportField.Project -> {
                                        val colIndex = splitCursor.getColumnIndex("ProjectProjectID")
                                        if (!splitCursor.isNull(colIndex)) cell.setCellValue(resolveProject(
                                                splitCursor.getInt(colIndex)
                                        ))
                                    }
                                    ExportField.Amount -> cell.setCellValue(splitCursor.getDouble(splitCursor.getColumnIndex("Amount")))
                                    ExportField.Notes -> cell.setCellValue(
                                            splitCursor.getString(splitCursor.getColumnIndex("Memo"))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun resolveAccount(accountId: Int?): String? {
        if (accountId == null) return ""
        if (!accountNames.containsKey(accountId)) {
            val account = database.accountDao[accountId]
            accountNames[accountId] = account?.name
                    ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private fun resolveProject(projectId: Int?): String? {
        if (projectId == null) return ""
        if (!projectNames.containsKey(projectId)) {
            val project = database.projectDao[projectId]
            projectNames[projectId] = if (project != null) project.fullName else "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private fun resolveCategory(categoryId: Int?, otherTransactionId: Int?): String? {
        if (categoryId == null && otherTransactionId == null) return ""
        return if (categoryId != null) {
            if (!categoryNames.containsKey(categoryId)) {
                val category = database.categoryDao[categoryId]
                categoryNames[categoryId] = if (category != null) category.fullName else "(category with id $categoryId does not exists)"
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

    private fun resolveReceiver(receiverId: Int?): String? {
        if (receiverId == null) return ""
        if (!receiverNames.containsKey(receiverId)) {
            val receiver = database.receiverDao[receiverId]
            receiverNames[receiverId] = receiver?.name
                    ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }
}
