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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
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
import kotlin.uuid.Uuid

class AccountGroupListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private lateinit var platformMock: Platform
    private val _groupsWithDetails = MutableSharedFlow<List<AccountGroupDetails>>(replay = 2)
    private lateinit var sut: AccountGroupListViewModel

    @BeforeTest
    fun setup() {
        accountDaoMock = mock(MockMode.autofill) {
            every { groupsWithDetails() } returns _groupsWithDetails
        }

        currencyDaoMock = mock()
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(Currency(isMain = true)))

        currencyRateDaoMock = mock()
        every { currencyRateDaoMock.latestRates() } returns flowOf(listOf(CurrencyRate(rate = 1.0)))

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
            } calls { (account: Account, _: Currency) ->
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "",
                    AccountType.Cash,
                    null,
                    AccountBalance(account.balance ?: BigDecimal.zero(), "")
                )
            }
        }

        platformMock = mock()

        sut = AccountGroupListViewModel(
            databaseMock,
            preferenceAccessor,
            accountUiModelFactory,
            platformMock
        )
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
