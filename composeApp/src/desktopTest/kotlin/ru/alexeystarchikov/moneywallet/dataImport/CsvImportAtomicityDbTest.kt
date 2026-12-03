package ru.alexeystarchikov.moneywallet.dataImport

import androidx.room3.Room
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** #50: a failing row must roll back the whole import, as CsvImportViewModel.startImport runs it. */
class CsvImportAtomicityDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    private suspend fun count(table: String): Long {
        var count = 0L
        database.statement("SELECT count(*) FROM `$table`") { step(); count = getLong(0) }
        return count
    }

    @Test
    fun failingRowLeavesDatabaseUntouched() = runTest {
        val account = database.accountDao.all().first().name
        val tables = listOf("Account", "Transaction", "Category", "Receiver")
        val before = tables.associateWith { count(it) }
        val csv = Buffer().apply {
            writeString("01.02.2026 10:00:00,$account,-10,Shop\n")
            writeString("not a date,$account,-5,Shop\n")
        }
        val fields = listOf(DataField.Date, DataField.Account, DataField.Amount, DataField.Receiver)
            .mapIndexed { i, f -> FieldPositionInfo(i, f, "") }

        assertFails {
            database.runInTransaction {
                database.clearAllExceptCurrencies()
                val importer = CsvDataImporter("dd.MM.yyyy")
                importer.importTransactions(csv, false, ',', database, emptyList(), fields, Job()) {}
            }
        }

        assertEquals(before, tables.associateWith { count(it) })
    }

    @Test
    fun cancelledImportLeavesDatabaseUntouched() = runTest {
        val account = database.accountDao.all().first().name
        val before = count("Transaction")
        val csv = Buffer().apply { writeString("01.02.2026 10:00:00,$account,-10\n") }
        val fields = listOf(DataField.Date, DataField.Account, DataField.Amount).mapIndexed { i, f -> FieldPositionInfo(i, f, "") }

        assertFails {
            database.runInTransaction {
                CsvDataImporter("dd.MM.yyyy")
                    .importTransactions(csv, false, ',', database, emptyList(), fields, Job().apply { cancel() }) {}
            }
        }

        assertEquals(before, count("Transaction"))
    }

    @Test
    fun errorNamesFileRowAndReason() = runTest {
        val account = database.accountDao.all().first().name
        val fields = listOf(DataField.Date, DataField.Account, DataField.Amount).mapIndexed { i, f -> FieldPositionInfo(i, f, "") }
        suspend fun importError(vararg lines: String): String? = runCatching {
            database.runInTransaction {
                CsvDataImporter("dd.MM.yyyy").importTransactions(
                    Buffer().apply { lines.forEach { writeString(it + "\n") } }, true, ',', database, emptyList(), fields, Job()
                ) {}
            }
        }.exceptionOrNull()?.message

        assertEquals(
            "Row 4: Error parsing date \"31/02/26\"",
            importError("Date,Account,Amount", "01.02.2026 10:00:00,$account,-10", "", "31/02/26,$account,-5")
        )
        assertEquals(
            "Row 2: Error parsing amount \"12abc\"",
            importError("Date,Account,Amount", "01.02.2026 10:00:00,$account,12abc")
        )
        assertEquals(
            "Row 2: Expected at least 3 columns, found 2",
            importError("Date,Account,Amount", "01.02.2026 10:00:00,$account")
        )
        val withLocation = listOf(DataField.Date, DataField.Account, DataField.Amount, DataField.Location)
            .mapIndexed { i, f -> FieldPositionInfo(i, f, "") }
        val locationError = runCatching {
            database.runInTransaction {
                CsvDataImporter("dd.MM.yyyy").importTransactions(
                    Buffer().apply { writeString("01.02.2026 10:00:00,$account,-1,north;1\n") }, false, ',', database, emptyList(), withLocation, Job()
                ) {}
            }
        }.exceptionOrNull()?.message
        assertEquals("Row 1: Error parsing location \"north;1\"", locationError)
    }
}
