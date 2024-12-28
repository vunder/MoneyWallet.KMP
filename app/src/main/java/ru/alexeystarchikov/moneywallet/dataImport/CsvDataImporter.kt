package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import kotlinx.coroutines.Job
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import java.io.InputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class CsvDataImporter {
    private val defFormatterLongYear = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
    private val defFormatterShortYear = SimpleDateFormat("dd.MM.yy HH:mm:ss", Locale.getDefault())
    private lateinit var dateFormat: SimpleDateFormat

    fun importAccounts(database: MoneyWalletDatabase, accounts: List<ImportAccountInfo>, job: Job) {
        for (account in accounts.filter { !it.useExistingAccount }) {
            if (job.isCancelled || job.isCompleted)
                return

            account.existingAccount = Account(
                name = account.name,
                type = account.type,
                currencyId = account.currency.id,
                description = account.description
            )
            database.accountDao.add(account.existingAccount)
            if (account.startBalance > BigDecimal.ZERO) {
                database.transactionDao.add(
                    Transaction(
                        date = currentLocalDateTime(),
                        accountId = account.existingAccount.id,
                        isConfirmed = true,
                        memo = "Initial balance"
                    )
                )
            }
        }
    }

    fun importTransactions(
        inputStream: InputStream,
        skipFirstLine: Boolean,
        separator: Char,
        database: MoneyWalletDatabase,
        accounts: List<ImportAccountInfo>,
        fields: List<FieldPositionInfo>,
        job: Job,
        progress: (Int) -> Unit
    ): ImportStatistics {
        var transactionsCount = 0
        var splitsCount = 0
        var transfersCount = 0
        csvReader { delimiter = separator }.open(inputStream) {
            var row = 0
            if (skipFirstLine) {
                readNext()
                progress(++row)
            }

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
            val rAccounts = accounts.associate { it.sourceName to it.existingAccount.id }
            val regex = "^[\\s\\S]+\\[([\\s\\S]+)\\]$".toRegex()

            var transaction: Transaction? = null
            while (job.isActive) {
                val values = readNext() ?: break

                if (values[account].isBlank()) {
                    if (transaction == null)
                        throw Exception("Found split without transaction")

                    ++splitsCount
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
                    ++transactionsCount
                    val transactionAmount = resolveAmount(values[amount])
                    transaction = Transaction(
                        receiverId = if (receiver >= 0) resolveReceiver(
                            values[receiver],
                            database
                        ) else null,
                        date = resolveDate(values[date])
                            ?: throw Exception("Error parsing date \"${values[date]}\""),
                        accountId = rAccounts[values[account]]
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
                        for (tag in values[tags].split(',').filter { it.isNotBlank() }) {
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

                    val transferMatch = regex.find(values[category])
                    if (transferMatch != null && transferMatch.groupValues.size > 1) {
                        ++transfersCount
                        val otherTransaction = Transaction(
                            receiverId = transaction.receiverId,
                            date = transaction.date,
                            accountId = rAccounts[transferMatch.groupValues[1]]
                                ?: throw Exception("Account \"${values[account]}\" was not found"),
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
        }

        return ImportStatistics(
            accounts.count { !it.useExistingAccount },
            transactionsCount,
            splitsCount,
            transfersCount
        )
    }

    /*
    fun importData(database: MoneyWalletDatabase, inputStream: InputStream, job: Job) {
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

    private fun resolveReceiver(name: String?, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val receiver = database.receiverDao.findExact(name) ?: run {
            val newReceiver = Receiver(name)
            database.receiverDao.add(newReceiver)
            newReceiver
        }
        return receiver.id
    }

    private fun resolveDate(value: String?): LocalDateTime? {
        if (value.isNullOrBlank())
            return null
        return try {
            LocalDateTime.parse(value)
        } catch (ex: IllegalArgumentException) {
            try {
                if (!::dateFormat.isInitialized) {
                    dateFormat = if (value.split(' ').firstOrNull()?.length == 8)
                        defFormatterShortYear
                    else
                        defFormatterLongYear
                }
                val parsedDate = dateFormat.parse(value)
                Instant.fromEpochMilliseconds(parsedDate.time).toLocalDateTime(TimeZone.currentSystemDefault())
            } catch (ex: IllegalArgumentException) {
                null
            }
        }
    }

    private fun resolveAccount(name: String?, database: MoneyWalletDatabase): Uuid? =
        database.accountDao.find(name)?.id

    private fun resolveAmount(value: String?): BigDecimal {
        if (value.isNullOrBlank())
            return BigDecimal.ZERO
        return value.replace(Char(160).toString(), "").toBigDecimal()
    }

    private fun resolveCategory(
        name: String?,
        amount: BigDecimal,
        database: MoneyWalletDatabase
    ): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var parentId: Uuid? = null
        var category: Category?
        for (i in parts.indices) {
            category =
                if (parentId != null)
                    database.categoryDao.findExact(parts[i], parentId)
                else
                    database.categoryDao.findExact(parts[i])
            if (category == null) {
                category = Category(parts[i], amount > BigDecimal.ZERO)
                category.parentId = parentId
                category.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                database.categoryDao.add(category)
            }
            parentId = category.id
        }
        return parentId

//        return database.categoryDao.findFullname(name)?.id
    }

    private fun resolveProject(name: String?, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var project = database.projectDao.findFullname(name)
        var parentId = project?.id
        if (project == null) {
            if (parts.size == 1) {
                project = Project(parts[0])
                database.projectDao.add(project)
                parentId = project.id
            } else {
                for (i in parts.indices) {
                    project =
                        if (parentId != null)
                            database.projectDao.findExact(parts[i], parentId)
                        else
                            database.projectDao.findExact(parts[i])
                    if (project == null) {
                        project = Project(parts[i], null)
                        project.parentId = parentId
                        project.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                        database.projectDao.add(project)
                    }
                    parentId = project.id
                }
            }
        }
        return parentId

        //        return database.projectDao.findFullname(name)?.id
    }

    private fun resolveTag(name: String?, database: MoneyWalletDatabase) {
        if (name.isNullOrBlank())
            return

        if (!database.tagDao.hasTag(name))
            database.tagDao.add(Tag(name))
    }
}
