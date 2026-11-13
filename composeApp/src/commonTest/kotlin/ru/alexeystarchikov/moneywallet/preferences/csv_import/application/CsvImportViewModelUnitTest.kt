package ru.alexeystarchikov.moneywallet.preferences.csv_import.application

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class CsvImportViewModelUnitTest {
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var exportPreferenceAccessorMock: DataExportPreferenceAccessor
    private lateinit var crashLoggerMock: CrashLogger
    private lateinit var sut: CsvImportViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
        }
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        databaseMock = mock {
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { accountRepo } returns AccountRepository(accountDaoMock)
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        exportPreferenceAccessorMock = mock()
        crashLoggerMock = mock()

        sut = CsvImportViewModel(databaseMock, exportPreferenceAccessorMock, crashLoggerMock)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setClearDatabase should update state`() = runTest {
        sut.setClearDatabase(true).join()

        assertEquals(true, sut.clearDatabase.value)
    }

    @Test
    fun `setClearDatabase with false should update state`() = runTest {
        sut.setClearDatabase(false)

        assertEquals(false, sut.clearDatabase.value)
    }

    @Test
    fun `setSkipFirstRow should update state`() = runTest {
        sut.setSkipFirstRow(true)

        assertEquals(true, sut.skipFirstRow.value)
    }

    @Test
    fun `setSeparator with blank should not allow next`() = runTest {
        sut.setSeparator("")

        assertFalse(sut.canDoNext.value)
    }

    @Test
    fun `importStatus should be None initially`() = runTest {
        assertEquals(ImportProgressStatus.None, sut.importStatus.value)
    }

    @Test
    fun `importProgress should be 0 initially`() = runTest {
        assertEquals(0, sut.importProgress.value)
    }
}
