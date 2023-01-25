package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import kotlinx.coroutines.Job
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.io.InputStream
import java.math.BigDecimal
import java.util.*

class CsvDataImporter {
    fun importData(database: MoneyWalletDatabase, inputStream: InputStream, job: Job) {
        csvReader().open(inputStream) {
            this.readAllWithHeaderAsSequence().forEach {
                // Interrupting everything
                if (!job.isActive)
                    return@open

                val transaction = Transaction(
                    receiverId = resolveReceiver(it["Receiver"], database),
                    date = resolveDate(it["Date"]),
                    accountId = resolveAccount(it["Account"], database),
                    amount = resolveAmount(it["Amount"]),
                    categoryId = resolveCategory(it["Category"], database),
                    projectId = resolveProject(it["Project"], database),
                    contact = it["Contact"],
                    number = it["Number"],
                    memo = it["Memo"],
                    isConfirmed = !it["Confirmed"]?.trim().isNullOrBlank()
                )
                database.transactionDao.add(transaction)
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
}
