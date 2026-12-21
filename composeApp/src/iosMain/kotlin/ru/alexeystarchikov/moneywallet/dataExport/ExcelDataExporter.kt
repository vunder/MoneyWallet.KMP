package ru.alexeystarchikov.moneywallet.dataExport

import androidx.room3.RoomRawQuery
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import libxlsxwriter.format_set_bold
import libxlsxwriter.lxw_format
import libxlsxwriter.lxw_workbook
import libxlsxwriter.lxw_worksheet
import libxlsxwriter.workbook_add_format
import libxlsxwriter.workbook_add_worksheet
import libxlsxwriter.workbook_close
import libxlsxwriter.workbook_new
import libxlsxwriter.worksheet_write_number
import libxlsxwriter.worksheet_write_string
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionExportModel
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.displayName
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
        export(
            startDate = startDate,
            endDate = endDate,
            sink = sink,
            job = job,
            accountId = null,
            singleSheetName = null
        )
    }

    override suspend fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        sink: Sink,
        job: Job
    ) {
        val accountName = database.accountDao.get(accountId)?.name ?: "Account"
        export(
            startDate = startDate,
            endDate = endDate,
            sink = sink,
            job = job,
            accountId = accountId,
            singleSheetName = accountName
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun export(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        sink: Sink,
        job: Job,
        accountId: Uuid?,
        singleSheetName: String?
    ) {
        var tempFilePath: String? = null
        var workbook: CPointer<lxw_workbook>? = null
        try {
            tempFilePath = buildTempFilePath()
            workbook = workbook_new(tempFilePath)
            if (workbook == null) {
                throw IllegalStateException("Unable to create workbook")
            }

            if (accountId == null) {
                val names = mutableSetOf<String>()
                val allAccountsSheetName = safeSheetName("All accounts", names)
                val allSheet = workbook_add_worksheet(workbook, allAccountsSheetName)
                    ?: throw IllegalStateException("Unable to create sheet: $allAccountsSheetName")
                exportTransactions(
                    workbook = workbook,
                    sheet = allSheet,
                    sqlQuery = "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                    dateStart = DateTypeConverter.toString(startDate),
                    dateEnd = DateTypeConverter.toString(endDate),
                    accountId = null,
                    job = job
                )
                if (!job.isActive) {
                    return
                }

                for ((id, name, type) in database.accountDao.all()) {
                    val baseName = "$name ($type)"
                    val sheetName = safeSheetName(baseName, names)
                    val accountSheet = workbook_add_worksheet(workbook, sheetName)
                        ?: throw IllegalStateException("Unable to create sheet: $sheetName")
                    exportTransactions(
                        workbook = workbook,
                        sheet = accountSheet,
                        sqlQuery = "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                        dateStart = DateTypeConverter.toString(startDate),
                        dateEnd = DateTypeConverter.toString(endDate),
                        accountId = id,
                        job = job
                    )
                    if (!job.isActive) {
                        return
                    }
                }
            } else {
                val names = mutableSetOf<String>()
                val sheetName = safeSheetName(singleSheetName ?: "Account", names)
                val sheet = workbook_add_worksheet(workbook, sheetName)
                    ?: throw IllegalStateException("Unable to create sheet: $sheetName")
                exportTransactions(
                    workbook = workbook,
                    sheet = sheet,
                    sqlQuery = "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude, TransactionLocation.Accuracy FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                    dateStart = DateTypeConverter.toString(startDate),
                    dateEnd = DateTypeConverter.toString(endDate),
                    accountId = accountId,
                    job = job
                )
            }

            if (!job.isActive) {
                return
            }

            val closeCode = workbook_close(workbook)
            workbook = null
            if (closeCode != 0u) {
                throw IllegalStateException("Unable to finalize workbook. Code: $closeCode")
            }

            val path = Path(tempFilePath)
            if (SystemFileSystem.exists(path)) {
                SystemFileSystem.source(path).buffered().use { source ->
                    source.transferTo(sink)
                }
            } else {
                throw IllegalStateException("Export file was not created: $tempFilePath")
            }
        } catch (e: Exception) {
            crashLogger.logError(e, "ExcelDataExporter.iOS")
            throw e
        } finally {
            if (workbook != null) {
                workbook_close(workbook)
            }
            tempFilePath?.let { deleteFile(it) }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun exportTransactions(
        workbook: CPointer<lxw_workbook>,
        sheet: CPointer<lxw_worksheet>,
        sqlQuery: String,
        dateStart: String,
        dateEnd: String,
        accountId: Uuid?,
        job: Job
    ) {
        val headerFormat = workbook_add_format(workbook)
        if (headerFormat != null) {
            format_set_bold(headerFormat)
        }
        writeHeader(sheet, headerFormat)

        var transactionsCount = 0
        database.statement("SELECT COUNT(1) FROM ($sqlQuery)") {
            bindText(1, dateStart)
            bindText(2, dateEnd)
            if (accountId != null) {
                bindBlob(3, accountId.toByteArray())
            }
            transactionsCount = if (step()) getInt(0) else 0
        }

        var rowNum = 1u
        var fetchedTransactionsCount = 0
        val batchSize = 100
        while (fetchedTransactionsCount <= transactionsCount && job.isActive) {
            val transactionBatch = database.transactionDao.getExportTransactions(
                RoomRawQuery(
                    "SELECT * FROM ($sqlQuery) LIMIT $batchSize OFFSET $fetchedTransactionsCount"
                ) { stmt ->
                    stmt.bindText(1, dateStart)
                    stmt.bindText(2, dateEnd)
                    if (accountId != null) {
                        stmt.bindBlob(3, accountId.toByteArray())
                    }
                }
            )

            if (transactionBatch.isEmpty()) {
                break
            }

            for (item in transactionBatch) {
                recordItem(item, sheet, rowNum++)
                if (item.hasSplits) {
                    database.transactionDao.getSplits(item.id).forEach { split ->
                        recordSplit(split, sheet, rowNum++)
                    }
                }
            }
            fetchedTransactionsCount += batchSize
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun writeHeader(sheet: CPointer<lxw_worksheet>, headerFormat: CPointer<lxw_format>?) {
        var fieldIndex: UShort = 0u
        for ((field, visible) in fieldsOrder) {
            if (!visible) {
                continue
            }
            worksheet_write_string(
                sheet,
                0u,
                fieldIndex++,
                field.toString(),
                headerFormat
            )
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun recordItem(
        item: TransactionExportModel,
        sheet: CPointer<lxw_worksheet>,
        row: UInt
    ) {
        var fieldIndex: UShort = 0u
        for (field in fieldsOrder.keys) {
            val visibility = fieldsOrder[field]
            if (visibility == null || !visibility) {
                continue
            }

            when (field) {
                ExportField.Account -> writeString(
                    sheet,
                    row,
                    fieldIndex,
                    resolveAccount(item.accountId)
                )

                ExportField.Date -> writeString(sheet, row, fieldIndex, item.date.toString())

                ExportField.Number -> writeString(sheet, row, fieldIndex, item.number)

                ExportField.Category -> writeString(
                    sheet,
                    row,
                    fieldIndex,
                    resolveCategory(item.categoryId, item.otherTransactionId)
                )

                ExportField.Receiver -> writeString(
                    sheet,
                    row,
                    fieldIndex,
                    resolveReceiver(item.receiverId)
                )

                ExportField.Project -> writeString(sheet, row, fieldIndex, resolveProject(item.projectId))

                ExportField.Amount -> worksheet_write_number(
                    sheet,
                    row,
                    fieldIndex,
                    item.amount.toDouble(),
                    null
                )

                ExportField.Confirmation -> writeString(
                    sheet,
                    row,
                    fieldIndex,
                    if (item.isConfirmed) "X" else ""
                )

                ExportField.Notes -> writeString(sheet, row, fieldIndex, item.memo)

                ExportField.Contact -> writeString(sheet, row, fieldIndex, item.contact)

                ExportField.Tags -> {
                    val value = if (item.hasTags) database.tagDao.getTags(item.id).joinToString(",") else ""
                    writeString(sheet, row, fieldIndex, value)
                }

                ExportField.Location -> {
                    val value = if (item.latitude != null) {
                        "${item.longitude};${item.longitude};${item.accuracy}"
                    } else {
                        ""
                    }
                    writeString(sheet, row, fieldIndex, value)
                }
            }
            fieldIndex++
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun recordSplit(item: Split, sheet: CPointer<lxw_worksheet>, row: UInt) {
        var fieldIndex: UShort = 0u
        for (field in fieldsOrder.keys) {
            val visibility = fieldsOrder[field]
            if (visibility == null || !visibility) {
                continue
            }
            when (field) {
                ExportField.Category -> writeString(
                    sheet,
                    row,
                    fieldIndex,
                    resolveCategory(item.categoryId, null)
                )

                ExportField.Project -> writeString(sheet, row, fieldIndex, resolveProject(item.projectId))

                ExportField.Amount -> worksheet_write_number(
                    sheet,
                    row,
                    fieldIndex,
                    item.amount.toDouble(),
                    null
                )

                ExportField.Notes -> writeString(sheet, row, fieldIndex, item.memo)

                else -> writeString(sheet, row, fieldIndex, "")
            }
            fieldIndex++
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun writeString(sheet: CPointer<lxw_worksheet>, row: UInt, col: UShort, value: String?) {
        worksheet_write_string(sheet, row, col, value ?: "", null)
    }

    private fun buildTempFilePath(): String {
        val tempDir = NSTemporaryDirectory()
        val fileName = "mw-export-${NSUUID().UUIDString}.xlsx"
        return tempDir + fileName
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun deleteFile(path: String) {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }

    private fun safeSheetName(value: String, existing: MutableSet<String>): String {
        val base = sanitizeSheetName(value)
        val existingLower = existing.mapTo(mutableSetOf()) { it.lowercase() }
        if (!existingLower.contains(base.lowercase())) {
            existing += base
            return base
        }
        var index = 1
        while (true) {
            val suffix = " ($index)"
            val maxBaseLength = (31 - suffix.length).coerceAtLeast(1)
            val candidate = base.take(maxBaseLength) + suffix
            if (!existingLower.contains(candidate.lowercase())) {
                existing += candidate
                return candidate
            }
            index++
        }
    }

    private fun sanitizeSheetName(value: String): String {
        val forbidden = "\\/*[]:?"
        val cleaned = value.map { c -> if (forbidden.contains(c)) ' ' else c }
            .joinToString(separator = "")
            .trim()
            .trim(' ', '\'')
            .ifBlank { "Sheet" }
        return cleaned.take(31)
    }

    private suspend fun resolveAccount(accountId: Uuid?): String? {
        if (accountId == null) {
            return ""
        }
        if (!accountNames.containsKey(accountId)) {
            val account = database.accountDao.get(accountId)
            accountNames[accountId] = account?.name
                ?: "(account with id $accountId does not exists)"
        }
        return accountNames[accountId]
    }

    private suspend fun resolveProject(projectId: Uuid?): String? {
        if (projectId == null) {
            return ""
        }
        if (!projectNames.containsKey(projectId)) {
            val project = database.projectDao.get(projectId)
            projectNames[projectId] =
                if (project != null) project.fullName else "(project with id $projectId does not exists)"
        }
        return projectNames[projectId]
    }

    private suspend fun resolveCategory(categoryId: Uuid?, otherTransactionId: Uuid?): String? {
        if (categoryId == null && otherTransactionId == null) {
            return ""
        }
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
                "[${resolveAccount(transaction.accountId)}]"
            } else {
                "(other transaction with id $otherTransactionId does not exists)"
            }
        }
    }

    private suspend fun resolveReceiver(receiverId: Uuid?): String? {
        if (receiverId == null) {
            return ""
        }
        if (!receiverNames.containsKey(receiverId)) {
            val receiver = database.receiverDao.get(receiverId)
            receiverNames[receiverId] = receiver?.displayName
                ?: "(receiver with id $receiverId does not exists)"
        }
        return receiverNames[receiverId]
    }
}
