package ru.alexeystarchikov.moneywallet.dataExport

import androidx.room3.RoomRawQuery
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.io.Sink
import kotlinx.io.asOutputStream
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.util.WorkbookUtil
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionExportModel
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Split
import java.util.Date
import kotlin.uuid.Uuid

actual fun buildExcelDataExporter(
    fieldsOrder: Map<ExportField, Boolean>,
    database: IMoneyWalletDatabase,
    crashLogger: CrashLogger
): DataExporter = ExcelDataExporter(fieldsOrder, database, crashLogger)

class ExcelDataExporter(
    private val fieldsOrder: Map<ExportField, Boolean>,
    private val database: IMoneyWalletDatabase,
    private val crashLogger: CrashLogger
) : DataExporter {
    private val accountNames: MutableMap<Uuid, String> = HashMap()
    private val categoryNames: MutableMap<Uuid, String?> = HashMap()
    private val projectNames: MutableMap<Uuid, String?> = HashMap()
    private val receiverNames: MutableMap<Uuid, String> = HashMap()

    override suspend fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        sink: Sink,
        job: Job
    ) {
        try {
            XSSFWorkbook().use { workbook ->
                val names = mutableSetOf("All accounts")
                val sheet: Sheet = workbook.createSheet("All accounts")
                exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                    DateTypeConverter.toString(startDate),
                    DateTypeConverter.toString(endDate),
                    null,
                    job
                )
                if (job.isActive) {
                    for ((id, name, type) in database.accountDao.all()) {
                        val sheetName = safeSheetName("$name (${type})", names)
                        val accountSheet: Sheet = workbook.createSheet(sheetName)
                        exportTransactions(
                            workbook,
                            accountSheet,
                            "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                            DateTypeConverter.toString(startDate),
                            DateTypeConverter.toString(endDate),
                            id.asString(),
                            job
                        )
                    }
                    workbook.write(sink.asOutputStream())
                }
            }
        } catch (e: Exception) {
            crashLogger.logError(e, "ExcelDataExporter.exportAllAccounts")
            throw e
        }
    }

    override suspend fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        sink: Sink,
        job: Job
    ) {
        try {
            XSSFWorkbook().use { workbook ->
                val accountName = database.accountDao.get(accountId)?.name ?: "Account"
                val names = mutableSetOf<String>()
                val sheet: Sheet = workbook.createSheet(safeSheetName(accountName, names))
                exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                    DateTypeConverter.toString(startDate),
                    DateTypeConverter.toString(endDate),
                    accountId.asString(),
                    job
                )
                if (job.isActive)
                    workbook.write(sink.asOutputStream())
            }
        } catch (e: Exception) {
            crashLogger.logError(e, "ExcelDataExporter.exportSingleAccount")
            throw e
        }
    }

    private fun safeSheetName(value: String, existing: MutableCollection<String>): String {
        val existingLower = existing.mapTo(mutableSetOf()) { it.lowercase() }
        val base = sanitizeSheetName(value)
        if (!existingLower.contains(base.lowercase())) {
            existing.add(base)
            return base
        }
        var index = 1
        while (true) {
            val suffix = " ($index)"
            val maxBaseLength = (31 - suffix.length).coerceAtLeast(1)
            val candidate = base.take(maxBaseLength) + suffix
            if (!existingLower.contains(candidate.lowercase())) {
                existing.add(candidate)
                return candidate
            }
            index++
        }
    }

    private fun sanitizeSheetName(value: String): String {
        val safeName = WorkbookUtil.createSafeSheetName(value)
            .trim(' ', '\'')
            .ifBlank { "Sheet" }
        return if (safeName.length <= 31) safeName else safeName.take(31)
    }

    private suspend fun exportTransactions(
        workbook: Workbook,
        sheet: Sheet,
        sqlQuery: String,
        dateStart: String,
        dateEnd: String,
        accountId: String?,
        job: Job
    ) {
        val headerFont = workbook.createFont()
        headerFont.setBold(true)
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

        var transactionsCount = 0
        database.statement("SELECT COUNT(1) FROM ($sqlQuery)") {
            bindText(1, dateStart)
            bindText(2, dateEnd)
            if (accountId != null)
                bindText(3, accountId)
            transactionsCount = if (step())
                getInt(0)
            else
                0
        }

        var rowNum = 1
        var fetchedTransactionsCount = 0
        val batchSize = 100
        while (rowNum <= transactionsCount && job.isActive) {
            val transactionBatch =
                database.transactionDao.getExportTransactions(
                    RoomRawQuery(
                        "SELECT * FROM ($sqlQuery) LIMIT 100 OFFSET $fetchedTransactionsCount",
                        { stmt ->
                            stmt.bindText(1, dateStart)
                            stmt.bindText(2, dateEnd)
                            if (accountId != null)
                                stmt.bindText(3, accountId)
                        }
                    )
                )
            if (transactionBatch.isEmpty())
                break
            transactionBatch.forEach { item ->
                recordItem(item, sheet.createRow(rowNum++), dateCellStyle)
                if (item.hasSplits) {
                    database.transactionDao.getSplits(item.id).forEach { split ->
                        recordSplits(split, sheet.createRow(rowNum++))
                    }
                }
            }
            fetchedTransactionsCount += batchSize
        }
    }

    private suspend fun recordItem(
        item: TransactionExportModel,
        row: Row,
        dateCellStyle: CellStyle
    ) {
        var fieldIndex = 0
        for (field in fieldsOrder.keys) {
            val visibility = fieldsOrder[field]
            if (visibility == null || !visibility) {
                continue
            }
            val cell = row.createCell(fieldIndex++)
            when (field) {
                ExportField.Account -> cell.setCellValue(resolveAccount(item.accountId))

                ExportField.Date -> {
                    // Putting date/time without formatting
                    val date = item.date
                    val javaDate =
                        Date(date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())
                    cell.setCellValue(javaDate)
                    cell.cellStyle = dateCellStyle
                }

                ExportField.Number -> cell.setCellValue(item.number ?: "")

                ExportField.Category ->
                    cell.setCellValue(resolveCategory(item.categoryId, item.otherTransactionId))

                ExportField.Receiver -> cell.setCellValue(resolveReceiver(item.receiverId))

                ExportField.Project -> cell.setCellValue(resolveProject(item.projectId))

                ExportField.Amount -> cell.setCellValue(item.amount.toDouble())

                ExportField.Confirmation -> if (item.isConfirmed) cell.setCellValue("X")

                ExportField.Notes -> cell.setCellValue(item.memo ?: "")

                ExportField.Contact -> cell.setCellValue(item.contact ?: "")

                ExportField.Tags -> if (item.hasTags) {
                    cell.setCellValue(database.tagDao.getTags(item.id).joinToString(","))
                }

                ExportField.Location -> if (item.latitude != null) {
                    cell.setCellValue("${item.longitude};${item.longitude};${item.accuracy}")
                }
            }
        }
    }

    private suspend fun recordSplits(item: Split, row: Row) {
        var fieldIndex = 0
        for (field in fieldsOrder.keys) {
            val visibility = fieldsOrder[field]
            if (visibility == null || !visibility) {
                continue
            }
            val cell = row.createCell(fieldIndex++)
            when (field) {
                ExportField.Category ->
                    cell.setCellValue(resolveCategory(item.categoryId, null))

                ExportField.Project -> cell.setCellValue(resolveProject(item.projectId))

                ExportField.Amount -> cell.setCellValue(item.amount.toDouble())

                ExportField.Notes -> cell.setCellValue(item.memo ?: "")

                else -> {}
            }
        }
    }

    private suspend fun resolveAccount(accountId: Uuid?): String? {
        if (accountId == null) return ""
        if (!accountNames.containsKey(accountId)) {
            val account = database.accountDao.get(accountId)
            accountNames[accountId] = account?.name
                ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private suspend fun resolveProject(projectId: Uuid?): String? {
        if (projectId == null) return ""
        if (!projectNames.containsKey(projectId)) {
            val project = database.projectDao.get(projectId)
            projectNames[projectId] =
                if (project != null) project.fullName else "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private suspend fun resolveCategory(categoryId: Uuid?, otherTransactionId: Uuid?): String? {
        if (categoryId == null && otherTransactionId == null) return ""
        return if (categoryId != null) {
            if (!categoryNames.containsKey(categoryId)) {
                val category = database.categoryDao.getFlow(categoryId).first()
                categoryNames[categoryId] =
                    if (category != null) category.fullName else "(category with id $categoryId does not exists)"
            }
            categoryNames[categoryId]
        } else {
            val transaction = database.transactionDao.get(otherTransactionId!!)
            if (transaction != null) {
                "[" + resolveAccount(transaction.accountId) + "]"
            } else {
                "(other transaction with id $otherTransactionId does not exists)"
            }
        }
    }

    private suspend fun resolveReceiver(receiverId: Uuid?): String? {
        if (receiverId == null) return ""
        if (!receiverNames.containsKey(receiverId)) {
            val receiver = database.receiverDao.get(receiverId)
            receiverNames[receiverId] = receiver?.name
                ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }
}
