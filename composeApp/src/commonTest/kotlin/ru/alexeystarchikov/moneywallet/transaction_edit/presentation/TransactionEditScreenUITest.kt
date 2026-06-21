package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.io.files.Path
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.new
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class TransactionEditScreenUITest {

    private fun buildViewModel(): TransactionEditViewModel {
        val tagDaoMock = mock<TagDao> {
            every { allTagsFlow } returns flowOf(emptyList())
        }
        val accountDaoMock = mock<AccountDao> {
            everySuspend { firstOpenId() } returns Uuid.new()
            every { all } returns MutableStateFlow(listOf(Account(balance = BigDecimal.ZERO)))
        }
        val transactionDaoMock = mock<TransactionDao> {
            every { getFlow(any()) } returns flowOf(null)
            everySuspend { getImages(any()) } returns emptyList()
        }
        val currencyDaoMock = mock<CurrencyDao> {
            everySuspend { getForAccount(any()) } returns null
            every { byId(any()) } returns flowOf(null)
        }
        val categoryDaoMock = mock<CategoryDao> {
            every { getFlow(any<Uuid>()) } returns flowOf(null)
        }
        val scheduledTransactionDaoMock = mock<ScheduledTransactionDao>(MockMode.autofill)
        val historyDaoMock = mock<HistoryScheduledTransactionDao>(MockMode.autofill)
        val dbMock = mock<IMoneyWalletDatabase> {
            every { tagDao } returns tagDaoMock
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { transactionDao } returns transactionDaoMock
            every { scheduledTransactionDao } returns scheduledTransactionDaoMock
            every { historyScheduledTransactionDao } returns historyDaoMock
            every { currencyDao } returns currencyDaoMock
            every { categoryDao } returns categoryDaoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body() }
        }
        // autofill returns empty defaults for any unstubbed flow, explicit stubs
        // override what the init blocks actually need
        val transactionPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { autoCorrectAmountFlow } returns MutableStateFlow(false)
            every { generateTransactionNumberFlow } returns flowOf(false)
            every { fieldsOrderFlow } returns flowOf(emptyList())
            every { preserveDecimalsFlow } returns flowOf(false)
            every { transactionAutoFillFlow } returns MutableStateFlow(false)
            // directly assigned in ViewModel (not stateIn), so autofill's null would NPE
            every { useLocationByDefaultFlow } returns flowOf(false)
            every { useContactsFlow } returns flowOf(false)
        }
        val appPrefsMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { lastUsedAccountIdFlow } returns flowOf(null)
            every { lastUsedTransferAccountIdFlow } returns flowOf(null)
            every { lastUsedCategoryIdFlow } returns flowOf(null)
            every { lastUsedProjectIdFlow } returns flowOf(null)
        }
        val categoryUiModelFactoryMock = mock<CategoryUiModelFactory> {
            every {
                from(any<Category>(), any())
            } calls { (category: Category, source: String?) ->
                if (category.isIncome)
                    CategoryUiModel.IncomeCategoryUiModel(Uuid.new(), "inc", source ?: "inc", "inc::full")
                else
                    CategoryUiModel.ExpenseCategoryUiModel(Uuid.new(), "exp", source ?: "exp", "exp::full")
            }
        }
        val fileManagerMock = mock<FileManager> {
            every { getCachePath(any(), any()) } calls { (name: String) -> Path("cache", name) }
            every { listFiles(any()) } returns emptyList()
        }
        val platformMock = mock<Platform>(MockMode.autofill) {
            every { getShortMonthNames() } returns (1..12).map { it.toString() }
        }
        return TransactionEditViewModel(
            savedStateHandle = SavedStateHandle(),
            database = dbMock,
            transactionPreferenceAccessor = transactionPrefsMock,
            appPreferenceAccessor = appPrefsMock,
            locationObserver = mock<LocationObserver>(),
            categoryUiModelFactory = categoryUiModelFactoryMock,
            splitDataModelFactory = mock<SplitDataModelFactory>(),
            contactsReader = mock<SystemContactsProvider>(),
            platform = platformMock,
            receiptInfoServiceFactory = mock<ReceiptInfoServiceFactory>(),
            memoProcessor = mock<MemoProcessor>(),
            fileManager = fileManagerMock,
            crashLogger = mock<CrashLogger>()
        )
    }

    private fun buildScanViewModel(): ScanQrCodeViewModel {
        val appPrefsMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { showQrScanIconFlow } returns flowOf(false)
            every { languageFlow } returns flowOf("en")
        }
        return ScanQrCodeViewModel(applicationPreferenceAccessor = appPrefsMock)
    }

    @Test
    fun rendersWithoutCrashInCreateMode() = runComposeUiTest {
        val viewModel = buildViewModel()
        val scanViewModel = buildScanViewModel()

        setContent {
            // TransactionEditParametersScreen and TransactionImagesScreen use koinInject
            KoinApplication(application = {
                modules(module {
                    single<PermissionsController> { mock(MockMode.autofill) }
                    single<FileManager> { mock(MockMode.autofill) }
                    single<AppServices> { mock(MockMode.autofill) }
                    single<CrashLogger> { mock(MockMode.autofill) }
                    single<ScanQrCodeLauncher> { mock(MockMode.autofill) }
                })
            }) {
                CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                    TransactionEditScreen(
                        viewModel = viewModel,
                        scanViewModel = scanViewModel,
                        onAmountChangeRequest = {},
                        onTransactionCategoryChangeRequest = {},
                        onReceiverChangeRequest = {},
                        onAccountSelectRequest = {},
                        onProjectSelectRequest = {},
                        onAddSplit = {},
                        onEditSplit = {},
                        onDuplicateSplit = {},
                        onCurrencyTransfer = {},
                        onTransactionImages = {},
                        onNavigateToFnsLogin = {},
                        onChangeLocation = {},
                        onGoBack = { _, _ -> }
                    )
                }
            }
        }
    }
}
