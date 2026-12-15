package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTier
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountEditViewModelUnitTest {
    private lateinit var accountFlow: MutableSharedFlow<Account?>
    private lateinit var accountDaoMock: AccountDao
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var savedStateHandlerMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory
    private lateinit var platformMock: Platform
    private lateinit var dashboardStorageMock: DashboardTotalsStorage
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var scheduledDaoMock: ScheduledTransactionDao

    private lateinit var sut: AccountEditViewModel

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @BeforeTest
    fun setup() {
        // viewModelScope state must follow setters synchronously; the real desktop Main thread races the assertions
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accountFlow = MutableSharedFlow(1)
        accountDaoMock = mock(MockMode.autofill) {
            every { getLive(any()) } returns accountFlow
        }
        transactionDaoMock = mock(MockMode.autofill) {
            everySuspend { getSplits(any()) } returns emptyList()
        }
        scheduledDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { transactionDao } returns transactionDaoMock
            every { currencyRepo } returns mock(MockMode.autofill)
            every { scheduledTransactionDao } returns scheduledDaoMock
            every { tagDao } returns mock {
                everySuspend { getTags(any()) } returns emptyList()
            }
        }

        savedStateHandlerMock = SavedStateHandle()
        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill)
        accountUiModelFactoryMock = mock(MockMode.autofill)
        val dateFormatUseCaseMock = mock<DateFormatUseCase>() {
            every { invoke(any()) } calls { (date: LocalDateTime) -> FormattedDate(date, "") }
        }
        platformMock = mock()
        val now = LocalDateTime(2026, 6, 21, 18, 23)
        val timeServiceMock = mock<TimeService> {
            every { getLocalDateTime() } returns now
        }

        dashboardStorageMock = mock(MockMode.autofill)
        widgetHelperMock = mock(MockMode.autofill)
        sut = AccountEditViewModel(
            databaseMock,
            transactionPrefsAccessorMock,
            dashboardStorageMock,
            savedStateHandlerMock,
            dateFormatUseCaseMock,
            widgetHelperMock,
            platformMock,
            timeServiceMock
        )
    }

    @Test
    fun `setCurrencyId should set currency identifier`() {
        val id = Uuid.random()

        sut.setCurrencyId(id)

        assertEquals(id, savedStateHandlerMock.get<String>("currency_id")?.toUUID())
    }

    @Test
    fun `save when name is blank does not trigger onSave`() = runTest {
        sut.setName(" ")

        var saved = false
        val d = async {
            sut.saveError.collect {}
        }
        sut.save("") { saved = true }.join()

        assertFalse(saved)
        d.cancel()
    }

    @Test
    fun `save when name is blank should set error`() = runTest {
        sut.setName(" ")

        var error: AccountEditError? = null
        val d = async {
            sut.saveError.collect {
                error = it
            }
        }
        sut.save("") { }.join()

        assertEquals(AccountEditError.EmptyName, error)
        d.cancel()
    }

    @Test
    fun `save should trigger onSave`() = runTest {
        sut.setName("foo")

        var saved = false
        sut.save("") { saved = true }.join()

        assertTrue(saved)
    }

    @Test
    fun `save should set not error`() = runTest {
        sut.setName("Foo")

        var error: AccountEditError? = null
        val d = async {
            sut.saveError.collect {
                error = it
            }
        }
        sut.save("") { }.join()

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(500.milliseconds)
        }

        assertNull(error)
        d.cancel()
    }

    @Test
    fun `should set data from db entity`() = runTest {
        val currencyId = Uuid.random()
        val dbEntity = Account(
            name = "My account",
            type = AccountType.Deposit,
            description = "details",
            isOpen = true,
            isConsiderBalance = false,
            additionalInfo = "foo-boo-goo",
            currencyId = currencyId
        )
        accountFlow.emit(dbEntity)

        sut.setId(Uuid.random())

        // Making a delay to wait for a coroutine in init section
        withContext(Dispatchers.Default) {
            delay(500.milliseconds)
        }

        assertEquals(dbEntity.name, savedStateHandlerMock["name"])
        assertEquals(dbEntity.description, savedStateHandlerMock["description"])
        assertEquals(dbEntity.type, AccountType.valueOf(savedStateHandlerMock["type"]!!))
        assertEquals(dbEntity.isOpen, savedStateHandlerMock["is_open"] ?: fail("is_open"))
        assertEquals(
            dbEntity.isConsiderBalance,
            savedStateHandlerMock["consider_balance"] ?: fail("consider_balance")
        )
        assertEquals(dbEntity.additionalInfo, savedStateHandlerMock["additional_info"])
        assertEquals(currencyId, savedStateHandlerMock.get<String>("currency_id")?.toUUID())
    }

    @Test
    fun `should save image`() = runTest {
        sut.setName("123")
        sut.setImage(listOf<Byte>(1, 2, 3).toByteArray())

        sut.save("") {}.join()

        verifySuspend {
            accountDaoMock.addAccount(matches {
                it.image.contentEquals(listOf<Byte>(1, 2, 3).toByteArray())
            })
        }
    }

    @Test
    fun `should save description`() = runTest {
        sut.setName("123")
        sut.setType(AccountType.DebitCard)
        sut.setDescription("my account")

        sut.save("") {}.join()

        verifySuspend { accountDaoMock.addAccount(matches { it.description == "my account" }) }
    }

    @Test
    fun `should save type`() = runTest {
        sut.setName("123")
        AccountType.entries.forEach { type ->
            sut.setType(type)

            sut.save("") {}.join()

            verifySuspend { accountDaoMock.addAccount(matches { it.type == type }) }
        }
    }

    @Test
    fun `save add transaction when balance is 123_456`() = runTest {
        everySuspend { accountDaoMock.get(any()) } returns null
        everySuspend { transactionDaoMock.getLocation(any()) } returns null
        sut.setName("123")
        sut.setBalance(BigDecimal.fromDouble(123.456))

        sut.save("") {}.join()

        verifySuspend {
            transactionDaoMock.add(matches<Transaction> {
                it.amount == BigDecimal.fromDouble(
                    123.456
                )
            })
        }
    }

    @Test
    fun `save add transaction when balance is -42`() = runTest {
        everySuspend { accountDaoMock.get(any()) } returns null
        everySuspend { transactionDaoMock.getLocation(any()) } returns null
        sut.setName("123")
        sut.setBalance(BigDecimal.fromInt(-42))

        sut.save("") {}.join()

        verifySuspend {
            transactionDaoMock.add(matches<Transaction> {
                it.amount == BigDecimal.fromInt(
                    -42
                )
            })
        }
    }

    @Test
    fun `setType should clear additional info when type changes`() {
        savedStateHandlerMock["additional_info"] = "stale"

        sut.setType(AccountType.Deposit)

        assertNull(savedStateHandlerMock["additional_info"])
    }

    @Test
    fun `setType should keep additional info when type is unchanged`() {
        savedStateHandlerMock["additional_info"] = "keep"

        sut.setType(AccountType.Cash)

        assertEquals("keep", savedStateHandlerMock["additional_info"])
    }

    @Test
    fun `interest rate+income tax+credit limit+overdraft should round trip`() = runTest {
        sut.setInterestRateValue(2.5).join()
        sut.setIncomeTaxValue(13.0)
        sut.setCreditLimitValue(BigDecimal.fromInt(1500))
        sut.setOverdraftValue(BigDecimal.fromInt(300))

        assertEquals(2.5, sut.interestTiers.value.single().rate)
        assertEquals(13.0, sut.getIncomeTaxValue())
        assertEquals(1500.0, sut.getCreditLimitValue().toDouble())
        assertEquals(300.0, sut.getOverdraftValue().toDouble())
    }

    @Test
    fun `gracePeriod should default to 1 and reflect setGracePeriod`() = runTest {
        assertEquals(1, sut.gracePeriod.first())

        sut.setGracePeriod(3)

        assertEquals(3, sut.gracePeriod.first { it == 3 })
    }

    @Test
    fun `setImage null should clear image`() = runTest {
        sut.setImage(byteArrayOf(1))
        sut.setImage(null)

        assertNull(sut.image.first())
    }

    @Test
    fun `save should not create transaction when balance is zero`() = runTest {
        everySuspend { accountDaoMock.get(any()) } returns null
        sut.setName("123")
        sut.setBalance(BigDecimal.ZERO)

        sut.save("") {}.join()

        verifySuspend(VerifyMode.not) { transactionDaoMock.add(any<Transaction>()) }
    }

    @Test
    fun `save should update existing account without resetting dashboard when consider balance unchanged`() = runTest {
        val id = Uuid.random()
        val account = Account(id = id, name = "old", isConsiderBalance = true)
        everySuspend { accountDaoMock.get(id) } returns account.copy()
        accountFlow.emit(account)
        sut.setId(id)
        // Waiting for the init section to load the account before editing it
        sut.name.first { it == "old" }
        sut.setName("new")

        sut.save("") {}.join()

        verifySuspend { accountDaoMock.update(matches<Account> { it.id == id && it.name == "new" }) }
        verifySuspend(VerifyMode.not) { dashboardStorageMock.reset() }
    }

    @Test
    fun `save should reset dashboard when consider balance changes`() = runTest {
        val id = Uuid.random()
        val account = Account(id = id, name = "old", isConsiderBalance = false)
        everySuspend { accountDaoMock.get(id) } returns account.copy()
        accountFlow.emit(account)
        sut.setId(id)
        // Default is true, so waiting for false proves the init section has loaded the account
        sut.considerBalance.first { !it }
        sut.setConsiderBalance(true)

        sut.save("") {}.join()

        verifySuspend { dashboardStorageMock.reset() }
    }

    @Test
    fun `save should disable interest schedule when interest rate is removed`() = runTest {
        val id = Uuid.random()
        val account = Account(
            id = id,
            name = "bank",
            additionalInfo = AccountHelper.setValue(null, Account.INTEREST_RATE_INFO, 2.0)
        )
        val schedule = ScheduledTransaction(
            id = Uuid.random(),
            accountId = id,
            date = LocalDateTime(2026, 6, 21, 10, 0),
            nextPayDate = LocalDateTime(2026, 6, 21, 10, 0),
            type = ScheduleType.AccountInterest,
            isExecuteAutomatically = true
        )
        everySuspend { accountDaoMock.get(id) } returns account.copy()
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(id) } returns schedule
        accountFlow.emit(account)
        sut.setId(id)
        // Waiting for the init section to load the account before editing it
        sut.name.first { it == "bank" }
        sut.setInterestRateValue(0.0).join()

        sut.save("") {}.join()

        verifySuspend { scheduledDaoMock.update(matches<ScheduledTransaction> { !it.isExecuteAutomatically }) }
    }

    @Test
    fun `editing the single rate updates the stored tier`() = runTest {
        sut.setInterestRateValue(3.5).join()

        assertEquals(listOf(InterestTier(0.0, 3.5)), sut.interestTiers.first { it.first().rate == 3.5 })
    }

    @Test
    fun `tiers can be added edited and removed`() = runTest {
        sut.setInterestRateValue(5.0).join()
        sut.addInterestTier().join()
        sut.setInterestTierFrom(1, 100_000.0).join()
        sut.setInterestTierRate(1, 4.0).join()

        assertEquals(
            listOf(InterestTier(0.0, 5.0), InterestTier(100_000.0, 4.0)),
            sut.interestTiers.first { it.size == 2 && it[1].rate == 4.0 }
        )

        sut.removeInterestTier(1).join()
        assertEquals(listOf(InterestTier(0.0, 5.0)), sut.interestTiers.first { it.size == 1 })
    }

    @Test
    fun `invalid tier values are rejected and tiers stay sorted`() = runTest {
        sut.setInterestRateValue(5.0).join()
        sut.addInterestTier().join()
        sut.setInterestTierFrom(1, 500.0).join()
        sut.addInterestTier().join()
        sut.setInterestTierFrom(2, 100.0).join() // sorts before 500
        sut.setInterestTierFrom(2, 100.0).join() // now index 2 is 500 -> duplicate of 100 rejected
        sut.setInterestTierFrom(1, 0.0).join() // only the first tier starts at 0
        sut.setInterestTierRate(1, -1.0).join()

        assertEquals(listOf(0.0, 100.0, 500.0), sut.interestTiers.first().map { it.from })
        assertTrue(sut.interestTiers.first().all { it.rate >= 0 })
    }

    @Test
    fun `new account is not changed`() = runTest {
        assertFalse(sut.changed.first())
    }

    @Test
    fun `editing a field marks the account changed`() = runTest {
        sut.setName("foo")

        assertTrue(sut.changed.first())
    }

    @Test
    fun `setting the same value does not mark the account changed`() = runTest {
        sut.setIsOpen(true)

        sut.setType(AccountType.Cash)

        assertFalse(sut.changed.first())
    }

    @Test
    fun `editing additional values marks the account changed`() {
        sut.setCreditLimitValue(BigDecimal.fromInt(100))

        assertTrue(sut.changed.value)
    }

    @Test
    fun `loading an account does not mark it changed`() = runTest {
        val account = Account(
            name = "bank",
            type = AccountType.Deposit,
            description = "details",
            isOpen = false,
            isConsiderBalance = false,
            additionalInfo = AccountHelper.setValue(null, Account.INTEREST_RATE_INFO, 2.0),
            currencyId = Uuid.random(),
            image = listOf<Byte>(1, 2).toByteArray()
        )
        accountFlow.emit(account)
        sut.setId(Uuid.random())
        // Waiting for the init section to load the account
        sut.name.first { it == "bank" }

        assertFalse(sut.changed.value)
    }

    @Test
    fun `editing a loaded account marks it changed`() = runTest {
        accountFlow.emit(Account(name = "bank"))
        sut.setId(Uuid.random())
        sut.name.first { it == "bank" }

        sut.setDescription("new")

        assertTrue(sut.changed.value)
    }

    @Test
    fun `discarding changes clears the changed flag`() {
        sut.setName("foo")

        sut.discardChanges()

        assertFalse(sut.changed.value)
    }

    @Test
    fun `save clears the changed flag`() = runTest {
        sut.setName("foo")

        sut.save("") {}.join()

        assertFalse(sut.changed.value)
    }
}
