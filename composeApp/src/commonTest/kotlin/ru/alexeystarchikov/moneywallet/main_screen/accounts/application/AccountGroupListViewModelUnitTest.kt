package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private lateinit var platformMock: Platform
    private val _groupsWithDetails = MutableSharedFlow<List<AccountGroupDetails>>(replay = 2)
    private val mainCurrency = Currency(id = Uuid.new(), isMain = true)
    private val currencies = MutableStateFlow(listOf(mainCurrency))
    private val rates = MutableStateFlow(listOf(CurrencyRate(rate = 1.0)))
    private val createdWithCurrency = mutableMapOf<Uuid, Currency>()
    private lateinit var sut: AccountGroupListViewModel

    @BeforeTest
    fun setup() {
        // viewModelScope uses Dispatchers.Main; on iOS that is the run loop blocked by runTest
        Dispatchers.setMain(UnconfinedTestDispatcher())
        accountDaoMock = mock(MockMode.autofill) {
            every { groupsWithDetails() } returns _groupsWithDetails
        }

        currencyDaoMock = mock()
        every { currencyDaoMock.observeAll() } returns currencies

        currencyRateDaoMock = mock()
        every { currencyRateDaoMock.actualRates(any()) } returns rates

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
        }

        preferenceAccessor = mock {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        accountUiModelFactory = mock {
            everySuspend {
                create(any(), any())
            } calls { (account: Account, currency: Currency) ->
                createdWithCurrency[account.id] = currency
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "",
                    AccountType.Cash,
                    null,
                    AccountBalance(account.balance ?: BigDecimal.zero(), "")
                )
            }
        }

        platformMock = mock {
            every { formatNumber(any(), any()) } calls { (value: Double, _: Int?) -> value.toString() }
        }

        sut = AccountGroupListViewModel(
            databaseMock,
            preferenceAccessor,
            accountUiModelFactory,
            platformMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun group(vararg accounts: Account) = AccountGroupDetails().apply {
        accountsGroup = AccountsGroup(id = Uuid.new(), name = "Group")
        this.accounts = accounts.toList()
        pairs = emptyList()
    }

    private fun account(balance: Int, currencyId: Uuid = mainCurrency.id) =
        Account(id = Uuid.new(), currencyId = currencyId, balance = BigDecimal.fromInt(balance))

    @Test
    fun `accountGroups should be empty initially`() {
        assertTrue(sut.accountGroups.value.isEmpty())
    }

    @Test
    fun `accountGroups should map group id and name`() = runTest {
        val g = group(account(10))
        _groupsWithDetails.emit(listOf(g))

        val result = sut.accountGroups.first { it.isNotEmpty() }.single()

        assertEquals(g.accountsGroup.id, result.id)
        assertEquals("Group", result.name)
        assertEquals(1, result.accounts.size)
    }

    @Test
    fun `accountGroups should sum account balances converted by currency rate`() = runTest {
        val usd = Currency(id = Uuid.new())
        currencies.value = listOf(mainCurrency, usd)
        rates.value = listOf(CurrencyRate(parentCurrencyId = usd.id, rate = 2.0))
        _groupsWithDetails.emit(listOf(group(account(10, usd.id), account(5))))

        val result = sut.accountGroups.first { it.isNotEmpty() }.single()

        assertEquals(25.0, result.balance.value.doubleValue(false))
        assertTrue(result.balance.text.contains("25.0"))
    }

    @Test
    fun `group total should include accounts excluded from the balance`() = runTest {
        _groupsWithDetails.emit(
            listOf(group(account(10), account(5).copy(isConsiderBalance = false)))
        )

        val result = sut.accountGroups.first { it.isNotEmpty() }.single()

        assertEquals(15.0, result.balance.value.doubleValue(false))
        assertEquals(listOf(true, false), result.accounts.map { it.isInTotal })
    }

    @Test
    fun `group rows should have the approximate balance for other currencies only`() = runTest {
        val usd = Currency(id = Uuid.new())
        currencies.value = listOf(mainCurrency, usd)
        rates.value = listOf(CurrencyRate(parentCurrencyId = usd.id, rate = 2.0))
        _groupsWithDetails.emit(listOf(group(account(10, usd.id), account(5))))

        val rows = sut.accountGroups.first { it.isNotEmpty() }.single().accounts

        assertTrue(rows[0].approximateBalance!!.contains("20.0"))
        assertNull(rows[1].approximateBalance)
    }

    @Test
    fun `accountGroups should create account models with account currency or main currency fallback`() = runTest {
        val usd = Currency(id = Uuid.new())
        currencies.value = listOf(mainCurrency, usd)
        val usdAccount = account(1, usd.id)
        val unknownAccount = account(1, Uuid.new())
        _groupsWithDetails.emit(listOf(group(usdAccount, unknownAccount)))

        sut.accountGroups.first { it.isNotEmpty() }

        assertEquals(usd, createdWithCurrency[usdAccount.id])
        assertEquals(mainCurrency, createdWithCurrency[unknownAccount.id])
    }

    @Test
    fun `deleteGroup should get group from repository`() = runTest {
        val id = Uuid.new()
        every { accountDaoMock.getGroup(id) } returns flowOf(null)

        sut.deleteGroup(id).join()

        verify { accountDaoMock.getGroup(id) }
    }

    @Test
    fun `deleteGroup should not remove group from repositpry when group not found`() = runTest {
        val id = Uuid.new()
        every { accountDaoMock.getGroup(id) } returns flowOf(null)

        sut.deleteGroup(id).join()

        verifySuspend(VerifyMode.not) { accountDaoMock.remove(any<AccountsGroup>()) }
    }

    @Test
    fun `deleteGroup should get remove group from repository`() = runTest {
        val id = Uuid.new()
        val group = AccountsGroup()
        every { accountDaoMock.getGroup(id) } returns flowOf(group)

        sut.deleteGroup(id).join()

        verifySuspend { accountDaoMock.remove(group) }
    }
}
