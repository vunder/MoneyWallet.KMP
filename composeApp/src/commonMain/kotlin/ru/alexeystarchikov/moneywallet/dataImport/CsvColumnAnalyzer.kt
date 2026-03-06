package ru.alexeystarchikov.moneywallet.dataImport

import androidx.collection.mutableObjectListOf
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import de.halfbit.csv.CsvWithHeader
import io.ktor.utils.io.readText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency

class CsvColumnAnalyzer {
    fun hasHeaders(
        source: Source,
        separator: String
    ): Boolean {
        val fields = mutableObjectListOf<DataField>()
        var headersSize = 0

        val csv = CsvWithHeader.fromCsvText(source.peek().readText())
            ?: return false
        headersSize = csv.header.size
        csv.header.forEach { column ->
            val field = try {
                DataField.valueOf(column.name)
            } catch (ex: Throwable) {
                DataField.Ignore
            }
            fields.add(field)
        }
//        csvReader { delimiter = separator.first() }.open(inputStream) {
//            val headers = readNext()!!
//            headersSize = headers.size
//            for (value in headers) {
//                val field = try {
//                    DataField.valueOf(value)
//                } catch (ex: Throwable) {
//                    DataField.Ignore
//                }
//                fields.add(field)
//            }
//        }
        return fields.size > (headersSize / 2.0)
    }

    fun analyzeColumns(
        source: Source,
        separator: String
    ): List<FieldPositionInfo> {
        val result = mutableListOf<FieldPositionInfo>()

        val csv = CsvWithHeader.fromCsvText(source.readText())
            ?: return emptyList()
        for (column in csv.header) {
            val field = try {
                val fld = DataField.valueOf(column.name)
                if (result.find { it.field == fld } == null)
                    fld
                else
                    DataField.Ignore
            } catch (ex: Throwable) {
                DataField.Ignore
            }
            result.add(FieldPositionInfo(column.index, field, column.name))
        }

//        csvReader { delimiter = separator.first() }.open(inputStream) {
//            val headers = readNext()!!
//            for ((index, value) in headers.withIndex()) {
//                val field = try {
//                    val fld = DataField.valueOf(value)
//                    if (result.find { it.field == fld } == null)
//                        fld
//                    else
//                        DataField.Ignore
//                } catch (ex: Throwable) {
//                    DataField.Ignore
//                }
//                result.add(FieldPositionInfo(index, field, value))
//            }
//        }
        return result
    }

    suspend fun analyzeAccounts(
        source: Source,
        separator: String,
        skipFirstRow: Boolean,
        clearDatabase: Boolean,
        fields: List<FieldPositionInfo>,
        database: IMoneyWalletDatabase
    ): Pair<List<ImportAccountInfo>, Int> {
        val result = mutableListOf<ImportAccountInfo>()
        val accountField = fields.firstOrNull { it.field == DataField.Account }
            ?: throw Exception("Couldn't find information for \"Account\" field. This field is required for import process")
//        val amountField = fields.firstOrNull { it.field == DataField.Amount }
//            ?: throw Exception("Couldn't find information for \"Amount\" field")
        val categoryField = fields.firstOrNull { it.field == DataField.Category }
            ?: throw Exception("Couldn't find information for \"Category\" field. This field is required for import process")
//        val dateField = fields.firstOrNull { it.field == DataField.Date }
//            ?: throw Exception("Couldn't find information for \"Date\" field")
        val currencyField = fields.firstOrNull { it.field == DataField.Currency }
        val mainCurrency = database.currencyDao.mainCurrency().first()
        val hasAccounts = database.accountDao.all.map { it.isNotEmpty() }.first()
        val regex = "^[\\s\\S]+\\[([\\s\\S]+)\\]$".toRegex()
        var rowsCount = 0
        val dbAccounts = database.accountDao.all()
        if (dbAccounts.isEmpty())
            return Pair(emptyList(), 0)
        val dbFirstAccount = dbAccounts.first()
        val dbCurrencies = database.currencyRepo.observeAll.first()

        val csv = CsvWithHeader.fromCsvText(source.readText())
            ?: return Pair(emptyList(), 0)
        csv.data.forEach { line ->
            ++rowsCount

            // Processing account
            val sourceAccount = line[accountField.position]
            val currency = currencyField?.let {
                val pattern = line[it.position]
                dbCurrencies.firstOrNull { c ->
                    c.isoCode.equals(pattern, true)
                            || c.name.equals(pattern, true)
                }
            } ?: run { mainCurrency }
            processAccount(
                dbAccounts,
                dbFirstAccount,
                sourceAccount,
                currency,
                clearDatabase,
                hasAccounts,
                result
            )
            //Adding account from transfer
            val category = line[categoryField.position]
            val transferMatch = regex.find(category)
            if (transferMatch != null)
                processAccount(
                    dbAccounts,
                    dbFirstAccount,
                    if (transferMatch.groupValues.size > 1) transferMatch.groupValues[1] else "",
                    mainCurrency,
                    clearDatabase,
                    hasAccounts,
                    result
                )
        }

//        csvReader { delimiter = separator.first() }.open(inputStream) {
//            if (skipFirstRow) {
//                readNext()
//                ++rowsCount
//            }
//
//            while (true) {
//                val line = readNext() ?: break
//                ++rowsCount
//
//                // Processing account
//                val sourceAccount = line[accountField.position]
//                val currency = currencyField?.let {
//                    val pattern = line[it.position]
//                    dbCurrencies.firstOrNull { c ->
//                        c.isoCode.equals(pattern, true)
//                                || c.name.equals(pattern, true)
//                    }
//                } ?: run { mainCurrency }
//                processAccount(
//                    dbAccounts,
//                    dbFirstAccount,
//                    sourceAccount,
//                    currency,
//                    clearDatabase,
//                    hasAccounts,
//                    result
//                )
//                //Adding account from transfer
//                val category = line[categoryField.position]
//                val transferMatch = regex.find(category)
//                if (transferMatch != null)
//                    processAccount(
//                        dbAccounts,
//                        dbFirstAccount,
//                        if (transferMatch.groupValues.size > 1) transferMatch.groupValues[1] else "",
//                        mainCurrency,
//                        clearDatabase,
//                        hasAccounts,
//                        result
//                    )
//            }
//        }
        return Pair(result, rowsCount)
    }

    private fun processAccount(
        accounts: List<Account>,
        firstAccount: Account?,
        sourceAccount: String,
        currency: Currency,
        clearDatabase: Boolean,
        hasAccounts: Boolean,
        infos: MutableList<ImportAccountInfo>
    ) {
        if (sourceAccount.isBlank() || infos.any { it.sourceName == sourceAccount })
            return

        val account = (if (!clearDatabase && hasAccounts)
            accounts.firstOrNull { it.name == sourceAccount }
        else
            null) ?: firstAccount

        infos.add(
            ImportAccountInfo(
                sourceName = sourceAccount,
                allowSelectExistingAccount = !clearDatabase && hasAccounts,
                useExistingAccount = !clearDatabase && hasAccounts
                        && accounts.any { it.name == sourceAccount },
                existingAccount = account!!,
                name = sourceAccount,
                type = AccountType.BankAccount,
                currency = currency,
                description = "",
                isOpen = true,
                startBalance = BigDecimal.zero(),
                startBalanceDate = currentLocalDateTime()
            )
        )
    }
}
