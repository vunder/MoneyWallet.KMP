package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.room3.Room
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.AppServices
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Partial reset over a real database: SQLite limits, e.g. on VACUUM, do not show up with mocks. */
@OptIn(ExperimentalCoroutinesApi::class)
class DatabaseResetDbTest {
    private val dir: File = createTempDirectory("reset-test").toFile()
    private val databasePath = File(dir, "moneywallet.sqlite").path
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.databaseBuilder<MoneyWalletDatabaseInternal>(databasePath))
    )
    private val appServices = mock<AppServices>(MockMode.autofill)

    private lateinit var sut: DatabasePreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        sut = DatabasePreferencesViewModel(
            dbPreferenceAccessor = mock(MockMode.autofill),
            syncPreferenceAccessor = mock(MockMode.autofill) { every { syncEnabledFlow } returns flowOf(false) },
            appPreferenceAccessor = mock(MockMode.autofill),
            authenticator = mock { every { state } returns emptyFlow() },
            database = database,
            workDb = mock { every { workDao } returns mock(MockMode.autofill) },
            platform = mock(MockMode.autofill),
            backupJob = mock(),
            fileManager = mock { every { getDatabasePath(any()) } returns Path(databasePath) },
            dbBuilderFactory = mock(),
            appServices = appServices,
            backgroundWorkerHelper = mock(),
            customReportStorageProvider = mock(),
            preferencesToRestore = emptyList(),
            dashboardStorage = mock(MockMode.autofill),
            widgetHelper = mock(),
            crashLogger = mock(MockMode.autofill),
            dataStoreFactory = mock(MockMode.autofill),
            syncStatusProvider = mock(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
        dir.deleteRecursively()
    }

    private suspend fun count(table: String): Long {
        var count = 0L
        database.statement("SELECT count(*) FROM `$table`") { step(); count = getLong(0) }
        return count
    }

    @Test
    fun `partial reset deletes the selected data only and restarts the app`() = runTest {
        val accounts = count("Account")
        assertTrue(accounts > 0)
        assertTrue(count("Category") > 0)

        sut.resetDatabase(DatabaseResetHelper().apply { categoriesData = true }).join()

        assertEquals(0, count("Category"))
        assertEquals(accounts, count("Account"))
        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }

    @Test
    fun `reset of every kind of data empties their tables and restarts the app`() = runTest {
        sut.resetDatabase(DatabaseResetHelper().apply {
            accountsData = true
            groupsData = true
            transactionsData = true
            imagesData = true
            receiversData = true
            categoriesData = true
            projectsData = true
            scheduleData = true
            budgetsData = true
            currenciesData = true
        }).join()

        listOf("Account", "Category", "Currency", "CurrencyRate").forEach { assertEquals(0, count(it), it) }
        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }
}
