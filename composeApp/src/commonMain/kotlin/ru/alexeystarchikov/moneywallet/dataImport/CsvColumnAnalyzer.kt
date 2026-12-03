package ru.alexeystarchikov.moneywallet.dataImport

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.csv.readCsvRecord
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
        val headers = source.peek().readCsvRecord(separator.first()) ?: return false
        val fields = headers.map { column ->
            try {
                DataField.valueOf(column)
            } catch (_: Throwable) {
                DataField.Ignore
            }
        }
        return fields.count { it != DataField.Ignore } > (headers.size / 2.0)
    }

    fun analyzeColumns(
        source: Source,
        separator: String
    ): List<FieldPositionInfo> {
        val result = mutableListOf<FieldPositionInfo>()

        val headers = source.readCsvRecord(separator.first()) ?: return emptyList()
        for ((index, column) in headers.withIndex()) {
            val field = try {
                val fld = DataField.valueOf(column)
                if (result.find { it.field == fld } == null)
                    fld
                else
                    DataField.Ignore
            } catch (_: Throwable) {
                DataField.Ignore
            }
            result.add(FieldPositionInfo(index, field, column))
        }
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

        if (skipFirstRow)
            source.readCsvRecord(separator.first()) ?: return Pair(emptyList(), 0)
        // Row numbers count CSV records (= spreadsheet rows), not text lines: a quoted multi-line cell is one row
        var fileRow = if (skipFirstRow) 1 else 0
        val columnsNeeded = listOfNotNull(accountField, categoryField, currencyField).maxOf { it.position + 1 }
        while (true) {
            val line = source.readCsvRecord(separator.first()) ?: break
            ++fileRow
            if (line.size == 1 && line[0].isBlank()) continue // blank line
            if (line.size < columnsNeeded)
                throw Exception("Row $fileRow: Expected at least $columnsNeeded columns, found ${line.size}")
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
