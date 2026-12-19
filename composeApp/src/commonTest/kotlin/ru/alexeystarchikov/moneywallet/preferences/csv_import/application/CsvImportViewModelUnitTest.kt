package ru.alexeystarchikov.moneywallet.preferences.csv_import.application

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.Buffer
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.CsvImportConfigurationStep
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class CsvImportViewModelUnitTest {
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var exportPreferenceAccessorMock: DataExportPreferenceAccessor
    private lateinit var crashLoggerMock: CrashLogger
    private lateinit var sut: CsvImportViewModel
    private val cash = Account(id = Uuid.random(), name = "Cash")
    private val savings = Account(id = Uuid.random(), name = "Savings", isOpen = false)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
            every { mainCurrency() } returns flowOf(Currency.UNKNOWN)
        }
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(listOf(cash, savings))
            everySuspend { all() } returns listOf(cash, savings)
        }
        databaseMock = mock {
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { accountDao } returns accountDaoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        exportPreferenceAccessorMock = mock()
        crashLoggerMock = mock(MockMode.autoUnit)

        val transactionPreferenceAccessorMock = mock<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        sut = CsvImportViewModel(
            databaseMock,
            exportPreferenceAccessorMock,
            transactionPreferenceAccessorMock,
            mock(MockMode.autofill),
            crashLoggerMock
        )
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

    private fun loadCsv() {
        sut.inputStream = Buffer().apply { writeString("Date,Amount\n2024-01-01,10\n") }
    }

    @Test
    fun `setNewFieldPosition should change field of matching position only`() = runTest {
        loadCsv()
        val before = sut.fieldsMapping.first()
        val target = before.first()

        sut.setNewFieldPosition(target, DataField.Notes)

        val after = sut.fieldsMapping.first()
        assertEquals(target.copy(field = DataField.Notes), after.first())
        assertEquals(before.drop(1), after.drop(1))
    }

    @Test
    fun `setNewFieldPosition with unknown position should keep state`() = runTest {
        loadCsv()
        val before = sut.fieldsMapping.first()
        val unknown = before.first().copy(position = 999)

        sut.setNewFieldPosition(unknown, DataField.Notes)

        assertEquals(before, sut.fieldsMapping.first())
    }

    @Test
    fun `init should start at welcome step with only next possible`() = runTest {
        sut.init()

        assertEquals(CsvImportConfigurationStep.WelcomeAndFileSelect, sut.stage.value)
        assertFalse(sut.hasPrev.value)
        assertTrue(sut.hasNext.value)
        assertFalse(sut.canDoPrev.value)
        assertFalse(sut.canDoNext.value)
    }

    @Test
    fun `setting input should move to file parameters and detect headers`() = runTest {
        loadCsv()

        assertEquals(CsvImportConfigurationStep.FileParameters, sut.stage.value)
        assertTrue(sut.hasPrev.value)
        assertTrue(sut.canDoPrev.value)
        assertTrue(sut.canDoNext.value)
        assertTrue(sut.skipFirstRow.value)
        assertEquals(2, sut.fieldsMapping.value.size)
    }

    @Test
    fun `goBack should return to welcome with next allowed when input set`() = runTest {
        loadCsv()

        sut.goBack()

        assertEquals(CsvImportConfigurationStep.WelcomeAndFileSelect, sut.stage.value)
        assertTrue(sut.canDoNext.value)
        assertEquals(sut.fieldsMapping.value.size, 2)
    }

    @Test
    fun `setSeparator should re-detect headers when skip not set manually`() = runTest {
        loadCsv()

        sut.setSeparator(";")

        assertEquals(";", sut.separator.value)
        assertTrue(sut.canDoNext.value)
        assertFalse(sut.skipFirstRow.value)
        assertEquals(1, sut.fieldsMapping.value.size)
    }

    @Test
    fun `setSeparator should keep manual skipFirstRow`() = runTest {
        loadCsv()
        sut.setSkipFirstRow(true)

        sut.setSeparator(";")

        assertTrue(sut.skipFirstRow.value)
    }

    @Test
    fun `failing account analysis should report error and finish`() = runTest {
        loadCsv()

        sut.goForward()

        assertEquals(CsvImportConfigurationStep.Finish, sut.stage.value)
        assertTrue(sut.errors.value.isNotEmpty())
        assertNull(sut.results.value)
        assertFalse(sut.canDoPrev.value)
        assertFalse(sut.canDoNext.value)
        verify { crashLoggerMock.logError(any<Throwable>(), "CsvImportViewModel.analyzeAccounts") }
    }

    private suspend fun loadAccountsCsv() {
        sut.inputStream = Buffer().apply { writeString("Account,Category\nWallet,Food\nCard,Food\n") }
        sut.goForward()
        sut.accountsMapping.first { it.isNotEmpty() } // analysis finishes off the main dispatcher
    }

    @Test
    fun `setAccountType should change only matching account`() = runTest {
        loadAccountsCsv()
        val before = sut.accountsMapping.value

        sut.setAccountType("Wallet", AccountType.Deposit)

        val after = sut.accountsMapping.value
        assertEquals(AccountType.Deposit, after.single { it.sourceName == "Wallet" }.type)
        assertEquals(before.filter { it.sourceName != "Wallet" }, after.filter { it.sourceName != "Wallet" })
    }

    @Test
    fun `setAccountName should change only matching account`() = runTest {
        loadAccountsCsv()
        val before = sut.accountsMapping.value

        sut.setAccountName("Wallet", "Pocket")

        val after = sut.accountsMapping.value
        assertEquals("Pocket", after.single { it.sourceName == "Wallet" }.name)
        assertEquals(before.filter { it.sourceName != "Wallet" }, after.filter { it.sourceName != "Wallet" })
    }

    @Test
    fun `setAccount should change existing account of matching account only`() = runTest {
        loadAccountsCsv()
        val before = sut.accountsMapping.value

        sut.setAccount("Wallet", savings.id).join()

        val after = sut.accountsMapping.value
        assertEquals(savings, after.single { it.sourceName == "Wallet" }.existingAccount)
        assertEquals(before.filter { it.sourceName != "Wallet" }, after.filter { it.sourceName != "Wallet" })
    }

    @Test
    fun `account setters with unknown name should keep state`() = runTest {
        loadAccountsCsv()
        val before = sut.accountsMapping.value

        sut.setAccountType("Missing", AccountType.Deposit)
        sut.setAccountName("Missing", "Pocket")

        assertEquals(before, sut.accountsMapping.value)
    }
}
