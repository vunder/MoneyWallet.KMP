package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room3.Room
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.services.TempFileSaver
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ExportToDataViewModelDbTest {
    private val dir: File = createTempDirectory("export-test").toFile()
    private val database =
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    private val dialogResult = CompletableDeferred<Boolean>()
    private val offeredFiles = mutableListOf<Path>()
    private lateinit var viewModel: ExportToDataViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = ExportToDataViewModel(
            database = MoneyWalletDatabase(database),
            exportPreferenceAccessor = mock<DataExportPreferenceAccessor>(MockMode.autofill) {
                every { exportDateFormatFlow } returns flowOf("dd.MM.yyyy")
                every { exportDecimalSeparatorFlow } returns flowOf(".")
                every { exportGroupSeparatorFlow } returns flowOf("")
                every { exportFieldsOrderFlow } returns flowOf(null)
            },
            appPreferenceAccessor = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
                every { showClosedAccountsFlow } returns flowOf(true)
            },
            savedStateHandle = SavedStateHandle(),
            accountModelFactory = mock(MockMode.autofill),
            fileManager = mock<FileManager>(MockMode.autofill) {
                every { getExportsFolder() } returns Path(dir.path)
            },
            crashLogger = mock(MockMode.autofill),
            tempFileSaver = TempFileSaver(
                dialog = { file, _ ->
                    offeredFiles.add(file)
                    dialogResult.await()
                },
                databasePreferences = mock(MockMode.autofill),
                timeService = mock(MockMode.autofill),
                crashLogger = mock(MockMode.autofill),
                showError = {}
            )
        )
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        database.close()
        dir.deleteRecursively()
    }

    @Test
    fun `completed export should be offered for saving once and stay pending until the dialog closes`() {
        runBlocking {
            val completed = exportToCsv()

            viewModel.saveExportedFile(completed)
            viewModel.saveExportedFile(completed)

            assertEquals(listOf(completed.file), offeredFiles)
            assertEquals<DataExportState>(DataExportState.None, viewModel.dataExportState.value)
            assertTrue(File(completed.file.toString()).exists())

            dialogResult.complete(true)

            assertFalse(File(completed.file.toString()).exists())
        }
    }

    @Test
    fun `leaving the export screen should not abort a pending save`() {
        runBlocking {
            val completed = exportToCsv()
            viewModel.saveExportedFile(completed)

            viewModel.viewModelScope.cancel()

            assertTrue(File(completed.file.toString()).exists())
            dialogResult.complete(true)
            assertFalse(File(completed.file.toString()).exists())
        }
    }

    private suspend fun exportToCsv(): DataExportState.ExportCompleted {
        viewModel.launchCsvExport()
        return withTimeout(30.seconds) {
            viewModel.dataExportState.first {
                it is DataExportState.ExportCompleted || it is DataExportState.ExportError
            }
        } as DataExportState.ExportCompleted
    }
}
