package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import kotlinx.coroutines.Job
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.*
import java.io.InputStream
import java.math.BigDecimal
import java.util.*

class CsvDataImporter {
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
            val isConfirmed = headers.indexOf("Confirmed")
            val tags = headers.indexOf("Tags")
            val location = headers.indexOf("Location")

            if (account < 0)
                throw Exception("No headers found (account)")
            if (amount < 0)
                throw Exception("No headers found (amount)")
            if (date < 0)
                throw Exception("No headers found (date)")

            var transaction: Transaction? = null

            while (job.isActive) {
                val values = readNext() ?: break

                if (values[account].isBlank()) {
                    if (transaction == null)
                        throw Exception("Found split without transaction")

                    val split = Split(
                        amount = resolveAmount(values[amount]),
                        categoryId = if (category >= 0) resolveCategory(
                            values[category],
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
                    transaction = Transaction(
                        receiverId = if (receiver >= 0) resolveReceiver(
                            values[receiver],
                            database
                        ) else null,
                        date = resolveDate(values[date]),
                        accountId = resolveAccount(values[account], database),
                        amount = resolveAmount(values[amount]),
                        categoryId = if (category >= 0) resolveCategory(
                            values[category],
                            database
                        ) else null,
                        projectId = if (project >= 0) resolveProject(
                            values[project],
                            database
                        ) else null,
                        contact = if (contact >= 0) values[contact] else null,
                        number = if (number >= 0) values[number] else null,
                        memo = if (memo >= 0) values[memo] else null,
                        isConfirmed = isConfirmed >= 0 && values[isConfirmed].trim().isNotBlank()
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

    private fun resolveReceiver(name: String?, database: MoneyWalletDatabase): UUID? {
        if (name.isNullOrBlank())
            return null
        return database.receiverDao.findExact(name)?.id
    }

    private fun resolveDate(value: String?): Date =
        DateTypeConverter.toDate(value)

    private fun resolveAccount(name: String?, database: MoneyWalletDatabase): UUID =
        database.accountDao.find(name)!!.id

    private fun resolveAmount(value: String?): BigDecimal {
        if (value.isNullOrBlank())
            return BigDecimal.ZERO
        return value.toBigDecimal()
    }

    private fun resolveCategory(name: String?, database: MoneyWalletDatabase): UUID? {
        if (name.isNullOrBlank())
            return null
        return database.categoryDao.findFullname(name)?.id
    }

    private fun resolveProject(name: String?, database: MoneyWalletDatabase): UUID? {
        if (name.isNullOrBlank())
            return null
        return database.projectDao.findFullname(name)?.id
    }

    private fun resolveTag(name: String?, database: MoneyWalletDatabase) {
        if (name.isNullOrBlank())
            return

        if (!database.tagDao.hasTag(name))
            database.tagDao.add(Tag(name))
    }
}
