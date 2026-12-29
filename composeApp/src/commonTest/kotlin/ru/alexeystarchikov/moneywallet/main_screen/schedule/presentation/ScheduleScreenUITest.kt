package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_group_expired
import moneywallet.composeapp.generated.resources.schedule_group_week
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customLightColors
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class ScheduleScreenUITest {
    // Tuesday
    private var today = LocalDate(2025, 3, 25)
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }
    private var expired = ""
    private var thisWeek = ""

    @Test
    fun returningToForegroundOnNextDayMarksScheduleAsDueToday() = runComposeUiTest {
        setSchedules(dueOn = LocalDateTime(2025, 3, 26, 0, 0))
        assertEquals(customLightColors.amountPositiveColor, stripeColor())

        resumeOn(LocalDate(2025, 3, 26))

        assertEquals(customLightColors.todayColor, stripeColor())
    }

    @Test
    fun returningToForegroundOnNextDayMovesUnpaidScheduleToExpired() = runComposeUiTest {
        setSchedules(dueOn = LocalDateTime(2025, 3, 25, 0, 0))
        onNodeWithText(thisWeek, substring = true).assertIsDisplayed()

        resumeOn(LocalDate(2025, 3, 26))

        onNodeWithText(expired, substring = true).assertIsDisplayed()
        onNodeWithText(thisWeek, substring = true).assertDoesNotExist()
        assertEquals(customLightColors.amountNegativeColor, stripeColor())
    }

    private fun ComposeUiTest.resumeOn(date: LocalDate) {
        runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        today = date
        runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        waitForIdle()
    }

    /** The stripe starts after the 8.dp padding of the row and is 10.dp wide */
    private fun ComposeUiTest.stripeColor(): Color {
        val pixels = onNodeWithText("Rent", substring = true).captureToImage().toPixelMap()
        val x = ((8 + 2) * density.density).toInt()
        return pixels[x, pixels.height / 2]
    }

    private fun ComposeUiTest.setSchedules(dueOn: LocalDateTime) {
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        val currency = Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)
        val schedule = ScheduleDetails(
            transaction = ScheduledTransaction(id = Uuid.random(), date = dueOn, nextPayDate = dueOn),
            receiverName = "Rent",
            currencyID = currency.id,
            currency = currency,
            tags = emptyList()
        )
        val scheduleDaoMock = mock<ScheduledTransactionDao>(MockMode.autofill) {
            every { getScheduleDetails() } returns flowOf(listOf(schedule))
        }
        val currencyRateDaoMock = mock<CurrencyRateDao> {
            every { latestRates() } returns flowOf(emptyList())
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { mainCurrency } returns MutableStateFlow(currency)
        }
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { all } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
            every { currencyRepo } returns currencyRepoMock
        }
        val viewModel = ScheduledTransactionsViewModel(
            database = dbMock,
            confirmationsPreferenceAccessor = mock<ConfirmationsPreferenceAccessor>(MockMode.autofill) {
                every { scheduledTransactionExecutionFlow } returns flowOf(false)
            },
            transactionPrefsAccessor = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
                every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
                every { dateFormatFlow } returns flowOf("dd.MM")
                every { preserveDecimalsFlow } returns flowOf(false)
            },
            memoProcessor = mock(MockMode.autofill),
            overdueCalculator = mock<ScheduleOverdueCalculator> {
                every { invoke(any(), any()) } returns ScheduleOverdue.Today
            },
            timeService = mock<TimeService> {
                every { getLocalDate() } calls { today }
            },
            platform = mock<Platform>(MockMode.autofill) {
                every { firstDayOfWeek } returns 1
            }
        )
        setContent {
            expired = stringResource(Res.string.schedule_group_expired)
            thisWeek = stringResource(Res.string.schedule_group_week)
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ScheduleScreen(
                    viewModel = viewModel,
                    onEditSchedule = {},
                    onEditAndExecuteSchedule = {},
                    onDuplicateSchedule = {},
                    onScheduleHistory = {}
                )
            }
        }
        waitForIdle()
    }
}
