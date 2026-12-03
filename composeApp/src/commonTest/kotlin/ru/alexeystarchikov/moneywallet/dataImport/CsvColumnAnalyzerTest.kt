package ru.alexeystarchikov.moneywallet.dataImport

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.readString
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CsvColumnAnalyzerTest {
    private fun source(text: String) = Buffer().apply { writeString(text) }

    @Test
    fun headerLineIsDetected() {
        assertTrue(CsvColumnAnalyzer().hasHeaders(source("Date;Account;Amount;Category\n"), ";"))
    }

    @Test
    fun dataLineIsNotHeader() {
        assertFalse(CsvColumnAnalyzer().hasHeaders(source("12.05.2024;Cash;-150;Food\n"), ";"))
    }

    @Test
    fun emptySourceHasNoHeaders() {
        assertFalse(CsvColumnAnalyzer().hasHeaders(source(""), ";"))
    }

    @Test
    fun hasHeadersDoesNotConsumeSource() {
        val src = source("Date;Account\n1;2\n")
        CsvColumnAnalyzer().hasHeaders(src, ";")
        assertEquals("Date;Account\n1;2\n", src.readString())
    }

    @Test
    fun hasHeadersRespectsSeparator() {
        assertTrue(CsvColumnAnalyzer().hasHeaders(source("Date,Account\n"), ","))
        assertFalse(CsvColumnAnalyzer().hasHeaders(source("Date,Account\n"), ";"))
    }

    @Test
    fun hasHeadersExactlyHalfMatchedIsFalse() {
        assertFalse(CsvColumnAnalyzer().hasHeaders(source("Date;Foo\n"), ";"))
    }

    @Test
    fun hasHeadersMoreThanHalfMatchedIsTrue() {
        assertTrue(CsvColumnAnalyzer().hasHeaders(source("Date;Account;Foo\n"), ";"))
    }

    @Test
    fun hasHeadersHandlesQuotedFields() {
        assertTrue(CsvColumnAnalyzer().hasHeaders(source("\"Date\";\"Account\"\n"), ";"))
    }

    @Test
    fun analyzeColumnsMapsNamesToFieldsWithPositions() {
        val result = CsvColumnAnalyzer().analyzeColumns(source("Date;Account;Amount\n"), ";")
        assertEquals(
            listOf(
                FieldPositionInfo(0, DataField.Date, "Date"),
                FieldPositionInfo(1, DataField.Account, "Account"),
                FieldPositionInfo(2, DataField.Amount, "Amount")
            ),
            result
        )
    }

    @Test
    fun analyzeColumnsUnknownNameIsIgnoredButNamePreserved() {
        val result = CsvColumnAnalyzer().analyzeColumns(source("Date;Whatever\n"), ";")
        assertEquals(FieldPositionInfo(1, DataField.Ignore, "Whatever"), result[1])
    }

    @Test
    fun analyzeColumnsDuplicateNameBecomesIgnore() {
        val result = CsvColumnAnalyzer().analyzeColumns(source("Date;Date\n"), ";")
        assertEquals(DataField.Date, result[0].field)
        assertEquals(FieldPositionInfo(1, DataField.Ignore, "Date"), result[1])
    }

    @Test
    fun analyzeColumnsUsesSeparator() {
        val result = CsvColumnAnalyzer().analyzeColumns(source("Date,Account\n"), ",")
        assertEquals(listOf(DataField.Date, DataField.Account), result.map { it.field })
    }

    @Test
    fun analyzeColumnsEmptySourceGivesEmptyList() {
        assertTrue(CsvColumnAnalyzer().analyzeColumns(source(""), ";").isEmpty())
    }

    private val main = Currency(name = "Dollar", isoCode = "USD")
    private val eur = Currency(name = "Euro", isoCode = "EUR")
    private val cash = Account(name = "Cash")
    private val fields = listOf(
        FieldPositionInfo(0, DataField.Account, "Account"),
        FieldPositionInfo(1, DataField.Category, "Category"),
        FieldPositionInfo(2, DataField.Currency, "Currency")
    )

    private fun db(accounts: List<Account> = listOf(cash)): IMoneyWalletDatabase =
        mock {
            every { currencyDao } returns mock { every { mainCurrency() } returns flowOf(main) }
            every { currencyRepo } returns mock { every { observeAll } returns flowOf(listOf(main, eur)) }
            every { accountDao } returns mock {
                every { all } returns flowOf(accounts)
                everySuspend { all() } returns accounts
            }
        }

    private suspend fun analyze(
        text: String,
        skipFirstRow: Boolean = false,
        fields: List<FieldPositionInfo> = this.fields
    ) = CsvColumnAnalyzer().analyzeAccounts(source(text), ";", skipFirstRow, false, fields, db())

    @Test
    fun analyzeAccountsWithoutAccountFieldThrows() = runTest {
        assertFailsWith<Exception> { analyze("", fields = fields.filter { it.field != DataField.Account }) }
    }

    @Test
    fun analyzeAccountsWithoutCategoryFieldThrows() = runTest {
        assertFailsWith<Exception> { analyze("", fields = fields.filter { it.field != DataField.Category }) }
    }

    @Test
    fun analyzeAccountsSkipFirstRowChangesRowsCount() = runTest {
        val text = "Account;Category;Currency\nCash;Food;USD\n"
        assertEquals(1, analyze(text, skipFirstRow = true).second)
        assertEquals(2, analyze(text, skipFirstRow = false).second)
    }

    @Test
    fun analyzeAccountsSkipsBlankLines() = runTest {
        assertEquals(2, analyze("Cash;Food;USD\n\nCash;Food;USD\n").second)
    }

    @Test
    fun analyzeAccountsTransferCategoryAddsOtherAccount() = runTest {
        val (accounts, _) = analyze("Cash;Transfer [Other];USD\n")
        assertEquals(listOf("Cash", "Other"), accounts.map { it.sourceName })
    }

    @Test
    fun analyzeAccountsResolvesCurrencyByIsoCode() = runTest {
        val (accounts, _) = analyze("Cash;Food;eur\n")
        assertEquals(eur, accounts.single().currency)
    }

    @Test
    fun analyzeAccountsUnknownCurrencyFallsBackToMain() = runTest {
        val (accounts, _) = analyze("Cash;Food;XXX\n")
        assertEquals(main, accounts.single().currency)
    }

    @Test
    fun analyzeAccountsShortRowNamesRow() = runTest {
        val error = assertFailsWith<Exception> { analyze("Account;Category;Currency\nCash;Food;USD\n\nCash\n", skipFirstRow = true) }
        assertEquals("Row 4: Expected at least 3 columns, found 1", error.message)
    }

    @Test
    fun analyzeAccountsCountsMultiLineCellAsOneRow() = runTest {
        // Row numbers follow spreadsheet rows (records), not text lines
        val error = assertFailsWith<Exception> { analyze("Cash;\"Food\nand more\";USD\nCash\n") }
        assertEquals("Row 2: Expected at least 3 columns, found 1", error.message)
    }
}
