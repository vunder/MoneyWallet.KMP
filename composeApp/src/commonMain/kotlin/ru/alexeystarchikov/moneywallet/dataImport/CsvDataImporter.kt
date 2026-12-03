package ru.alexeystarchikov.moneywallet.dataImport

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.toBigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.csv.readCsvRecord
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.application.ImportDataResolver
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
class CsvDataImporter(
    dateFormat: String,
    private val crashLogger: CrashLogger
) {
    private val defFormatter =
        LocalDate.Format { byUnicodePattern(dateFormat) }
    private val defFormatterLongYear =
        LocalDateTime.Format { byUnicodePattern("dd.MM.yyyy HH:mm:ss") }
    private val defFormatterShortYear =
        LocalDateTime.Format { byUnicodePattern("dd.MM.yy HH:mm:ss") }
    private lateinit var dateFormat: DateTimeFormat<LocalDateTime>

    suspend fun importAccounts(
        database: IMoneyWalletDatabase,
        accounts: List<ImportAccountInfo>,
        job: Job
    ) {
        for (account in accounts.filter { !it.useExistingAccount }) {
            job.ensureActive() // throw so the surrounding transaction rolls back

            account.existingAccount = Account(
                id = Uuid.new(),
                name = account.name,
                type = account.type,
                currencyId = account.currency.id,
                description = account.description
            )
            database.accountDao.addAccount(account.existingAccount)
            if (account.startBalance > BigDecimal.ZERO) {
                database.transactionDao.add(
                    Transaction(
                        id = Uuid.new(),
                        date = currentLocalDateTime(),
                        accountId = account.existingAccount.id,
                        isConfirmed = true,
                        memo = "Initial balance"
                    )
                )
            }
        }
    }

    suspend fun importTransactions(
        source: Source,
        skipFirstLine: Boolean,
        separator: Char,
        database: IMoneyWalletDatabase,
        accounts: List<ImportAccountInfo>,
        fields: List<FieldPositionInfo>,
        job: Job,
        progress: suspend (Int) -> Unit
    ): ImportStatistics {
        var transactionsCount = 0
        var splitsCount = 0
        var transfersCount = 0
        val dataResolver = ImportDataResolver.create(database)

        database.runInTransaction {
            if (skipFirstLine)
                source.readCsvRecord(separator) ?: return@runInTransaction
            var row = 0

            val receiver = fields.firstOrNull { it.field == DataField.Receiver }?.position ?: -1
            val date = fields.first { it.field == DataField.Date }.position
            val account = fields.first { it.field == DataField.Account }.position
            val amount = fields.first { it.field == DataField.Amount }.position
            val category = fields.firstOrNull { it.field == DataField.Category }?.position ?: -1
            val project = fields.firstOrNull { it.field == DataField.Project }?.position ?: -1
            val contact = fields.firstOrNull { it.field == DataField.Contact }?.position ?: -1
            val number = fields.firstOrNull { it.field == DataField.Number }?.position ?: -1
            val memo = fields.firstOrNull { it.field == DataField.Notes }?.position ?: -1
            val isConfirmed =
                fields.firstOrNull { it.field == DataField.Confirmation }?.position ?: -1
            val tags = fields.firstOrNull { it.field == DataField.Tags }?.position ?: -1
            val location = fields.firstOrNull { it.field == DataField.Location }?.position ?: -1
            val dbAccount =
                database.accountDao.all().filter { !accounts.any { x -> x.name == it.name } }
            val rAccounts =
                (accounts.map { it.sourceName to it.existingAccount.id } + dbAccount.map { it.name to it.id }).toMap()
            val regex = "^[\\s\\S]*\\[(.+)\\]$".toRegex()

            var transaction: Transaction? = null

            var fileRow = if (skipFirstLine) 1 else 0
            val columnsNeeded = fields.filter { it.field != DataField.Ignore }.maxOfOrNull { it.position + 1 } ?: 0
            try {
                while (true) {
                    job.ensureActive() // throw so the surrounding transaction rolls back
                    val values = source.readCsvRecord(separator) ?: break
                    ++fileRow
                    if (values.size == 1 && values[0].isBlank()) continue // blank line
                    if (values.size < columnsNeeded)
                        throw Exception("Expected at least $columnsNeeded columns, found ${values.size}")

                    if (values[account].isBlank()) {
                        if (transaction == null)
                            throw Exception("Found split without transaction")

                        ++splitsCount
                        val splitAmount = resolveAmount(values[amount])
                        val split = Split(
                            id = Uuid.new(),
                            amount = splitAmount,
                            categoryId =
                                if (category >= 0)
                                    dataResolver.resolveCategoryId(
                                        values[category],
                                        splitAmount,
                                        database
                                    )
                                else
                                    null,
                            projectId =
                                if (project >= 0)
                                    dataResolver.resolveProjectId(values[project], database)
                                else
                                    null,
                            memo = if (memo >= 0) values[memo] else null,
                            transactionId = transaction.id
                        )
                        database.transactionDao.add(split)
                    } else {
                        ++transactionsCount
                        val transactionAmount = resolveAmount(values[amount])
                        transaction = Transaction(
                            id = Uuid.new(),
                            receiverId =
                                if (receiver >= 0)
                                    dataResolver.resolveReceiverId(values[receiver], database)
                                else
                                    null,
                            date = resolveDate(values[date].replace("  ", " "))
                                ?: throw Exception("Error parsing date \"${values[date]}\""),
                            accountId = rAccounts[values[account]]
                                ?: throw Exception("Account \"${values[account]}\" was not found"),
                            amount = transactionAmount,
                            categoryId =
                                if (category >= 0)
                                    dataResolver.resolveCategoryId(
                                        values[category],
                                        transactionAmount,
                                        database
                                    )
                                else
                                    null,
                            projectId =
                                if (project >= 0)
                                    dataResolver.resolveProjectId(values[project], database)
                                else
                                    null,
                            contact = if (contact >= 0) values[contact] else null,
                            number = if (number >= 0) values[number] else null,
                            memo = if (memo >= 0) values[memo] else null,
                            isConfirmed = isConfirmed >= 0 && values[isConfirmed].trim()
                                .isNotBlank()
                        )
                        database.transactionDao.add(transaction)

                        // Tags
                        if (tags >= 0) {
                            for (tag in values[tags].replace("|", ",").split(',')
                                .filter { it.isNotBlank() }) {
                                resolveTag(tag, database)
                                database.tagDao.addTransactionTag(Uuid.new(), transaction.id, tag)
                            }
                        }

                        //Location
                        if (location >= 0) {
                            val items = values[location].split(';').filter { it.isNotBlank() }
                                .map { it.toDouble() }
                            if (items.size > 1)
                                database.transactionDao.add(
                                    TransactionLocation(
                                        id = Uuid.new(),
                                        transactionId = transaction.id,
                                        latitude = items[0],
                                        longitude = items[1],
                                        accuracy = if (items.size > 2) items[2] else 0.0
                                    )
                                )
                        }

                        val transferMatch = if (category >= 0) regex.find(values[category]) else null
                        if (transferMatch != null && transferMatch.groupValues.size > 1) {
                            ++transfersCount
                            val otherTransaction = Transaction(
                                id = Uuid.new(),
                                receiverId = transaction.receiverId,
                                date = transaction.date,
                                accountId = rAccounts[transferMatch.groupValues[1]]
                                    ?: throw Exception("Account \"${transferMatch.groupValues[1]}\" was not found"),
                                amount = -transaction.amount,
                                categoryId = transaction.categoryId,
                                projectId = transaction.projectId,
                                contact = transaction.contact,
                                number = transaction.number,
                                memo = transaction.memo,
                                isConfirmed = transaction.isConfirmed,
                                otherTransactionId = transaction.id
                            )
                            database.transactionDao.add(otherTransaction)
                            transaction.otherTransactionId = otherTransaction.id
                            database.transactionDao.update(transaction)
                        }
                    }
                    progress(++row)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw Exception("Row $fileRow: ${e.message}", e)
            }
        }

        return ImportStatistics(
            accounts.count { !it.useExistingAccount },
            transactionsCount,
            splitsCount,
            transfersCount
        )
    }

    /*
    fun importData(database: IMoneyWalletDatabase, inputStream: InputStream, job: Job) {
        csvReader().open(inputStream) {
            val headers = this.readNext() ?: throw Exception("No headers found")

            val receiver = headers.indexOf("Receiver")
            val date = headers.indexOf("Date")
            val account = headers.indexOf("Account")
            val amount = headers.indexOf("Amount")
            val category = headers.indexOf("Category")
            val project = headers.indexOf("Project")
            val contact = headers.indexOf("Contact")
            val number = headers.indexOf("Number")
            val memo = headers.indexOf("Notes")
            val isConfirmed = headers.indexOf("Confirmation")
            val tags = headers.indexOf("Tags")
            val location = headers.indexOf("Location")

            if (account < 0)
                throw Exception("No headers found (account)")
            if (amount < 0)
                throw Exception("No headers found (amount)")
            if (date < 0)
                throw Exception("No headers found (date)")

            database.runInTransaction {
                var transaction: Transaction? = null
                while (job.isActive) {
                    val values = readNext() ?: break

                    if (values[account].isBlank()) {
                        if (transaction == null)
                            throw Exception("Found split without transaction")

                        val splitAmount = resolveAmount(values[amount])
                        val split = Split(
                            amount = splitAmount,
                            categoryId = if (category >= 0) resolveCategory(
                                values[category],
                                splitAmount,
                                database
                            ) else null,
                            projectId = if (project >= 0) resolveProject(
                                values[project],
                                database
                            ) else null,
                            memo = if (memo >= 0) values[memo] else null,
                            transactionId = transaction.id
                        )
                        database.transactionDao.add(split)
                    } else {
                        val transactionAmount = resolveAmount(values[amount])
                        transaction = Transaction(
                            receiverId = if (receiver >= 0) resolveReceiver(
                                values[receiver],
                                database
                            ) else null,
                            date = resolveDate(values[date])
                                ?: throw Exception("Error parsing date \"${values[date]}\""),
                            accountId = resolveAccount(values[account], database)
                                ?: throw Exception("Account \"${values[account]}\" was not found"),
                            amount = transactionAmount,
                            categoryId = if (category >= 0) resolveCategory(
                                values[category],
                                transactionAmount,
                                database
                            ) else null,
                            projectId = if (project >= 0) resolveProject(
                                values[project],
                                database
                            ) else null,
                            contact = if (contact >= 0) values[contact] else null,
                            number = if (number >= 0) values[number] else null,
                            memo = if (memo >= 0) values[memo] else null,
                            isConfirmed = isConfirmed >= 0 && values[isConfirmed].trim()
                                .isNotBlank()
                        )
                        database.transactionDao.add(transaction)

                        // Tags
                        if (tags >= 0) {
                            for (tag in values[tags].split(',')) {
                                resolveTag(tag, database)
                                database.tagDao.addTag(transaction.id, tag)
                            }
                        }

                        //Location
                        if (location >= 0) {
                            val items = values[location].split(';').filter { it.isNotBlank() }
                                .map { it.toDouble() }
                            if (items.size > 1)
                                database.transactionDao.add(
                                    TransactionLocation(
                                        transactionId = transaction.id,
                                        latitude = items[0],
                                        longitude = items[1],
                                        accuracy = if (items.size > 2) items[2] else 0.0
                                    )
                                )
                        }
                    }
                }
            }
        }
    }
     */

    private fun resolveDate(value: String?): LocalDateTime? {
        if (value.isNullOrBlank())
            return null
        return try {
            defFormatter.parse(value).atTime(0, 0)
        } catch (ex: IllegalArgumentException) {
            try {
                if (!::dateFormat.isInitialized) {
                    dateFormat = if (value.split(' ').firstOrNull()?.length == 8)
                        defFormatterShortYear
                    else
                        defFormatterLongYear
                }
                val parsedDate = dateFormat.parse(value)
                parsedDate
            } catch (ex: IllegalArgumentException) {
                null
            }
        }
    }

    private fun resolveAmount(value: String?): BigDecimal {
        if (value.isNullOrBlank())
            return BigDecimal.ZERO
        return try {
            value
                .replace(Char(160).toString(), "")
                .replace(",", ".")
                .toBigDecimal(decimalMode = BigDecimalTypeConverter.DECIMAL_MODE)
        } catch (ex: Throwable) {
            crashLogger.logError(
                ex,
                "CsvDataImporter.resolveAmount",
                mutableMapOf("value" to value)
            )
            throw Exception("Error parsing amount \"$value\"", ex)
        }
    }

    private suspend fun resolveTag(name: String?, database: IMoneyWalletDatabase) {
        if (name.isNullOrBlank())
            return

        if (!database.tagDao.hasTag(name))
            database.tagDao.addTag(Tag(id = Uuid.new(), name = name))
    }
}
