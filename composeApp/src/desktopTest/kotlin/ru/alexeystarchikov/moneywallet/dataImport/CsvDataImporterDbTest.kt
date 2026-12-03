package ru.alexeystarchikov.moneywallet.dataImport

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.io.Buffer
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CsvDataImporterDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val importer = CsvDataImporter("dd.MM.yyyy", mock<CrashLogger>(MockMode.autoUnit))
    private val basic = listOf(DataField.Date, DataField.Account, DataField.Amount)

    @AfterTest
    fun close() = database.close()

    private suspend fun count(sql: String): Long {
        var count = 0L
        database.statement(sql) { step(); count = getLong(0) }
        return count
    }

    private suspend fun rows(table: String) = count("SELECT count(*) FROM `$table`")

    private suspend fun import(
        fieldList: List<DataField>, vararg lines: String, skipFirstLine: Boolean = false, separator: Char = ','
    ): ImportStatistics {
        val fields = fieldList.mapIndexed { i, f -> FieldPositionInfo(i, f, "") }
        val csv = Buffer().apply { lines.forEach { writeString(it + "\n") } }
        lateinit var stats: ImportStatistics
        database.runInTransaction {
            stats = importer.importTransactions(csv, skipFirstLine, separator, database, emptyList(), fields, Job()) {}
        }
        return stats
    }

    private suspend fun error(fieldList: List<DataField>, vararg lines: String) =
        runCatching { import(fieldList, *lines) }.exceptionOrNull()?.message

    private suspend fun accountName() = database.accountDao.all().first().name

    @Test
    fun importsSplitsTagsLocationAndConfirmation() = runTest {
        val account = accountName()
        val tx = rows("Transaction"); val splits = rows("Split"); val tags = rows("TagTransaction"); val loc = rows("TransactionLocation")
        val stats = import(
            basic + listOf(DataField.Category, DataField.Notes, DataField.Tags, DataField.Location, DataField.Confirmation),
            "01.02.2026 10:00:00,$account,-30,Food,whole,\"a|b, \",50.1;14.4;3,x",
            ",,-10,Food,part1,,,",
            ",,-20,Food,part2,,,"
        )
        assertEquals(ImportStatistics(0, 1, 2, 0), stats)
        assertEquals(tx + 1, rows("Transaction"))
        assertEquals(splits + 2, rows("Split"))
        assertEquals(tags + 2, rows("TagTransaction"))
        assertEquals(loc + 1, rows("TransactionLocation"))
        assertEquals(1, count("SELECT IsConfirmed FROM `Transaction` WHERE Memo = 'whole'"))
    }

    @Test
    fun locationWithSingleValueIsIgnored() = runTest {
        val loc = rows("TransactionLocation")
        import(basic + DataField.Location, "01.02.2026 10:00:00,${accountName()},-1,50.1")
        assertEquals(loc, rows("TransactionLocation"))
    }

    @Test
    fun bracketedCategoryCreatesLinkedTransfer() = runTest {
        val account = accountName()
        val stats = import(basic + DataField.Category, "01.02.2026 10:00:00,$account,-10,Transfer [$account]")
        assertEquals(ImportStatistics(0, 1, 0, 1), stats)
        assertEquals(2, count("SELECT count(*) FROM `Transaction` WHERE OtherTransactionTransactionID IS NOT NULL"))
    }

    @Test
    fun parsesDateAndAmountFormats() = runTest {
        val account = accountName()
        val nbsp = Char(160)
        assertEquals(1, import(basic, "05.03.2026,$account,\"1${nbsp}234,5\"").transactions) // configured date-only format
        assertEquals(1, import(basic, "05.03.26  10:00:00,$account,").transactions) // short year, double space, blank amount
        assertEquals("Row 1: Error parsing date \"\"", error(basic, ",$account,1"))
    }

    @Test
    fun skipsHeaderAndBlankLines() = runTest {
        val account = accountName()
        assertEquals(1, import(basic, "Date,Account,Amount", "", "01.02.2026 10:00:00,$account,-1", skipFirstLine = true).transactions)
        assertEquals(ImportStatistics(0, 0, 0, 0), import(basic, skipFirstLine = true)) // empty file
    }

    @Test
    fun reportsStructuralErrors() = runTest {
        val account = accountName()
        assertEquals("Row 1: Found split without transaction", error(basic, ",,-1"))
        assertEquals("Row 1: Account \"Nope\" was not found", error(basic, "01.02.2026 10:00:00,Nope,-1"))
        assertEquals(
            "Row 1: Account \"Nope\" was not found",
            error(basic + DataField.Category, "01.02.2026 10:00:00,$account,-1,[Nope]")
        )
    }

    @Test
    fun importAccountsCreatesOnlyNewAccounts() = runTest {
        val existing = database.accountDao.all().first()
        val currency = assertNotNull(database.currencyDao.get(existing.currencyId))
        fun info(name: String, useExisting: Boolean, balance: Int) = ImportAccountInfo(
            name, true, useExisting, existing, name, AccountType.Cash, currency, "", true,
            BigDecimal.fromInt(balance), LocalDateTime(2026, 1, 1, 0, 0)
        )
        val accounts = rows("Account"); val tx = rows("Transaction")
        val infos = listOf(info("New1", false, 100), info("New2", false, 0), info("Old", true, 100))
        importer.importAccounts(database, infos, Job())
        assertEquals(accounts + 2, rows("Account"))
        assertEquals(tx + 1, rows("Transaction")) // only a positive start balance adds an initial transaction
        assertEquals(existing, infos[2].existingAccount)
        assertEquals("New1", infos[0].existingAccount.name)
    }
}
