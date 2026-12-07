package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ProvideTestPlatformLocals
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountEditScreenUITest {

    @Test
    fun rendersWithoutCrashWhenCreatingNewAccount() = runComposeUiTest {
        setEditor(createViewModel(), UnsavedChangesGuard())
    }

    @Test
    fun reportsUnsavedChangesToTheGuard() = runComposeUiTest {
        val vm = createViewModel()
        val guard = UnsavedChangesGuard()
        setEditor(vm, guard)
        waitForIdle()
        assertFalse(guard.hasChanges)

        vm.setName("Cash")
        waitForIdle()

        assertTrue(guard.hasChanges)
    }

    private fun createViewModel(): AccountEditViewModel {
        val currency = Currency(id = Uuid.random(), name = "USD", isoCode = "USD", isMain = true)
        val now = LocalDateTime(2026, 6, 21, 18, 23)

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(currency))
        }
        val dbMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }
        // preserveDecimalsFlow used directly in balanceText/creditLimit/overdraft combines;
        // autofill returns null for Flow<Boolean> — must stub explicitly
        val txPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        val dateFormatUseCaseMock = mock<DateFormatUseCase>() {
            every { invoke(any()) } calls { (date: LocalDateTime) -> FormattedDate(date, "") }
        }
        val timeServiceMock = mock<TimeService> {
            every { getLocalDateTime() } returns now
        }

        return AccountEditViewModel(
            database = dbMock,
            preferenceAccessor = txPrefsMock,
            dashboardStorage = mock(MockMode.autofill),
            savedStateHandle = SavedStateHandle(),
            dateFormatUseCase = dateFormatUseCaseMock,
            widgetHelper = mock(MockMode.autofill),
            platform = mock(MockMode.autofill),
            timeService = timeServiceMock
        )
    }

    private fun ComposeUiTest.setEditor(vm: AccountEditViewModel, guard: UnsavedChangesGuard) {
        setContent {
            ProvideTestPlatformLocals {
                CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                    AccountEditScreen(
                        viewModel = vm,
                        onAmountClick = {},
                        onInterestClick = {},
                        onInterestTierFromClick = {},
                        onIncomeTaxClick = {},
                        onCreditLimitClick = {},
                        onOverdraftClick = {},
                        unsavedChangesGuard = guard,
                        onGoBack = {}
                    )
                }
            }
        }
    }
}
